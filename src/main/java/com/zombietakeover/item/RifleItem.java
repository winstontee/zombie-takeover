package com.zombietakeover.item;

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
public class RifleItem extends Item {
    static final int COOLDOWN_TICKS = 12;

    public RifleItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack rifle = player.getItemInHand(hand);
        ItemStack ammo = findAmmo(player);
        if (ammo.isEmpty() && !player.getAbilities().instabuild) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.6f, 1.4f);
            return InteractionResultHolder.fail(rifle);
        }
        if (!level.isClientSide) {
            Bullet bullet = new Bullet(level, player, Config.PLAYER_RIFLE_DAMAGE.get().floatValue());
            bullet.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 3.2f, 0.4f);
            level.addFreshEntity(bullet);
            if (!player.getAbilities().instabuild) ammo.shrink(1);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.3f, 2.0f);
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResultHolder.sidedSuccess(rifle, level.isClientSide);
    }

    private static ItemStack findAmmo(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(ModItems.BULLET.get())) return s;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.rifle.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
