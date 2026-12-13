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
public class PulseSmgItem extends GunItem {
    public static final double RANGE = 32;
    public static final int FIRE_INTERVAL = 3;
    public static final int COLOR = 0x40E0FF;

    public PulseSmgItem(Properties props) { super(props); }

    @Override
    public Gun gun() { return Gun.SMG; }

    @Override
    public void fire(ServerLevel level, Player player, ItemStack stack, boolean aiming) {
        double spread = Ads.spread(0.03f, aiming);
        Vec3 dir = player.getLookAngle().add(level.random.triangle(0, spread), level.random.triangle(0, spread), level.random.triangle(0, spread));
        Beam.fire(level, player, player.getEyePosition(), dir, RANGE, Config.PULSE_DAMAGE.get().floatValue(), COLOR);
        GunFx.shot(level, player, Gun.SMG);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.pulse_smg.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
