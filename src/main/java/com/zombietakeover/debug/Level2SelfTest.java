package com.zombietakeover.debug;

import com.mojang.logging.LogUtils;
import com.zombietakeover.Config;
import com.zombietakeover.city.Underground;
import com.zombietakeover.entity.Civilian;
import com.zombietakeover.entity.Guard;
import com.zombietakeover.entity.ZombieFollower;
import com.zombietakeover.match.Level2;
import com.zombietakeover.match.MatchManager;
import com.zombietakeover.match.MatchState;
import com.zombietakeover.match.Team;
import com.zombietakeover.registry.ModEntities;
import com.zombietakeover.registry.ModItems;
import com.zombietakeover.world.CityBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.slf4j.Logger;

/**
 * Level 2 end to end, in steps a few seconds apart (a server restart may sit between steps 3 and 4):
 * 1 start, 2 run Level 1's clock out, 3 check the change-over and set up hunger and the AI release,
 * 4 check those and wipe the zombies out, 5 check the humans won.
 */
final class Level2SelfTest {
    private static final Logger LOG = LogUtils.getLogger();
    private static int failures;

    private Level2SelfTest() {}

    private static void check(CommandSourceStack src, boolean ok, String name, String detail) {
        if (!ok) failures++;
        String line = (ok ? "SELFTEST PASS " : "SELFTEST FAIL ") + name + (ok ? "" : ": " + detail);
        LOG.info(line);
        if (src.getEntity() != null) src.sendSystemMessage(Component.literal(line));
    }

    static int run(CommandSourceStack src, int step) {
        failures = 0;
        ServerLevel level = src.getServer().overworld();
        MatchManager m = MatchManager.get(level);
        if (m == null) { check(src, false, "level2_city", "not a Zombie City world"); return 0; }
        switch (step) {
            case 1 -> { if (!m.state().started()) m.start(); }
            case 2 -> stepTwo(src, m);
            case 3 -> stepThree(src, level, m);
            case 4 -> stepFour(src, level, m);
            default -> check(src, m.state().level() == 2 && m.state().result() == MatchState.Result.HUMANS,
                    "level2_win_on_wipeout", "level " + m.state().level() + " result " + m.state().result());
        }
        LOG.info("SELFTEST_L2 STEP " + step + (failures == 0 ? " ok" : " failures=" + failures));
        return failures == 0 ? 1 : 0;
    }

    private static void stepTwo(CommandSourceStack src, MatchManager m) {
        m.recount();
        int humans = m.humans();
        m.forceTimeUpForTest();
        check(src, m.state().level() == 2 && !m.state().finished() && m.level2().changingOver(), "level2_started",
                "humans=" + humans + " level=" + m.state().level() + " result=" + m.state().result());
        check(src, m.turretCount() == 0, "turret_gone", m.turretCount() + " turrets left");
    }

    private static List<Mob> people(ServerLevel level) {
        List<Mob> out = new ArrayList<>();
        out.addAll(level.getEntities(ModEntities.CIVILIAN.get(), Mob::isAlive));
        out.addAll(level.getEntities(ModEntities.GUARD.get(), Mob::isAlive));
        return out;
    }

    private static boolean below(Mob mob) { return mob.getY() < CityBuilder.FLOOR_Y - 3; }

    private static void stepThree(CommandSourceStack src, ServerLevel level, MatchManager m) {
        Underground u = m.level2().underground();
        int wrong = 0, n = 0;
        String firstWrong = "";
        for (Map.Entry<Long, Underground.Cell> e : u.cells().entrySet()) {
            if ((n++ % 37) != 0) continue;
            BlockState st = level.getBlockState(BlockPos.of(e.getKey()));
            boolean ok = switch (e.getValue()) {
                case AIR -> st.isAir();
                case LADDER -> st.is(Blocks.LADDER);
                case WATER -> st.is(Blocks.WATER);
                case CHEST -> st.is(Blocks.CHEST);
                default -> !st.isAir();
            };
            if (!ok && wrong++ == 0) firstWrong = BlockPos.of(e.getKey()).toShortString() + " " + e.getValue() + " is " + st;
        }
        check(src, m.level2().built() && wrong == 0, "underground_built", "built=" + m.level2().built() + ", " + wrong + " sampled cells wrong, e.g. " + firstWrong);

        int cells = 0, filled = 0;
        for (int[] c : u.chests()) {
            if (!(level.getBlockEntity(new BlockPos(c[0], c[1], c[2])) instanceof ChestBlockEntity chest)) continue;
            if (!chest.isEmpty()) filled++;
            cells += chest.countItem(ModItems.ENERGY_CELL.get());
        }
        check(src, filled >= 5 && cells > 0, "warehouse_stocked", filled + " chests with items, " + cells + " energy cells");

        List<Mob> people = people(level);
        long under = people.stream().filter(Level2SelfTest::below).count();
        var lot = u.bunkerLot();
        long inBunker = people.stream().filter(p -> below(p) && lot.contains(p.getBlockX(), p.getBlockZ())).count();
        check(src, !people.isEmpty() && people.size() <= Config.LEVEL2_SURVIVORS.get() && under == people.size() && inBunker * 2 >= people.size(),
                "survivors_in_bunker", people.size() + " people, " + under + " underground, " + inBunker + " in the bunker");

        List<? extends ZombieFollower> zombies = level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive);
        check(src, !zombies.isEmpty() && zombies.size() <= Config.LEVEL2_ZOMBIES.get(), "zombies_capped", zombies.size() + " zombies");
        long hungry = zombies.stream().filter(Level2::hungry).count();
        check(src, hungry == zombies.size(), "zombies_hungry", hungry + " of " + zombies.size() + " have the Level 2 speed boost");

