package com.zombietakeover.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Hold to charge for a second, let go to fire a slug that goes through every zombie in a line. Four cells. */
public class RailgunItem extends Item {
    public static final double RANGE = 64;
    public static final int CELLS = 4;
    public static final int CHARGE_TICKS = 20;
    public static final int COOLDOWN_TICKS = 30;
    public static final float DAMAGE = 14f;
    public static final int COLOR = 0xB060FF;

    public RailgunItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        var cell = com.zombietakeover.registry.ModItems.ENERGY_CELL.get();
        if (!player.getAbilities().instabuild && player.getInventory().countItem(cell) < CELLS) {
            Beam.dryFire(player);
            return InteractionResultHolder.fail(gun);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(gun);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!level.isClientSide && getUseDuration(stack, user) - remaining == CHARGE_TICKS) {
            level.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.7f, 1.8f);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (!(level instanceof ServerLevel sl) || !(user instanceof Player player)) return;
        if (getUseDuration(stack, user) - remaining < CHARGE_TICKS) return;
        if (!Beam.spendCells(player, CELLS)) {
            Beam.dryFire(player);
            return;
        }
        pierce(sl, player, player.getEyePosition(), player.getLookAngle());
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
    }

    /** The slug: every enemy on the line up to the first wall. */
    public static void pierce(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 dir) {
        for (LivingEntity hit : Beam.trace(level, shooter, from, dir, RANGE, COLOR, true)) Beam.hurt(level, shooter, hit, DAMAGE);
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.5f, 2.0f);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) { return 72000; }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.railgun.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
