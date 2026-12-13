package com.capybarasurvival.world;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Whether a level is the Capybara Wetlands, where every player is a capybara. */
public final class Wetlands {
    private Wetlands() {}

    /** True for the overworld of a Capybara Wetlands world (server side only). */
    public static boolean isWetlands(@Nullable Level level) {
        return level instanceof ServerLevel sl && sl.dimension() == Level.OVERWORLD
                && sl.getChunkSource().getGenerator() instanceof WetlandsChunkGenerator;
    }

    /** A player who plays as a capybara: in the Wetlands and not in creative or spectator. */
    public static boolean isCapybara(Player p) {
        return !p.isCreative() && !p.isSpectator() && isWetlands(p.level());
    }
}
