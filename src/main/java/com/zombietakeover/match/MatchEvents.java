package com.zombietakeover.match;

import com.zombietakeover.Config;
import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.block.SupplyCrateBlock;
import com.zombietakeover.entity.Civilian;
import com.zombietakeover.entity.Guard;
import com.zombietakeover.entity.ZombieFollower;
import com.zombietakeover.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Comparator;
import java.util.UUID;

@EventBusSubscriber(modid = ZombieTakeover.MODID)
public final class MatchEvents {
    private MatchEvents() {}

    @SubscribeEvent
    public static void serverTick(ServerTickEvent.Post event) {
        MatchManager m = MatchManager.get(event.getServer().overworld());
        if (m != null) m.tick(event.getServer());
    }

    /** A person killed by a zombie rises as a follower; a zombie player death may end the match. */
    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        MatchManager m = MatchManager.get(level);
        if (m == null) return;

        if (victim instanceof ServerPlayer p) {
            if (m.state().started()) m.onPlayerDied(p);
            return;
        }
        if (!(victim instanceof Civilian) && !(victim instanceof Guard)) return;

        Entity killer = event.getSource().getEntity();
        UUID owner;
        if (killer instanceof ZombieFollower z) owner = z.getOwner();
        else if (killer instanceof ServerPlayer p && MatchManager.isZombiePlayer(p)) {
            owner = p.getUUID();
            p.heal(Config.HEAL_PER_INFECTION.get().floatValue());
        } else return;

        ZombieFollower.rise(level, victim, owner);
        level.playSound(null, victim.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.HOSTILE, 0.8f, 1.0f);
    }

    /** Respawn on one of your zombies, which is consumed. */
    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.isEndConquered() || !(event.getEntity() instanceof ServerPlayer p)) return;
        MatchManager m = MatchManager.get(p.level());
        if (m == null) return;
        MatchManager.applyZombieStats(p);
        p.setHealth(p.getMaxHealth());
        if (!m.state().started() || m.state().finished()) return;
        ServerLevel level = p.serverLevel();
        level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive).stream()
                .filter(z -> p.getUUID().equals(z.getOwner()) || z.getOwner() == null)
                .min(Comparator.comparingDouble(z -> z.distanceToSqr(p)))
                .ifPresent(z -> {
                    p.teleportTo(level, z.getX(), z.getY(), z.getZ(), z.getYRot(), 0);
                    z.discard();
                });
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        MatchManager m = MatchManager.get(p.level());
        if (m == null) return;
        if (m.state().started()) {
            MatchManager.applyZombieStats(p);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, m.payload());
        }
    }

    // --- no building or digging in the city, except smashing crates ---

    private static boolean protectedFrom(Player p) {
        return !p.isCreative() && MatchManager.isCityWorld(p.level());
    }

    @SubscribeEvent
    public static void breakBlock(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        MatchManager m = MatchManager.get(level);
        if (m == null) return;
        if (event.getState().getBlock() instanceof SupplyCrateBlock) {
            m.onCrateBroken(event.getPos());
        } else if (protectedFrom(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void leftClick(PlayerInteractEvent.LeftClickBlock event) {
        Player p = event.getEntity();
        if (!protectedFrom(p)) return;
        if (event.getLevel().getBlockState(event.getPos()).getBlock() instanceof SupplyCrateBlock) return;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void place(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player p && protectedFrom(p)) event.setCanceled(true);
    }
}
