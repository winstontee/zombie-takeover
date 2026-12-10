package com.zombietakeover.match;

import com.zombietakeover.registry.ModItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

/** What the Level 2 warehouse holds, scaled to how many survivors made it underground. One list per chest. */
public final class WarehouseStock {
    public static final int CHEST_SLOTS = 27;

    private WarehouseStock() {}

    public static List<List<ItemStack>> fill(RandomSource random, int survivors) {
        int n = Math.max(1, survivors);
        List<ItemStack> weapons = new ArrayList<>();
        for (int i = 0; i < n; i++) weapons.addAll(Level2Weapons.forSurvivor(i));
        List<ItemStack> cells = stacks(new ItemStack(ModItems.ENERGY_CELL.get()), 16 * n);

        List<ItemStack> armour = new ArrayList<>();
        int diamond = (n + 2) / 3;
        for (int i = 0; i < n; i++) {
            boolean d = i < diamond;
            armour.add(new ItemStack(d ? Items.DIAMOND_HELMET : Items.IRON_HELMET));
            armour.add(new ItemStack(d ? Items.DIAMOND_CHESTPLATE : Items.IRON_CHESTPLATE));
            armour.add(new ItemStack(d ? Items.DIAMOND_LEGGINGS : Items.IRON_LEGGINGS));
            armour.add(new ItemStack(d ? Items.DIAMOND_BOOTS : Items.IRON_BOOTS));
        }
        List<ItemStack> shields = new ArrayList<>();
        for (int i = 0; i < (n + 1) / 2; i++) shields.add(new ItemStack(Items.SHIELD));

        List<ItemStack> supplies = new ArrayList<>();
        for (int i = 0; i < 2 * n; i++) {
            ItemStack potion = new ItemStack(Items.POTION);
            potion.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.STRONG_HEALING));
            supplies.add(potion);
        }
        supplies.addAll(stacks(new ItemStack(Items.COOKED_BEEF), 4 * n));
        supplies.addAll(stacks(new ItemStack(Items.BREAD), 4 * n));

        List<List<ItemStack>> chests = new ArrayList<>();
        for (List<ItemStack> kind : List.of(weapons, cells, armour, shields, supplies)) {
            Collections.shuffle(kind, new java.util.Random(random.nextLong()));
            for (int i = 0; i < kind.size(); i += CHEST_SLOTS) {
                chests.add(new ArrayList<>(kind.subList(i, Math.min(kind.size(), i + CHEST_SLOTS))));
            }
        }
        return chests;
    }

    /** {@code count} of an item split into full stacks. */
    private static List<ItemStack> stacks(ItemStack proto, int count) {
        List<ItemStack> out = new ArrayList<>();
        int max = proto.getMaxStackSize();
        for (int left = count; left > 0; left -= max) out.add(proto.copyWithCount(Math.min(max, left)));
        return out;
    }
}
