package com.capybarasurvival.debug;

import com.capybarasurvival.player.CapybaraPlayer;
import com.capybarasurvival.player.GrazeTracker;
import com.capybarasurvival.rules.Breath;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Selftest checks for Task 3: the player is a capybara. */
final class PlayerChecks {
    private PlayerChecks() {}

    static void run(ServerLevel level, BlockPos base) {
        SelfTest.platform(level, base, 8, 4, Blocks.STONE.defaultBlockState());
        ServerPlayer p = SelfTest.fakePlayer(level, base.above());
        CapybaraPlayer.apply(p);

        SelfTest.check(Math.abs(p.getBbWidth() - 0.9f) < 1e-4 && Math.abs(p.getBbHeight() - 0.9f) < 1e-4,
                "size_capybara", "size " + p.getBbWidth() + "x" + p.getBbHeight());
        SelfTest.check(p.gameMode.getGameModeForPlayer() == GameType.ADVENTURE, "adventure_mode", "mode " + p.gameMode.getGameModeForPlayer());
        SelfTest.check(p.getAttributeValue(Attributes.OXYGEN_BONUS) == Breath.oxygenBonusFor(300), "oxygen_bonus_19",
                "oxygen bonus " + p.getAttributeValue(Attributes.OXYGEN_BONUS));
        SelfTest.check(p.getAttributeValue(Attributes.ATTACK_DAMAGE) == 2.0, "bite_2", "attack " + p.getAttributeValue(Attributes.ATTACK_DAMAGE));

        // Grazing a melon: +4 food after a second of chewing, and the melon is gone.
        BlockPos melon = base.offset(2, 1, 0);
        level.setBlockAndUpdate(melon, Blocks.MELON.defaultBlockState());
        p.getFoodData().setFoodLevel(10);
        GrazeTracker.start(p, melon);
        SelfTest.check(p.getFoodData().getFoodLevel() == 10, "graze_takes_time", "ate instantly");
        SelfTest.laterCheck(25, "graze_melon", () -> p.getFoodData().getFoodLevel() == 14 && level.getBlockState(melon).isAir(), () ->
                "food " + p.getFoodData().getFoodLevel() + " block " + level.getBlockState(melon));

        // Grass block turns to dirt.
        BlockPos grass = base.offset(4, 0, 4);
        level.setBlockAndUpdate(grass, Blocks.GRASS_BLOCK.defaultBlockState());
        ServerPlayer p2 = SelfTest.fakePlayer(level, base.offset(4, 1, 3));
        CapybaraPlayer.apply(p2);
        GrazeTracker.start(p2, grass);
        SelfTest.laterCheck(25, "graze_grass_to_dirt", () -> level.getBlockState(grass).is(Blocks.DIRT), () -> "block " + level.getBlockState(grass));

        // No item pickup.
        ItemEntity apple = new ItemEntity(level, p.getX(), p.getY(), p.getZ(), new ItemStack(Items.APPLE));
        apple.setNoPickUpDelay();
        level.addFreshEntity(apple);
        apple.playerTouch(p);
        SelfTest.check(!p.getInventory().contains(new ItemStack(Items.APPLE)) && apple.isAlive(), "no_item_pickup", "picked up the apple");
        apple.discard();

        // No vanilla monsters in the Wetlands.
        Zombie z = EntityType.ZOMBIE.create(level);
        z.moveTo(base.getX() + 4, base.getY() + 1, base.getZ() + 4);
        boolean added = level.addFreshEntity(z);
        SelfTest.check(!added && level.getEntity(z.getUUID()) == null, "no_monsters", "a zombie joined the Wetlands");

        // Logging back in re-applies everything. (Give them a run first: it's a returning player, not a new one.)
        com.capybarasurvival.run.RunManager.get(level).newRun(p);
        CapybaraPlayer.strip(p);
        p.setGameMode(GameType.SURVIVAL);
        p.refreshDimensions();
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(p));
        SelfTest.check(p.gameMode.getGameModeForPlayer() == GameType.ADVENTURE && Math.abs(p.getBbWidth() - 0.9f) < 1e-4
                        && p.getAttributeValue(Attributes.OXYGEN_BONUS) == Breath.oxygenBonusFor(300),
                "relogin_reapplies", "mode " + p.gameMode.getGameModeForPlayer() + " width " + p.getBbWidth());
    }
}
