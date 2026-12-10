package com.zombietakeover.match;

import com.zombietakeover.registry.ModItems;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/** The weapon each survivor's share of the warehouse holds. The four Level 2 guns replace these in build 2. */
public final class Level2Weapons {
    private Level2Weapons() {}

    public static List<ItemStack> forSurvivor(int i) {
        return List.of(switch (Math.floorMod(i, 4)) {
            case 0 -> new ItemStack(ModItems.PULSE_SMG.get());
            case 1 -> new ItemStack(ModItems.PLASMA_SHOTGUN.get());
            case 2 -> new ItemStack(ModItems.LASER_GUN.get());
            default -> new ItemStack(ModItems.RAILGUN.get());
        });
    }
}
