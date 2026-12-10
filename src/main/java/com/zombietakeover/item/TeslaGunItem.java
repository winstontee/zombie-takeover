package com.zombietakeover.item;

import com.zombietakeover.entity.Sides;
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

import java.util.ArrayList;
import java.util.List;

/** Lightning to the first zombie in line, then jumping to the nearest zombie within six blocks, five in all. */
public class TeslaGunItem extends Item {
    public static final double RANGE = 24;
    public static final int COOLDOWN_TICKS = 20;
    public static final int COLOR = 0x96DCFF;

    public TeslaGunItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl) {
            if (!Beam.spendCells(player, GunMath.TESLA_CELLS)) {
                Beam.dryFire(player);
                return InteractionResultHolder.fail(gun);
            }
            zap(sl, player, player.getEyePosition(), player.getLookAngle());
        }
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResultHolder.sidedSuccess(gun, level.isClientSide);
    }

    /** Fires the bolt; returns every zombie it hit, in order. */
    public static List<LivingEntity> zap(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 aim) {
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.5f, 1.6f);
        List<LivingEntity> first = Beam.trace(level, shooter, from, aim, RANGE, COLOR, false);
        if (first.isEmpty()) return List.of();
        LivingEntity start = first.get(0);
        double reach = GunMath.TESLA_HOP * GunMath.TESLA_LINKS;
        List<LivingEntity> near = new ArrayList<>();
        near.add(start);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, start.getBoundingBox().inflate(reach))) {
            if (e != start && e.isAlive() && Sides.isZombie(e)) near.add(e);
        }
        double[][] pts = new double[near.size()][];
        for (int i = 0; i < near.size(); i++) pts[i] = new double[]{near.get(i).getX(), near.get(i).getY(), near.get(i).getZ()};
        List<LivingEntity> hit = new ArrayList<>();
        Vec3 prev = null;
        for (int i : GunMath.teslaChain(pts, 0)) {
            LivingEntity e = near.get(i);
            Vec3 at = e.getBoundingBox().getCenter();
            if (prev != null) Beam.drawLine(level, prev, at, COLOR);
            prev = at;
            Beam.hurt(level, shooter, e, GunMath.TESLA_DAMAGE);
            hit.add(e);
        }
        return hit;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.tesla_gun.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
