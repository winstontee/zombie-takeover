package com.zombietakeover.registry;

import com.mojang.serialization.MapCodec;
import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.world.CityChunkGenerator;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModWorldgen {
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, ZombieTakeover.MODID);

    public static final DeferredHolder<MapCodec<? extends ChunkGenerator>, MapCodec<CityChunkGenerator>> CITY =
            GENERATORS.register("city", () -> CityChunkGenerator.CODEC);

    private ModWorldgen() {}
}
