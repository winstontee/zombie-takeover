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
public class MinigunItem extends Item {
    public static final double RANGE = 32;
    public static final int COLOR = 0xFFD040;

    public MinigunItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        if (Beam.findCells(player).isEmpty() && !player.getAbilities().instabuild) {
            Beam.dryFire(player);
            return InteractionResultHolder.fail(gun);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(gun);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(level instanceof ServerLevel sl) || !(user instanceof Player player)) return;
        int held = getUseDuration(stack, user) - remaining;
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 1, false, false));
        if (held < GunMath.MINIGUN_SPIN_UP) {
            if (held % 4 == 0) level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.MINECART_RIDING, SoundSource.PLAYERS, 0.4f, 0.8f + held / 20f);
            return;
        }
        if (!GunMath.minigunFires(held)) return;
        int shot = (held - GunMath.MINIGUN_SPIN_UP) / GunMath.MINIGUN_INTERVAL;
        if (GunMath.minigunUsesCell(shot) && !Beam.spendCells(player, 1)) {
            player.stopUsingItem();
            Beam.dryFire(player);
            return;
        }
        shoot(sl, player, player.getEyePosition(), player.getLookAngle());
    }

    /** One bullet, with a little spread. */
    public static void shoot(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 aim) {
        Vec3 dir = aim.normalize().add(level.random.triangle(0, 0.04), level.random.triangle(0, 0.04), level.random.triangle(0, 0.04));
        List<LivingEntity> hits = Beam.trace(level, shooter, from, dir, RANGE, COLOR, false);
        if (!hits.isEmpty()) {
            // Bullets land every other tick, faster than the usual half-second of hit immunity: every one counts.
            hits.get(0).invulnerableTime = 0;
            Beam.hurt(level, shooter, hits.get(0), GunMath.MINIGUN_DAMAGE);
        }
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.15f, 2.0f);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) { return 72000; }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.minigun.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
