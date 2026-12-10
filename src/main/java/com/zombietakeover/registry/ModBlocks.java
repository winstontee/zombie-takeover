package com.zombietakeover.registry;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.block.SupplyCrateBlock;
import com.zombietakeover.city.LotType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ZombieTakeover.MODID);

    public static final DeferredBlock<SupplyCrateBlock> FOOD_CRATE = BLOCKS.register("food_crate",
            () -> new SupplyCrateBlock(LotType.MARKET, crate(MapColor.COLOR_ORANGE)));
    public static final DeferredBlock<SupplyCrateBlock> AMMO_CRATE = BLOCKS.register("ammo_crate",
            () -> new SupplyCrateBlock(LotType.DEPOT, crate(MapColor.COLOR_GREEN)));

    private static BlockBehaviour.Properties crate(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(1.0f, 1200f).sound(SoundType.WOOD).noLootTable();
    }

    private ModBlocks() {}
}
