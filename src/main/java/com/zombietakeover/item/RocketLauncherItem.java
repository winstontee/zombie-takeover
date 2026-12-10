package com.zombietakeover.item;

import com.zombietakeover.entity.Rocket;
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

import java.util.List;

/** Fires a rocket that bursts on the first zombie or wall it meets: three Energy Cells a shot. */
public class RocketLauncherItem extends Item {
    public static final int COOLDOWN_TICKS = 30;
    public static final float SPEED = 1.8f;

    public RocketLauncherItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl) {
            if (!Beam.spendCells(player, GunMath.ROCKET_CELLS)) {
                Beam.dryFire(player);
                return InteractionResultHolder.fail(gun);
            }
            launch(sl, player, player.getLookAngle());
        }
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResultHolder.sidedSuccess(gun, level.isClientSide);
    }

    public static Rocket launch(ServerLevel level, LivingEntity shooter, Vec3 aim) {
        Rocket r = new Rocket(level, shooter);
        r.shoot(aim.x, aim.y, aim.z, SPEED, 0.5f);
        level.addFreshEntity(r);
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0f, 0.7f);
        return r;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.rocket_launcher.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
