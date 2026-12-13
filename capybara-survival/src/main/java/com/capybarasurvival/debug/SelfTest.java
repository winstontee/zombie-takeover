package com.capybarasurvival.debug;

import com.capybarasurvival.CapybaraSurvival;
import com.mojang.authlib.GameProfile;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * The plumbing for {@code /capybara selftest}: PASS/FAIL lines, checks deferred by a number of server ticks,
 * a test arena high in the sky, and fake players. Prints {@code SELFTEST DONE ok|failed} once every check has run.
 */
@EventBusSubscriber(modid = CapybaraSurvival.MODID)
public final class SelfTest {
    private record Pending(long due, Runnable run) {}

    private static final List<Pending> PENDING = new ArrayList<>();
    private static CommandSourceStack src;
    private static int failures, checks;
    private static long now;
    private static int fakeCounter;

    private SelfTest() {}

    static void begin(CommandSourceStack source) {
        src = source;
        failures = 0;
        checks = 0;
        PENDING.clear();
        finishing = false;
    }

    public static void check(boolean ok, String name, String detail) {
        checks++;
        if (!ok) failures++;
        CapybaraCommand.say(src, (ok ? "SELFTEST PASS " : "SELFTEST FAIL ") + name + (ok ? "" : ": " + detail));
    }

    /** Runs {@code check} after {@code ticks} server ticks. */
    public static void later(int ticks, Runnable check) {
        long due = now + ticks;
        PENDING.add(new Pending(due, () -> {
            try {
                check.run();
            } catch (RuntimeException e) {
                CapybaraSurvival.LOG.error("selftest step threw", e);
                check(false, "exception", e.toString());
            }
        }));
    }

    /** {@code detail} is worked out when the check runs, so a failure shows the state at that moment. */
    public static void laterCheck(int ticks, String name, BooleanSupplier ok, java.util.function.Supplier<String> detail) {
        later(ticks, () -> {
            boolean pass = ok.getAsBoolean();
            check(pass, name, pass ? "" : detail.get());
        });
    }

    /** Call once every check has been scheduled. */
    static void finish() { finishing = true; }

    private static boolean finishing;

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        now++;
        if (PENDING.isEmpty()) {
            if (finishing) {
                finishing = false;
                CapybaraCommand.say(src, "SELFTEST DONE " + (failures == 0 ? "ok" : "failed") + " checks=" + checks + " failures=" + failures);
            }
            return;
        }
        List<Pending> due = new ArrayList<>();
        PENDING.removeIf(p -> {
            if (p.due() <= now) {
                due.add(p);
                return true;
            }
            return false;
        });
        due.forEach(p -> p.run().run());
    }

    /** A fresh fake player standing at {@code pos}. */
    public static ServerPlayer fakePlayer(ServerLevel level, BlockPos pos) {
        String name = "capytest" + (fakeCounter++);
        ServerPlayer p = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
        p.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        return p;
    }

    /**
     * A test arena: a {@code size}×{@code size} floor at {@code origin} with open sky, its chunks forced loaded.
     * Spawn mobs into it a few ticks later, once the forced chunks are entity-ticking.
     */
    public static void arena(ServerLevel level, BlockPos origin, int size, BlockState floor) {
        forceLoad(level, origin, size);
        platform(level, origin, size, 6, floor);
    }

    /**
     * Force-loads (as /forceload does) the chunks under a square. Besides keeping them loaded, a level with forced
     * chunks keeps ticking entities when no player is online, which a dedicated test server never has.
     */
    public static void forceLoad(ServerLevel level, BlockPos origin, int size) {
        for (int cx = (origin.getX() - 16) >> 4; cx <= (origin.getX() + size + 16) >> 4; cx++) {
            for (int cz = (origin.getZ() - 16) >> 4; cz <= (origin.getZ() + size + 16) >> 4; cz++) level.setChunkForced(cx, cz, true);
        }
    }

    /** Sets the time of day ({@code 0..23999}) without changing which day it is. */
    public static void timeOfDay(ServerLevel level, long t) {
        level.setDayTime(Math.floorDiv(level.getDayTime(), 24000L) * 24000L + t);
    }

    /** Spawns {@code type} standing at {@code pos}; {@code frozen} turns its AI off. */
    public static <T extends net.minecraft.world.entity.Mob> T spawn(ServerLevel level, net.minecraft.world.entity.EntityType<T> type, BlockPos pos, boolean frozen) {
        T mob = type.create(level);
        if (mob == null) throw new IllegalStateException("could not create " + type);
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        mob.setNoAi(frozen);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        return mob;
    }

    /** A flat {@code size}×{@code size} floor of {@code floor} at {@code origin}, with {@code air} blocks of air above. */
    public static void platform(ServerLevel level, BlockPos origin, int size, int air, BlockState floor) {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                level.setBlockAndUpdate(origin.offset(x, 0, z), floor);
                for (int y = 1; y <= air; y++) level.setBlockAndUpdate(origin.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }
        }
    }
}
