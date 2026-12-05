package com.zombietakeover.item;

import com.zombietakeover.entity.ThrownPineapple;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Throw it: it bursts where it lands. */
public class PineappleItem extends Item {
    public PineappleItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6f, 0.6f);
        if (!level.isClientSide) {
            ThrownPineapple p = new ThrownPineapple(level, player);
            p.setItem(stack.copyWithCount(1));
            p.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.2f, 1.0f);
            level.addFreshEntity(p);
        }
        player.getCooldowns().addCooldown(this, 10);
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
