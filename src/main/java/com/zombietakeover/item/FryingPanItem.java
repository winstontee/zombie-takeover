package com.zombietakeover.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;

/** About as strong as a stone sword, with a lot more knockback and a loud clang. */
public class FryingPanItem extends SwordItem {
    public FryingPanItem(Tier tier, Properties props) { super(tier, props); }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.5f, 1.6f);
        return super.hurtEnemy(stack, target, attacker);
    }
}
