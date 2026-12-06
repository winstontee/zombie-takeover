package com.zombietakeover.item;

import com.zombietakeover.Config;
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
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Fully automatic: hold right-click to fire a light pulse every few ticks, one Energy Cell each. */
public class PulseSmgItem extends Item {
    public static final double RANGE = 32;
    public static final int FIRE_INTERVAL = 3;
    public static final int COLOR = 0x40E0FF;

    public PulseSmgItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        if (Beam.findCells(player).isEmpty() && !player.getAbilities().instabuild) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.6f, 1.8f);
            return InteractionResultHolder.fail(gun);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(gun);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(level instanceof ServerLevel sl) || !(user instanceof Player player)) return;
        if ((getUseDuration(stack, user) - remaining) % FIRE_INTERVAL != 0) return;
        ItemStack cells = Beam.findCells(player);
        if (cells.isEmpty() && !player.getAbilities().instabuild) {
            player.stopUsingItem();
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.6f, 1.8f);
            return;
        }
        Vec3 dir = player.getLookAngle().add(sl.random.triangle(0, 0.03), sl.random.triangle(0, 0.03), sl.random.triangle(0, 0.03));
        Beam.fire(sl, player, player.getEyePosition(), dir, RANGE, Config.PULSE_DAMAGE.get().floatValue(), COLOR);
        if (!player.getAbilities().instabuild) cells.shrink(1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.7f, 2.0f);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) { return 72000; }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.pulse_smg.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