        // A human player climbs out of the hatch: the people in the bunker below come along.
        int[] hatch = u.exits().get(0);
        var leader = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.fromString("5e1f7e57-0000-4000-8000-0000000002a1"), "zt_l2_leader"));
        m.stats().join(leader.getUUID(), "zt_l2_leader");
        m.stats().setTeam(leader.getUUID(), Team.HUMAN);
        leader.moveTo(hatch[0] + 0.5, CityBuilder.FLOOR_Y, hatch[2] + 0.5, 0, 0);
        int moved = m.level2().bringFollowers(leader, new Random(1));
        long nearLeader = people(level).stream().filter(p -> !below(p) && p.distanceTo(leader) < 4).count();
        check(src, moved > 0 && nearLeader == moved, "followers_follow", moved + " moved, " + nearLeader + " now beside the leader on the surface");
        m.stats().setTeam(leader.getUUID(), Team.NONE);
        // Back down they go, so step 4 can watch the AI release bring them up armed.
        int[] spawn = u.bunkerSpawn();
        for (Mob p : people(level)) if (!below(p)) p.moveTo(spawn[0] + 0.5, spawn[1], spawn[2] + 0.5, 0, 0);

        var zp = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.fromString("5e1f7e57-0000-4000-8000-0000000002a2"), "zt_l2_zombie"));
        m.stats().join(zp.getUUID(), "zt_l2_zombie");
        m.stats().setTeam(zp.getUUID(), Team.ZOMBIE);
        zp.moveTo(0.5, CityBuilder.FLOOR_Y, 0.5, 0, 0);
        m.onPlayerDied(zp, level.damageSources().generic());
        m.onRespawn(zp);
        check(src, m.level2().isOut(zp.getUUID()) && zp.isSpectator(), "zombie_player_out", "out=" + m.level2().isOut(zp.getUUID()) + " spectator=" + zp.isSpectator());

        // Set up step 4: every zombie last ate 20 s ago, and Level 2 has run past the AI release.
        long now = level.getGameTime();
        for (ZombieFollower z : zombies) {
            z.setHealth(z.getMaxHealth());
            m.level2().feedAt(z, now - 400);
        }
        m.setLevel2ElapsedForTest(Level2.AI_RELEASE_TICKS + 20);
    }

    private static void stepFour(CommandSourceStack src, ServerLevel level, MatchManager m) {
        check(src, m.state().level() == 2 && m.level2().built() && m.level2().isOut(java.util.UUID.fromString("5e1f7e57-0000-4000-8000-0000000002a2")),
                "level2_persists", "level=" + m.state().level() + " built=" + m.level2().built() + " out=" + m.level2().out().size());
        List<? extends ZombieFollower> zombies = level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive);
        long pangs = zombies.stream().filter(z -> z.getHealth() < z.getMaxHealth()).count();
        check(src, !zombies.isEmpty() && pangs * 2 >= zombies.size(), "zombies_starve", pangs + " of " + zombies.size() + " zombies lost health to hunger");

        List<Mob> people = people(level);
        long under = people.stream().filter(Level2SelfTest::below).count();
        long armed = people.stream().filter(Level2::armedFromWarehouse).count();
        long civArmed = people.stream().filter(p -> p instanceof Civilian c && Level2.armedFromWarehouse(c) && c.armed()).count();
        check(src, !people.isEmpty() && under == 0 && armed > 0 && civArmed + people.stream().filter(p -> p instanceof Guard).count() > 0,
                "survivors_released", people.size() + " people, " + under + " still underground, " + armed + " armed from the warehouse");

        for (ZombieFollower z : zombies) z.discard();
    }
}
