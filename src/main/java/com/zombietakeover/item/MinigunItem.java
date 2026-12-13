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
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Hold right-click: the barrels spin up for a second, then a bullet every other tick. One cell per four shots. */
public class MinigunItem extends GunItem {
    public static final double RANGE = 32;
    public static final int COLOR = 0xFFD040;

    public MinigunItem(Properties props) { super(props); }

    @Override
    public Gun gun() { return Gun.MINIGUN; }

    @Override
    public void fire(ServerLevel level, Player player, ItemStack stack, boolean aiming) {
        shoot(level, player, player.getEyePosition(), player.getLookAngle(), Ads.spread(0.04f, aiming));
    }

    /** Spinning up and firing both slow you down. */
    @Override
    public void onHeld(ServerLevel level, Player player, int heldTicks) {
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 1, false, false));
        if (heldTicks < GunMath.MINIGUN_SPIN_UP && heldTicks % 4 == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.MINECART_RIDING, SoundSource.PLAYERS, 0.4f, 0.8f + heldTicks / 20f);
        }
    }

    /** One bullet, with a little spread. */
    public static void shoot(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 aim) {
        shoot(level, shooter, from, aim, 0.04);
    }

    public static void shoot(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 aim, double spread) {
        Vec3 dir = aim.normalize().add(level.random.triangle(0, spread), level.random.triangle(0, spread), level.random.triangle(0, spread));
        List<LivingEntity> hits = Beam.trace(level, shooter, from, dir, RANGE, COLOR, false);
        if (!hits.isEmpty()) {
            // Bullets land every other tick, faster than the usual half-second of hit immunity: every one counts.
            hits.get(0).invulnerableTime = 0;
            Beam.hurt(level, shooter, hits.get(0), GunMath.MINIGUN_DAMAGE);
        }
        GunFx.shot(level, shooter, Gun.MINIGUN);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.minigun.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
