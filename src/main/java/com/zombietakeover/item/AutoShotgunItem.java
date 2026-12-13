package com.zombietakeover.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/** Hold right-click: a plasma shotgun blast every six ticks, one Energy Cell each. */
public class AutoShotgunItem extends GunItem {
    public AutoShotgunItem(Properties props) { super(props); }

    @Override
    public Gun gun() { return Gun.AUTO_SHOTGUN; }

    @Override
    public void fire(ServerLevel level, Player player, ItemStack stack, boolean aiming) {
        PlasmaShotgunItem.blast(level, player, player.getEyePosition(), player.getLookAngle(), Gun.AUTO_SHOTGUN);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.auto_shotgun.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
