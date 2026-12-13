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

    public static void laterCheck(int ticks, String name, BooleanSupplier ok, String detail) {
        later(ticks, () -> check(ok.getAsBoolean(), name, detail));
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
