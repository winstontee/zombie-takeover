package com.zombietakeover.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Every gun. Players fire with the left mouse button through {@link GunController}, which calls {@link #fire} once per
 * shot after checking the trigger, the magazine and the reload; right-click is aim down sights, so {@code use} does
 * nothing. Guns are never swung like a sword.
 */
public abstract class GunItem extends Item {
    public GunItem(Properties properties) { super(properties); }

    public abstract Gun gun();

    /** One shot. Ammo and timing are already handled by the caller. */
    public abstract void fire(ServerLevel level, Player player, ItemStack stack, boolean aiming);

    /** Every tick the trigger is held (spin-up sounds, slowing). */
    public void onHeld(ServerLevel level, Player player, int heldTicks) {}

    /** A charge gun is fully charged. */
    public void onCharged(ServerLevel level, Player player) {}

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity, InteractionHand hand) {
        return true;
    }

    /** The magazine count changes on every shot; that must not replay the equip animation. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return !ItemStack.isSameItem(oldStack, newStack);
    }
}
