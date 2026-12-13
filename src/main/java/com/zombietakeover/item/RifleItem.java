package com.zombietakeover.item;

import net.minecraft.server.level.ServerLevel;
import com.zombietakeover.Config;
import com.zombietakeover.entity.Bullet;
import com.zombietakeover.registry.ModItems;
import net.minecraft.network.chat.Component;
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

/** The guards' rifle. Human players can fire it too: right-click, one Bullet per shot. */
public class RifleItem extends GunItem {
    static final int COOLDOWN_TICKS = 12;

    public RifleItem(Properties props) {
        super(props);
    }

    @Override
    public Gun gun() { return Gun.RIFLE; }

    @Override
    public void fire(ServerLevel level, Player player, ItemStack stack, boolean aiming) {
        Bullet bullet = new Bullet(level, player, Config.PLAYER_RIFLE_DAMAGE.get().floatValue());
        bullet.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 3.2f, Ads.spread(0.4f, aiming));
        level.addFreshEntity(bullet);
        GunFx.shot(level, player, Gun.RIFLE);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.rifle.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
