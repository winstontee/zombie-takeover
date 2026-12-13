package com.capybarasurvival.spawn;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.entity.Predator;
import com.capybarasurvival.registry.ModEntities;
import com.capybarasurvival.rules.PredatorCaps;
import com.capybarasurvival.rules.PredatorKind;
import com.capybarasurvival.run.RunManager;
import com.capybarasurvival.world.WaterProximity;
import com.capybarasurvival.world.Wetlands;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Keeps each capybara player's surroundings stocked with predators, up to the cap for the day they're on: every 5 s,
 * one spawn of whichever kind is furthest under its cap, 24–64 blocks away, out of sight, in that kind's habitat.
 */
@EventBusSubscriber(modid = CapybaraSurvival.MODID)
public final class PredatorSpawner {
    public static final int MIN_DISTANCE = 24, MAX_DISTANCE = 64, COUNT_RANGE = 96, TICK_EVERY = 100, TRIES = 12;
    /** Half-angle of the view cone, as a cosine (about 70°). */
    public static final double VIEW_COSINE = 0.34;

    private static final Set<ResourceKey<Biome>> JAGUAR_BIOMES = Set.of(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.RIVER, Biomes.BAMBOO_JUNGLE);
    private static final Set<ResourceKey<Biome>> PUMA_BIOMES = Set.of(Biomes.SAVANNA, Biomes.PLAINS, Biomes.SPARSE_JUNGLE, Biomes.SAVANNA_PLATEAU);
    private static final Set<ResourceKey<Biome>> CAIMAN_BIOMES = Set.of(Biomes.RIVER, Biomes.SWAMP, Biomes.MANGROVE_SWAMP);
    private static final Set<ResourceKey<Biome>> ANACONDA_BIOMES = Set.of(Biomes.SWAMP, Biomes.MANGROVE_SWAMP);

    private PredatorSpawner() {}

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().overworld();
        if (level.getGameTime() % TICK_EVERY != 0 || !Wetlands.isWetlands(level)) return;
        for (ServerPlayer p : level.players()) if (Wetlands.isCapybara(p) && p.isAlive()) tickFor(level, p);
    }

    /** One spawn attempt for one player. */
    public static void tickFor(ServerLevel level, ServerPlayer p) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        Map<PredatorKind, Integer> caps = PredatorCaps.caps(RunManager.get(level).day(p));
        Map<PredatorKind, Integer> have = countByKind(predatorsNear(level, p.blockPosition()));
        List<PredatorKind> lacking = new ArrayList<>();
        for (PredatorKind k : PredatorKind.values()) if (have.getOrDefault(k, 0) < caps.get(k)) lacking.add(k);
        lacking.sort(Comparator.comparingInt(k -> have.getOrDefault(k, 0) - caps.get(k)));
        for (PredatorKind k : lacking) {
            BlockPos spot = findSpot(level, p, k, level.getRandom());
            if (spot != null) {
                spawn(level, k, spot);
                return;
            }
        }
    }

    public static List<Predator> predatorsNear(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(Predator.class, new AABB(pos).inflate(COUNT_RANGE), Predator::isAlive);
    }

    public static Map<PredatorKind, Integer> countByKind(List<Predator> list) {
        Map<PredatorKind, Integer> m = new EnumMap<>(PredatorKind.class);
        for (Predator p : list) m.merge(p.kind(), 1, Integer::sum);
        return m;
    }

    /** Whether the player could see {@code pos}: inside their view cone with nothing solid in the way. */
    public static boolean inView(ServerLevel level, ServerPlayer p, BlockPos pos) {
        Vec3 eye = p.getEyePosition(), target = Vec3.atCenterOf(pos.above());
        Vec3 to = target.subtract(eye);
        if (to.lengthSqr() < 1e-6) return true;
        if (p.getViewVector(1f).dot(to.normalize()) < VIEW_COSINE) return false;
        return level.clip(new ClipContext(eye, target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
    }

    private static @Nullable BlockPos findSpot(ServerLevel level, ServerPlayer p, PredatorKind kind, RandomSource random) {
        for (int i = 0; i < TRIES; i++) {
            double angle = random.nextDouble() * Math.PI * 2, dist = MIN_DISTANCE + random.nextDouble() * (MAX_DISTANCE - MIN_DISTANCE);
            int x = p.getBlockX() + (int) Math.round(Math.cos(angle) * dist), z = p.getBlockZ() + (int) Math.round(Math.sin(angle) * dist);
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            BlockPos spot = fits(level, kind, top);
            if (spot != null && !inView(level, p, spot)) return spot;
        }
        return null;
    }

    /** Where in this column a {@code kind} would spawn, or null if the column isn't its habitat. {@code top} is the first air above. */
    static @Nullable BlockPos fits(ServerLevel level, PredatorKind kind, BlockPos top) {
        BlockPos below = top.below();
        boolean water = level.getFluidState(below).is(FluidTags.WATER);
        var biome = level.getBiome(below);
        return switch (kind) {
            case JAGUAR -> !water && solidGround(level, below) && JAGUAR_BIOMES.stream().anyMatch(biome::is)
                    && WaterProximity.blocksFromWater(level, top, 8) <= 8 ? top : null;
            case PUMA -> !water && solidGround(level, below) && PUMA_BIOMES.stream().anyMatch(biome::is)
                    && WaterProximity.blocksFromWater(level, top, 8) > 8 ? top : null;
            case CAIMAN -> water && level.getFluidState(below.below()).is(FluidTags.WATER) && CAIMAN_BIOMES.stream().anyMatch(biome::is)
                    ? below.below() : null;
            case ANACONDA -> water && ANACONDA_BIOMES.stream().anyMatch(biome::is) ? below : null;
        };
    }

    private static boolean solidGround(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).isSolid() && !level.getBlockState(pos).is(net.minecraft.tags.BlockTags.LEAVES);
    }

    static EntityType<? extends Predator> type(PredatorKind kind) {
        return switch (kind) {
            case JAGUAR -> ModEntities.JAGUAR.get();
            case PUMA -> ModEntities.PUMA.get();
            case CAIMAN -> ModEntities.CAIMAN.get();
            case ANACONDA -> ModEntities.ANACONDA.get();
        };
    }

    private static void spawn(ServerLevel level, PredatorKind kind, BlockPos spot) {
        Predator mob = type(kind).create(level);
        if (mob == null) return;
        mob.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.getRandom().nextFloat() * 360f, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.NATURAL, null);
        level.addFreshEntity(mob);
    }
}
