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
        if (!GunMath.autoShotgunFires(getUseDuration(stack, user) - remaining)) return;
        if (!Beam.spendCells(player, GunMath.AUTO_SHOTGUN_CELLS)) {
            player.stopUsingItem();
            Beam.dryFire(player);
            return;
        }
        PlasmaShotgunItem.blast(sl, player, player.getEyePosition(), player.getLookAngle(), Gun.AUTO_SHOTGUN);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) { return 72000; }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.auto_shotgun.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
