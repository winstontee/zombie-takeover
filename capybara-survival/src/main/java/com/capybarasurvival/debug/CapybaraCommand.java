package com.capybarasurvival.debug;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.run.RunManager;
import com.capybarasurvival.spawn.PredatorSpawner;
import com.capybarasurvival.world.Wetlands;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;

/** {@code /capybara status|selftest|newrun}. Used by tools/smoke_test.sh against a live dedicated server. */
@EventBusSubscriber(modid = CapybaraSurvival.MODID)
public final class CapybaraCommand {
    static final Logger LOG = LogUtils.getLogger();

    private CapybaraCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("capybara")
                .then(Commands.literal("status").executes(c -> status(c.getSource())))
                .then(Commands.literal("selftest").requires(s -> s.hasPermission(2)).executes(c -> selftest(c.getSource())))
                .then(Commands.literal("newrun").requires(s -> s.hasPermission(2)).executes(c -> newRun(c.getSource()))));
    }

    static void say(CommandSourceStack src, String line) {
        LOG.info(line);
        if (src.getEntity() != null) src.sendSystemMessage(Component.literal(line));
    }

    private static int status(CommandSourceStack src) {
        ServerLevel ow = src.getServer().overworld();
        var players = src.getServer().getPlayerList().getPlayers();
        say(src, "STATUS wetlands=" + Wetlands.isWetlands(ow) + " players=" + players.size());
        if (Wetlands.isWetlands(ow)) {
            RunManager runs = RunManager.get(ow);
            say(src, "RUNS saved=" + runs.savedRuns() + " best_total=" + runs.bestTotal());
        }
        for (ServerPlayer p : players) say(src, playerLine(p));
        return 1;
    }

    /** Starts the caller's run over without dying (no stats screen, best kept). For testing. */
    private static int newRun(CommandSourceStack src) {
        if (!(src.getEntity() instanceof ServerPlayer p) || !Wetlands.isCapybara(p)) {
            src.sendFailure(Component.literal("Only a capybara in the Capybara Wetlands can start a new run."));
            return 0;
        }
        RunManager.get(p.serverLevel()).newRun(p);
        say(src, "NEWRUN " + p.getGameProfile().getName());
        return 1;
    }

    private static int selftest(CommandSourceStack src) {
        ServerLevel level = src.getServer().overworld();
        SelfTest.begin(src);
        if (!Wetlands.isWetlands(level)) {
            SelfTest.check(true, "not_wetlands", "");
            NormalWorldChecks.run(level, level.getSharedSpawnPos());
            SelfTest.finish();
            return 1;
        }
        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos sky = new BlockPos(spawn.getX(), 230, spawn.getZ());
        SelfTest.forceLoad(level, sky, 40);
        try {
            PlayerChecks.run(level, sky);
            RunChecks.run(level, sky.offset(12, 0, 0));
            HerdChecks.run(level, sky.offset(24, 0, 0));
            CatChecks.run(level, sky);
            WaterChecks.run(level, sky);
            SpawnChecks.run(level, 400);
        } catch (RuntimeException e) {
            LOG.error("selftest crashed", e);
            SelfTest.check(false, "crash", e.toString());
        }
        SelfTest.finish();
        return 1;
    }

    static String playerLine(ServerPlayer p) {
        return "PLAYER " + p.getGameProfile().getName() + " capybara=" + Wetlands.isCapybara(p)
                + " width=" + p.getBbWidth()
                + (Wetlands.isCapybara(p) ? " day=" + RunManager.get(p.serverLevel()).day(p) + " best=" + RunManager.get(p.serverLevel()).best(p.getUUID())
                + " predators=" + PredatorSpawner.countByKind(PredatorSpawner.predatorsNear(p.serverLevel(), p.blockPosition())) : "");
    }
}
