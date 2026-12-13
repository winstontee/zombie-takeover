package com.capybarasurvival.debug;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.world.Wetlands;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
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
                .then(Commands.literal("status").executes(c -> status(c.getSource()))));
    }

    static void say(CommandSourceStack src, String line) {
        LOG.info(line);
        if (src.getEntity() != null) src.sendSystemMessage(Component.literal(line));
    }

    private static int status(CommandSourceStack src) {
        ServerLevel ow = src.getServer().overworld();
        var players = src.getServer().getPlayerList().getPlayers();
        say(src, "STATUS wetlands=" + Wetlands.isWetlands(ow) + " players=" + players.size());
        for (ServerPlayer p : players) say(src, playerLine(p));
        return 1;
    }

    static String playerLine(ServerPlayer p) {
        return "PLAYER " + p.getGameProfile().getName() + " capybara=" + Wetlands.isCapybara(p)
                + " width=" + p.getBbWidth();
    }
}
