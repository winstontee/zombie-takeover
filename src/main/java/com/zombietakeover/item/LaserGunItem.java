package com.zombietakeover.item;

import com.zombietakeover.Config;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** A heavy energy beam: right-click, one Energy Cell per shot, about one shot a second. */
public class LaserGunItem extends GunItem {
    public static final double RANGE = 48;
    public static final int COOLDOWN_TICKS = 20;
    public static final int COLOR = 0xFF3030;

    public LaserGunItem(Properties props) { super(props); }

    @Override
    public Gun gun() { return Gun.LASER; }

    @Override
    public void fire(ServerLevel level, Player player, ItemStack stack, boolean aiming) {
        Beam.fire(level, player, player.getEyePosition(), player.getLookAngle(), RANGE, Config.LASER_DAMAGE.get().floatValue(), COLOR);
        GunFx.shot(level, player, Gun.LASER);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.laser_gun.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
