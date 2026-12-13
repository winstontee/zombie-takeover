package com.capybarasurvival.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

/** Vanilla overworld terrain. Its own type only so the mod can tell a Capybara Wetlands world from any other. */
public class WetlandsChunkGenerator extends NoiseBasedChunkGenerator {
    public static final MapCodec<WetlandsChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource),
            NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(WetlandsChunkGenerator::settingsHolder)
    ).apply(i, WetlandsChunkGenerator::new));

    public WetlandsChunkGenerator(BiomeSource biomeSource, Holder<NoiseGeneratorSettings> settings) {
        super(biomeSource, settings);
    }

    private Holder<NoiseGeneratorSettings> settingsHolder() { return generatorSettings(); }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }
}
