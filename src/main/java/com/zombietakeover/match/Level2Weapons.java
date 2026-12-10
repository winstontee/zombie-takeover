package com.zombietakeover.match;

import com.zombietakeover.registry.ModItems;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/** The weapon each survivor's share of the warehouse holds: the four Level 2 guns, in turn. */
public final class Level2Weapons {
    private Level2Weapons() {}

    public static List<ItemStack> forSurvivor(int i) {
        return List.of(switch (Math.floorMod(i, 4)) {
            case 0 -> new ItemStack(ModItems.MINIGUN.get());
            case 1 -> new ItemStack(ModItems.AUTO_SHOTGUN.get());
            case 2 -> new ItemStack(ModItems.TESLA_GUN.get());
            default -> new ItemStack(ModItems.ROCKET_LAUNCHER.get());
        });
    }
}
