package com.zombietakeover.item;

import com.zombietakeover.entity.ThrownJunk;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Something to throw when there's nothing better: baseballs, rocks, fruit. Weak, but better than bare hands.
 * Fruit splats; balls and rocks land where they hit and can be picked up again.
 */
public class JunkItem extends Item {
    public final float damage;
    public final double knockback;
    public final float velocity;
    public final boolean splats;
    public final int cooldown;

    public JunkItem(Properties props, float damage, double knockback, float velocity, boolean splats, int cooldown) {
        super(props);
        this.damage = damage;
        this.knockback = knockback;
        this.velocity = velocity;
        this.splats = splats;
        this.cooldown = cooldown;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6f, 0.8f);
        if (!level.isClientSide) {
            ThrownJunk j = new ThrownJunk(level, player);
            j.setItem(stack.copyWithCount(1));
            j.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, velocity, 1.0f);
            level.addFreshEntity(j);
        }
        player.getCooldowns().addCooldown(this, cooldown);
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
