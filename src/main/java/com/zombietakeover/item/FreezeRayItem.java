package com.zombietakeover.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** An icy beam: barely hurts, but the zombie it hits is frozen solid for a few seconds and can't move or bite. */
public class FreezeRayItem extends Item {
    public static final double RANGE = 32;
    public static final int FREEZE_TICKS = 100;
    public static final float DAMAGE = 2f;
    public static final int COOLDOWN_TICKS = 15;
    public static final int COLOR = 0x9FE8FF;
    /** Slowness this strong means frozen: nothing else in the game gives it. */
    private static final int FREEZE_AMPLIFIER = 9;

    public FreezeRayItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl) {
            if (!Beam.spendCells(player, 1)) {
                Beam.dryFire(player);
                return InteractionResultHolder.fail(gun);
            }
            zap(sl, player, player.getEyePosition(), player.getLookAngle());
        }
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResultHolder.sidedSuccess(gun, level.isClientSide);
    }

    /** Fires the ray; returns the enemy frozen, if any. */
    public static LivingEntity zap(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 dir) {
        LivingEntity hit = Beam.fire(level, shooter, from, dir, RANGE, DAMAGE, COLOR);
        if (hit != null) freeze(hit);
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.6f, 1.6f);
        return hit;
    }

    public static void freeze(LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, FREEZE_TICKS, FREEZE_AMPLIFIER, false, true));
        target.setTicksFrozen(target.getTicksRequiredToFreeze() + FREEZE_TICKS);
    }

    /** Frozen mobs and players can't move and do no damage. */
    public static boolean isFrozen(LivingEntity e) {
        var slow = e.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        return slow != null && slow.getAmplifier() >= FREEZE_AMPLIFIER;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.freeze_ray.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
