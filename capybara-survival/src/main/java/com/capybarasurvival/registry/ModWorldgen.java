package com.capybarasurvival.registry;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.world.WetlandsChunkGenerator;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModWorldgen {
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, CapybaraSurvival.MODID);

    public static final DeferredHolder<MapCodec<? extends ChunkGenerator>, MapCodec<WetlandsChunkGenerator>> WETLANDS =
            GENERATORS.register("wetlands", () -> WetlandsChunkGenerator.CODEC);

    private ModWorldgen() {}
}
