package com.capybarasurvival.debug;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** In a world that isn't Capybara Wetlands, a player who logs in stays an ordinary player. */
final class NormalWorldChecks {
    private NormalWorldChecks() {}

    static void run(ServerLevel level, BlockPos at) {
        ServerPlayer p = SelfTest.fakePlayer(level, at);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().add(new ItemStack(Items.APPLE));
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(p));
        p.refreshDimensions();
        SelfTest.check(Math.abs(p.getBbWidth() - 0.6f) < 1e-4 && Math.abs(p.getBbHeight() - 1.8f) < 1e-4, "normal_full_size",
                "size " + p.getBbWidth() + "x" + p.getBbHeight());
        SelfTest.check(p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL, "normal_keeps_mode", "mode " + p.gameMode.getGameModeForPlayer());
        SelfTest.check(p.getInventory().contains(new ItemStack(Items.APPLE)), "normal_keeps_items", "inventory was cleared");
        SelfTest.check(p.getAttributeValue(Attributes.OXYGEN_BONUS) == 0, "normal_no_capybara_attributes",
                "oxygen bonus " + p.getAttributeValue(Attributes.OXYGEN_BONUS));
    }
}
