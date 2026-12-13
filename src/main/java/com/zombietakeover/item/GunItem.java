package com.zombietakeover.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Every gun: never swung like a sword, so the two-handed aim holds while firing. */
public class GunItem extends Item {
    public GunItem(Properties properties) { super(properties); }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity, InteractionHand hand) {
        return true;
    }
}
