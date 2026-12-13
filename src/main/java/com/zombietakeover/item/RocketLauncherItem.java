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
public class RocketLauncherItem extends GunItem {
    public static final int COOLDOWN_TICKS = 30;
    public static final float SPEED = 1.8f;

    public RocketLauncherItem(Properties props) { super(props); }

    @Override
    public Gun gun() { return Gun.ROCKET_LAUNCHER; }

    @Override
    public void fire(ServerLevel level, Player player, ItemStack stack, boolean aiming) {
        launch(level, player, player.getLookAngle());
    }

    public static Rocket launch(ServerLevel level, LivingEntity shooter, Vec3 aim) {
        Rocket r = new Rocket(level, shooter);
        r.shoot(aim.x, aim.y, aim.z, SPEED, 0.5f);
        level.addFreshEntity(r);
        GunFx.shot(level, shooter, Gun.ROCKET_LAUNCHER);
        return r;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.rocket_launcher.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
