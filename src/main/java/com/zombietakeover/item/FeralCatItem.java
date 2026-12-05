package com.zombietakeover.item;

import com.zombietakeover.entity.FeralCat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A sack with a very angry cat in it. Open it and the cat goes for the nearest enemy. */
public class FeralCatItem extends Item {
    public FeralCatItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl) {
            Vec3 look = player.getLookAngle();
            Vec3 at = player.position().add(look.x * 1.5, 0, look.z * 1.5);
            FeralCat.release(sl, player, at);
        }
        player.getCooldowns().addCooldown(this, 20);
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
