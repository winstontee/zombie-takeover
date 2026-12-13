package com.capybarasurvival.spawn;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.entity.WildCapybara;
import com.capybarasurvival.registry.ModEntities;
import com.capybarasurvival.run.Respawn;
import com.capybarasurvival.world.Wetlands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/** Herds of 4–8 wild capybaras: one around every new capybara, and fresh ones out of sight as predators thin them out. */
@EventBusSubscriber(modid = CapybaraSurvival.MODID)
public final class HerdSpawner {
    public static final int CHECK_TICKS = 1200, MIN_NEARBY = 4, NEARBY_RANGE = 64;

    private HerdSpawner() {}

    public static int spawnHerd(ServerLevel level, BlockPos near, RandomSource random) {
        int want = 4 + random.nextInt(5), made = 0;
        for (int i = 0; i < want * 4 && made < want; i++) {
            BlockPos spot = standable(level, near.offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4));
            if (spot == null) continue;
            WildCapybara c = ModEntities.WILD_CAPYBARA.get().create(level);
            if (c == null) continue;
            c.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, random.nextFloat() * 360f, 0);
            c.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            if (level.addFreshEntity(c)) made++;
        }
        return made;
    }

    /** A spot near {@code pos} (within 3 up or 6 down) with solid ground below and room for a capybara. */
    private static @Nullable BlockPos standable(ServerLevel level, BlockPos pos) {
        for (int dy = 3; dy >= -6; dy--) {
            BlockPos p = pos.offset(0, dy, 0);
            if (level.getBlockState(p.below()).isSolid() && level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                    && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) return p;
        }
        return null;
    }

    public static int capybarasNear(ServerLevel level, BlockPos pos, double range) {
        return level.getEntitiesOfClass(WildCapybara.class, new AABB(pos).inflate(range)).size();
    }

    /** A herd around {@code pos}, unless one is already there. */
    public static void ensureHerd(ServerLevel level, BlockPos pos) {
        if (capybarasNear(level, pos, 16) < 3) spawnHerd(level, pos, level.getRandom());
    }

    private record Later(ServerLevel level, BlockPos pos, long due) {}

    private static final List<Later> LATER = new ArrayList<>();

    /**
     * {@link #ensureHerd} a second from now, with the chunks held loaded meanwhile: right after a respawn or login the
     * player's own chunks aren't entity-ticking yet, so a herd spawned at once would be invisible to the count.
     */
    public static void ensureHerdSoon(ServerLevel level, BlockPos pos) {
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(pos), 2, pos);
        LATER.add(new Later(level, pos.immutable(), level.getGameTime() + 20));
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().overworld();
        if (!LATER.isEmpty()) {
            List<Later> due = LATER.stream().filter(l -> l.level().getGameTime() >= l.due()).toList();
            LATER.removeAll(due);
            due.forEach(l -> ensureHerd(l.level(), l.pos()));
        }
        if (level.getGameTime() % CHECK_TICKS != 0 || !Wetlands.isWetlands(level)) return;
        for (ServerPlayer p : level.players()) {
            if (!Wetlands.isCapybara(p) || capybarasNear(level, p.blockPosition(), NEARBY_RANGE) >= MIN_NEARBY) continue;
            BlockPos spot = Respawn.findSpot(level, p.blockPosition(), 32, 32, level.getRandom());
            if (!canSee(level, p, spot)) spawnHerd(level, spot, level.getRandom());
        }
    }

    static boolean canSee(ServerLevel level, ServerPlayer p, BlockPos spot) {
        Vec3 to = Vec3.atCenterOf(spot.above());
        return level.clip(new ClipContext(p.getEyePosition(), to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p))
                .getType() == HitResult.Type.MISS;
    }
}
