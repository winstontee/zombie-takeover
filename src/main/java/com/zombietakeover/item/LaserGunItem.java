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
public class LaserGunItem extends Item {
    public static final double RANGE = 48;
    public static final int COOLDOWN_TICKS = 20;
    public static final int COLOR = 0xFF3030;

    public LaserGunItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        ItemStack cells = Beam.findCells(player);
        if (cells.isEmpty() && !player.getAbilities().instabuild) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.6f, 1.8f);
            return InteractionResultHolder.fail(gun);
        }
        if (level instanceof ServerLevel sl) {
            Beam.fire(sl, player, player.getEyePosition(), player.getLookAngle(), RANGE, Config.LASER_DAMAGE.get().floatValue(), COLOR);
            if (!player.getAbilities().instabuild) cells.shrink(1);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8f, 2.0f);
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResultHolder.sidedSuccess(gun, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.laser_gun.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
