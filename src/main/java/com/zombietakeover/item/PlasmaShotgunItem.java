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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A short-range blast of six plasma pellets in a fan: two Energy Cells a shot. */
public class PlasmaShotgunItem extends GunItem {
    public static final double RANGE = 14;
    public static final int CELLS = 2;
    public static final int COOLDOWN_TICKS = 25;
    public static final float PELLET_DAMAGE = 4f;
    public static final int COLOR = 0x7CFF3A;
    /** Pellet directions: degrees left/right of the aim, and a little up or down. */
    private static final float[] YAW = {-12, -7, -2, 2, 7, 12};
    private static final float[] PITCH = {1.5f, -1.5f, 1.5f, -1.5f, 1.5f, -1.5f};

    public PlasmaShotgunItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl) {
            if (!Beam.spendCells(player, CELLS)) {
                Beam.dryFire(player);
                return InteractionResultHolder.fail(gun);
            }
            blast(sl, player, player.getEyePosition(), player.getLookAngle());
        }
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResultHolder.sidedSuccess(gun, level.isClientSide);
    }

    /** Fires the fan; a zombie caught by several pellets takes their damage together. */
    public static void blast(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 aim) {
        blast(level, shooter, from, aim, Gun.PLASMA_SHOTGUN);
    }

    /** {@code gun} only picks the sound and flash: the auto shotgun fires the same spread. */
    public static void blast(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 aim, Gun gun) {
        Map<LivingEntity, Float> damage = new HashMap<>();
        Vec3 unit = aim.normalize();
        for (int i = 0; i < YAW.length; i++) {
            Vec3 dir = unit.yRot((float) Math.toRadians(YAW[i])).add(0, Math.toRadians(PITCH[i]), 0);
            for (LivingEntity hit : Beam.trace(level, shooter, from, dir, RANGE, COLOR, false)) damage.merge(hit, PELLET_DAMAGE, Float::sum);
        }
        damage.forEach((target, d) -> Beam.hurt(level, shooter, target, d));
        GunFx.shot(level, shooter, gun);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.plasma_shotgun.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
