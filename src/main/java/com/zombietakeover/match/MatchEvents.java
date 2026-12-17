package com.zombietakeover.match;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.block.SupplyCrateBlock;
import com.zombietakeover.entity.Civilian;
import com.zombietakeover.entity.Guard;
import com.zombietakeover.entity.Sides;
import com.zombietakeover.entity.ZombieFollower;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = ZombieTakeover.MODID)
public final class MatchEvents {
    private MatchEvents() {}

    @SubscribeEvent
    public static void serverTick(ServerTickEvent.Post event) {
        MatchManager m = MatchManager.get(event.getServer().overworld());
        if (m != null) m.tick(event.getServer());
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        MatchManager m = MatchManager.get(level);
        if (m == null) return;
        if (victim instanceof ServerPlayer p) m.onPlayerDied(p, event.getSource());
        else if (victim instanceof Civilian || victim instanceof Guard || victim instanceof ZombieFollower) m.onMobKilled(victim, event.getSource());
    }

    /** Players can't be hurt during the Level 2 change-over, while they pick their side. */
    @SubscribeEvent
    public static void pickingShield(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !MatchManager.isLevel2(p.level())) return;
        MatchManager m = MatchManager.get(p.level());
        if (m != null && m.level2().shieldsPlayers()) event.setCanceled(true);
    }

    /** No friendly fire: zombies can't hurt zombies, humans can't hurt humans (players or mobs); frozen attackers do nothing. */
    @SubscribeEvent
    public static void friendlyFire(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        Entity attacker = event.getSource().getEntity();
        if (!(attacker instanceof LivingEntity a) || a == victim || victim.level().isClientSide) return;
        // Frozen by the freeze ray: can't bite or hit anything until it thaws.
        if (event.getSource().getDirectEntity() == a && com.zombietakeover.item.FreezeRayItem.isFrozen(a)) {
            event.setCanceled(true);
            return;
        }
        if (!MatchManager.isCityWorld(victim.level())) return;
        boolean bothZombie = Sides.isZombie(a) && Sides.isZombie(victim);
        boolean bothHuman = Sides.isHuman(a) && Sides.isHuman(victim);
        if (bothZombie || bothHuman) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.isEndConquered() || !(event.getEntity() instanceof ServerPlayer p)) return;
        MatchManager m = MatchManager.get(p.level());
        if (m != null) m.onRespawn(p);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        MatchManager m = MatchManager.get(p.level());
        if (m != null) m.onPlayerJoin(p);
    }

    // --- no building or digging in the city; only zombies smash crates ---

    private static boolean protectedFrom(Player p) {
        return !p.isCreative() && MatchManager.isCityWorld(p.level());
    }

    @SubscribeEvent
    public static void breakBlock(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        MatchManager m = MatchManager.get(level);
        if (m == null) return;
        Player p = event.getPlayer();
        boolean crate = event.getState().getBlock() instanceof SupplyCrateBlock;
        if (crate && (p.isCreative() || MatchManager.isZombiePlayer(p))) {
            m.onCrateBroken(event.getPos());
        } else if (protectedFrom(p)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void leftClick(PlayerInteractEvent.LeftClickBlock event) {
        Player p = event.getEntity();
        if (!protectedFrom(p)) return;
        boolean crate = event.getLevel().getBlockState(event.getPos()).getBlock() instanceof SupplyCrateBlock;
        if (crate && MatchManager.isZombiePlayer(p)) {
            // Each punch counts: a few clicks smash it (holding the button breaks it too).
            if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START && event.getLevel() instanceof ServerLevel sl) {
                MatchManager m = MatchManager.get(sl);
                if (m != null && m.hitCrate(event.getPos(), p)) event.setCanceled(true);
            }
            return;
        }
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void place(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player p && protectedFrom(p)) event.setCanceled(true);
    }

    /** Zombies can't loot. */
    @SubscribeEvent
    public static void openContainer(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide || !MatchManager.isZombiePlayer(event.getEntity())) return;
        var be = event.getLevel().getBlockEntity(event.getPos());
        if (!(be instanceof BaseContainerBlockEntity)) return;
        // Zombies can't use containers, but they can rummage a lootable one for antidotes.
        event.setCanceled(true);
        if (be instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c
                && event.getEntity() instanceof net.minecraft.server.level.ServerPlayer p
                && event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) {
            MatchManager m = MatchManager.get(event.getLevel());
            if (m != null) m.rummage(p, c);
        }
    }

    @SubscribeEvent
    public static void pickup(ItemEntityPickupEvent.Pre event) {
        if (MatchManager.isZombiePlayer(event.getPlayer()) && !event.getItemEntity().getItem().is(com.zombietakeover.registry.ModItems.ANTIDOTE.get())) {
            event.setCanPickup(TriState.FALSE);
        }
    }
}
