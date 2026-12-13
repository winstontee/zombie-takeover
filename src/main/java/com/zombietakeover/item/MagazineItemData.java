package com.zombietakeover.item;

import com.zombietakeover.registry.ModComponents;
import net.minecraft.world.item.ItemStack;

/** Reads and writes the shots left in a gun item. A gun that has never been fired is full. */
public final class MagazineItemData {
    private MagazineItemData() {}

    public static int get(ItemStack stack, GunStats s) {
        return Math.max(0, Math.min(s.mag(), stack.getOrDefault(ModComponents.MAG.get(), s.mag())));
    }

    public static void set(ItemStack stack, int shots) {
        stack.set(ModComponents.MAG.get(), Math.max(0, shots));
    }
}
