package com.capybarasurvival.debug;

import com.capybarasurvival.entity.Anaconda;
import com.capybarasurvival.entity.Caiman;
import com.capybarasurvival.entity.WildCapybara;
import com.capybarasurvival.player.CapybaraPlayer;
import com.capybarasurvival.player.Grab;
import com.capybarasurvival.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/** Selftest checks for Task 7: caiman and anaconda. Arenas 6–9 of the CatChecks row. */
final class WaterChecks {
    private WaterChecks() {}

    static void run(ServerLevel level, BlockPos sky) {
        List<Entity> cleanup = new ArrayList<>();
        for (int i = 6; i < 10; i++) {
            SelfTest.arena(level, CatChecks.arena(sky, i), 40, Blocks.GRASS_BLOCK.defaultBlockState());
            CatChecks.water(level, CatChecks.arena(sky, i).offset(10, 0, 10), 12, 12); // pool from 10..21
        }
        SelfTest.later(60, () -> {
            // Arena 6: a capybara in the water, 4 blocks from a caiman, gets bitten.
            BlockPos a = CatChecks.arena(sky, 6).above();
            Caiman caiman = SelfTest.spawn(level, ModEntities.CAIMAN.get(), a.offset(12, -1, 15), false);
            WildCapybara swimmer = SelfTest.spawn(level, ModEntities.WILD_CAPYBARA.get(), a.offset(16, -1, 15), true);
            cleanup.add(caiman);
            cleanup.add(swimmer);
            SelfTest.laterCheck(80, "caiman_strikes_in_water", () -> swimmer.getHealth() < swimmer.getMaxHealth() || !swimmer.isAlive(),
                    () -> "capybara health " + swimmer.getHealth() + " caiman target " + caiman.getTarget() + " dist " + caiman.distanceTo(swimmer));

            // Arena 7: a capybara grazing 6 blocks inland is out of a caiman's reach.
            BlockPos b = CatChecks.arena(sky, 7).above();
            Caiman lurker = SelfTest.spawn(level, ModEntities.CAIMAN.get(), b.offset(20, -1, 15), false);
            WildCapybara grazer = SelfTest.spawn(level, ModEntities.WILD_CAPYBARA.get(), b.offset(28, 0, 15), true);
            cleanup.add(lurker);
            cleanup.add(grazer);
            SelfTest.laterCheck(80, "caiman_ignores_far_inland", () -> lurker.getTarget() == null && grazer.getHealth() == grazer.getMaxHealth(),
                    () -> "caiman target " + lurker.getTarget() + " capybara health " + grazer.getHealth());

            // Arena 8: an anaconda strikes prey at the water's edge, 3 blocks out. (Fake players aren't in the level's
            // entity list, so no mob can target one: the hunt uses a wild capybara, and the grab is triggered directly.)
            BlockPos c = CatChecks.arena(sky, 8).above();
            WildCapybara bank = SelfTest.spawn(level, ModEntities.WILD_CAPYBARA.get(), c.offset(23, 0, 15), true);
            Anaconda snake = SelfTest.spawn(level, ModEntities.ANACONDA.get(), c.offset(20, -1, 15), false);
            cleanup.add(bank);
            cleanup.add(snake);
            SelfTest.laterCheck(80, "anaconda_strikes_at_bank", () -> bank.getHealth() < bank.getMaxHealth() || !bank.isAlive(),
                    () -> "capybara health " + bank.getHealth() + " anaconda target " + snake.getTarget() + " dist " + snake.distanceTo(bank)
                    + " canStrike " + Anaconda.canStrike(snake, bank) + " fromWater " + com.capybarasurvival.world.WaterProximity.blocksFromWater(level, bank.blockPosition(), 3)
                    + " snake " + snake.blockPosition().subtract(c).toShortString() + " inWater " + snake.isInWater() + " stunned " + snake.isStunned() + " holding " + snake.isHolding());
            ServerPlayer edge = SelfTest.fakePlayer(level, c.offset(22, 0, 25));
            CapybaraPlayer.apply(edge);
            Anaconda grabber = SelfTest.spawn(level, ModEntities.ANACONDA.get(), c.offset(20, -1, 25), true);
            cleanup.add(grabber);
            SelfTest.later(5, () -> {
                grabber.strike(edge);
                SelfTest.check(Grab.isGrabbed(edge), "anaconda_grabs_player", "not grabbed");
                SelfTest.check(edge.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0 && edge.getAttributeValue(Attributes.JUMP_STRENGTH) == 0,
                        "grab_holds_still", "speed " + edge.getAttributeValue(Attributes.MOVEMENT_SPEED) + " jump " + edge.getAttributeValue(Attributes.JUMP_STRENGTH));
                for (int i = 0; i < 7; i++) Grab.press(edge);
                SelfTest.check(Grab.isGrabbed(edge), "seven_presses_not_enough", "freed early");
                Grab.press(edge);
                SelfTest.check(!Grab.isGrabbed(edge) && grabber.isStunned() && edge.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0,
                        "break_free_releases", "grabbed " + Grab.isGrabbed(edge) + " stunned " + grabber.isStunned());
            });

            // Arena 9: when the anaconda dies mid-grab, the hold ends.
            BlockPos d = CatChecks.arena(sky, 9).above();
            ServerPlayer held = SelfTest.fakePlayer(level, d.offset(23, 0, 15));
            CapybaraPlayer.apply(held);
            Anaconda dying = SelfTest.spawn(level, ModEntities.ANACONDA.get(), d.offset(21, -1, 15), true);
            cleanup.add(dying);
            Grab.start(held, dying);
            SelfTest.check(Grab.isGrabbed(held), "grab_starts", "not grabbed");
            dying.discard();
            SelfTest.laterCheck(3, "grab_release_on_death", () -> !Grab.isGrabbed(held) && held.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0,
                    () -> "grabbed " + Grab.isGrabbed(held) + " speed " + held.getAttributeValue(Attributes.MOVEMENT_SPEED));

            SelfTest.later(120, () -> cleanup.forEach(Entity::discard));
        });
    }
}
