package com.capybarasurvival.player;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.world.Wetlands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Event wiring for capybara players, and keeping vanilla monsters out of the Wetlands. */
@EventBusSubscriber(modid = CapybaraSurvival.MODID)
public final class PlayerEvents {
    private PlayerEvents() {}

    @SubscribeEvent
    public static void size(EntityEvent.Size event) {
        if (event.getEntity() instanceof Player p && CapybaraPlayer.hasCapybaraBody(p)) event.setNewSize(CapybaraPlayer.SIZE);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && Wetlands.isCapybara(p)) {
            p.getInventory().clearContent();
            CapybaraPlayer.apply(p);
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) CapybaraPlayer.apply(p);
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (Wetlands.isCapybara(p)) CapybaraPlayer.apply(p);
        else if (CapybaraPlayer.isApplied(p)) CapybaraPlayer.strip(p);
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        boolean capybara = Wetlands.isCapybara(p);
        if (capybara && !CapybaraPlayer.isApplied(p)) CapybaraPlayer.apply(p);
        else if (!capybara && CapybaraPlayer.isApplied(p)) CapybaraPlayer.strip(p);
        if (capybara && p.tickCount % 60 == 0) healInWater(p);
    }

    /** Resting in water, head above the surface, heals slowly while well fed. */
    private static void healInWater(ServerPlayer p) {
        boolean still = p.getDeltaMovement().horizontalDistanceSqr() < 0.05 * 0.05;
        if (p.isInWater() && !p.isUnderWater() && still && p.getFoodData().getFoodLevel() >= 14 && p.getHealth() < p.getMaxHealth()) {
            p.heal(1.0f);
            p.causeFoodExhaustion(1.0f);
        }
    }

    @SubscribeEvent
    public static void pickup(ItemEntityPickupEvent.Pre event) {
        if (CapybaraPlayer.hasCapybaraBody(event.getPlayer())) event.setCanPickup(TriState.FALSE);
    }

    /** Right-clicking a plant grazes it; capybaras can't use any other block. */
    @SubscribeEvent
    public static void rightClick(PlayerInteractEvent.RightClickBlock event) {
        Player p = event.getEntity();
        if (!CapybaraPlayer.hasCapybaraBody(p)) return;
        event.setCanceled(true);
        boolean edible = GrazeTracker.isEdible(event.getLevel().getBlockState(event.getPos()));
        event.setCancellationResult(edible ? InteractionResult.SUCCESS : InteractionResult.FAIL);
        if (edible && event.getHand() == InteractionHand.MAIN_HAND && p instanceof ServerPlayer sp) GrazeTracker.start(sp, event.getPos());
    }

    /** Capybaras don't bite each other. */
    @SubscribeEvent
    public static void attack(AttackEntityEvent event) {
        if (event.getTarget() instanceof Player t && CapybaraPlayer.hasCapybaraBody(t) && CapybaraPlayer.hasCapybaraBody(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void damage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player t && event.getSource().getEntity() instanceof Player a
                && CapybaraPlayer.hasCapybaraBody(t) && CapybaraPlayer.hasCapybaraBody(a)) {
            event.setCanceled(true);
        }
    }

    /** No zombies, creepers, skeletons or phantoms in the Wetlands. */
    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (event.getEntity().getType().getCategory() == MobCategory.MONSTER && Wetlands.isWetlands(event.getLevel())) {
            event.setCanceled(true);
        }
    }
}
