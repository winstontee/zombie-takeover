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
public class RailgunItem extends GunItem {
    public static final double RANGE = 64;
    public static final int CELLS = 4;
    public static final int CHARGE_TICKS = 20;
    public static final int COOLDOWN_TICKS = 30;
    public static final float DAMAGE = 21f;
    public static final int COLOR = 0xB060FF;

    public RailgunItem(Properties props) { super(props); }

    @Override
    public Gun gun() { return Gun.RAILGUN; }

    @Override
    public void fire(ServerLevel level, Player player, ItemStack stack, boolean aiming) {
        pierce(level, player, player.getEyePosition(), player.getLookAngle());
    }

    @Override
    public void onCharged(ServerLevel level, Player player) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.7f, 1.8f);
    }

    /** The slug: every enemy on the line up to the first wall. */
    public static void pierce(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 dir) {
        for (LivingEntity hit : Beam.trace(level, shooter, from, dir, RANGE, COLOR, true)) Beam.hurt(level, shooter, hit, DAMAGE);
        GunFx.shot(level, shooter, Gun.RAILGUN);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.railgun.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
