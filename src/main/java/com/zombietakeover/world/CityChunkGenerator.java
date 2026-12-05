package com.zombietakeover.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zombietakeover.Config;
import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.city.CityLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/** Flat grassland with the city painted on top, chunk by chunk, from the seed-derived {@link CityLayout}. */
public class CityChunkGenerator extends FlatLevelSource {
    public static final MapCodec<CityChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            FlatLevelGeneratorSettings.CODEC.fieldOf("settings").forGetter(FlatLevelSource::settings)
    ).apply(i, CityChunkGenerator::new));

    private static final Map<Long, CityLayout> LAYOUTS = new ConcurrentHashMap<>();

    public CityChunkGenerator(FlatLevelGeneratorSettings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    public static long citySeed(RandomState randomState) {
        return randomState.getOrCreateRandomFactory(ZombieTakeover.id("city")).at(0, 0, 0).nextLong();
    }

    public static CityLayout layoutFor(RandomState randomState) {
        return LAYOUTS.computeIfAbsent(citySeed(randomState),
                s -> CityLayout.generate(s, Config.MARKETS.get(), Config.DEPOTS.get()));
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structures, ChunkAccess chunk) {
        return super.fillFromNoise(blender, randomState, structures, chunk).thenApply(c -> {
            paintCity(c, layoutFor(randomState));
            return c;
        });
    }

    private static void paintCity(ChunkAccess chunk, CityLayout layout) {
        int baseX = chunk.getPos().getMinBlockX(), baseZ = chunk.getPos().getMinBlockZ();
        int reach = layout.half() + 2;
        if (baseX > reach || baseZ > reach || baseX + 15 < -reach - 1 || baseZ + 15 < -reach - 1) return;
        Heightmap ocean = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = baseX + lx, z = baseZ + lz;
                for (int dy = -1; dy <= CityBuilder.MAX_HEIGHT; dy++) {
                    BlockState state = CityBuilder.blockAt(layout, x, dy, z);
                    if (state == null) continue;
                    int y = CityBuilder.FLOOR_Y + dy;
                    chunk.setBlockState(pos.set(lx, y, lz), state, false);
                    ocean.update(lx, y, lz, state);
                    surface.update(lx, y, lz, state);
                }
            }
        }
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        // The match spawns the city's population itself.
    }
}
