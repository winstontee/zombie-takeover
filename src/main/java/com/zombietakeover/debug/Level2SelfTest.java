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
            case 1 -> {
                if (!m.state().started()) m.start();
                gunTest(src, level, m);
            }
            case 2 -> stepTwo(src, m);
            case 3 -> stepThree(src, level, m);
            case 4 -> stepFour(src, level, m);
            case 6 -> {
                if (!m.state().started()) m.start();
                check(src, m.state().started(), "match_started", "not started");
            }
            case 7 -> humansWinStart(src, level, m);
            case 8 -> humansWinChangeover(src, level, m);
            case 10 -> newMatchReset(src, level, m);
            case 11 -> check(src, m.state().started() && m.populated() && !people(level).isEmpty()
                            && !level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive).isEmpty(),
                    "new_match_repopulated", "started=" + m.state().started() + " populated=" + m.populated() + " people=" + people(level).size());
            case 9 -> check(src, m.state().level() == 2 && m.state().result() == MatchState.Result.HUMANS,
                    "level2_timeout_goes_to_level1_winner", "level " + m.state().level() + " result " + m.state().result());
            default -> check(src, m.state().level() == 2 && m.state().result() == MatchState.Result.HUMANS,
                    "level2_win_on_wipeout", "level " + m.state().level() + " result " + m.state().result());
        }
        LOG.info("SELFTEST_L2 STEP " + step + (failures == 0 ? " ok" : " failures=" + failures));
        return failures == 0 ? 1 : 0;
    }

    /** The four Level 2 guns on a sky platform, fired by a fake human player. */
    private static void gunTest(CommandSourceStack src, ServerLevel level, MatchManager m) {
        int py = CityBuilder.FLOOR_Y + 60, x0 = -100, z0 = -100;
        for (int x = x0 - 1; x <= x0 + 20; x++)
            for (int z = z0 - 1; z <= z0 + 12; z++) level.setBlock(new BlockPos(x, py - 1, z), Blocks.GLASS.defaultBlockState(), 2);
        var fake = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.fromString("5e1f7e57-0000-4000-8000-0000000002a3"), "zt_l2_gunner"));
        m.stats().join(fake.getUUID(), "zt_l2_gunner");
        m.stats().setTeam(fake.getUUID(), Team.HUMAN);
        var cell = ModItems.ENERGY_CELL.get();
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        StringBuilder why = new StringBuilder();
        boolean ok = true;

        // Minigun: nothing during the 20-tick spin-up, then 5 shots by tick 29 for 2 cells.
        fake.getInventory().clearContent();
        fake.moveTo(x0 + 0.5, py, z0 + 1.5, -90f, 0f);
        ZombieFollower a = still(level, x0 + 8.5, py, z0 + 1.5);
        fake.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, a.getBoundingBox().getCenter());
        var minigun = new net.minecraft.world.item.ItemStack(ModItems.MINIGUN.get());
        fake.setItemInHand(hand, minigun);
        fake.getInventory().add(new net.minecraft.world.item.ItemStack(cell, 10));
        GunDrive.begin(fake);
        GunDrive.hold(fake, 20);
        boolean quietSpinUp = a.getHealth() == a.getMaxHealth();
        GunDrive.hold(fake, 10);
        GunDrive.release(fake);
        int used = 100 - GunDrive.mag(fake);
        if (!(quietSpinUp && a.getMaxHealth() - a.getHealth() >= 12 && used == 5)) { ok = false; why.append(" minigun spinUpQuiet=" + quietSpinUp + " zombie=" + a.getHealth() + " shots=" + used); }
        a.discard();

        // Auto shotgun: held 13 ticks = blasts at 0, 6 and 12, a cell each.
        fake.getInventory().clearContent();
        ZombieFollower b = still(level, x0 + 6.5, py, z0 + 1.5);
        var auto = new net.minecraft.world.item.ItemStack(ModItems.AUTO_SHOTGUN.get());
        fake.setItemInHand(hand, auto);
        fake.getInventory().add(new net.minecraft.world.item.ItemStack(cell, 10));
        fake.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, b.getBoundingBox().getCenter());
        GunDrive.begin(fake);
        GunDrive.hold(fake, 13);
        GunDrive.release(fake);
        used = 12 - GunDrive.mag(fake);
        if (!(b.isDeadOrDying() || b.getHealth() < b.getMaxHealth()) || used != 3) { ok = false; why.append(" autoShotgun zombie=" + b.getHealth() + " shots=" + used); }
        b.discard();

        // Tesla: three zombies 4 apart in a row all get zapped, for 2 cells.
        fake.getInventory().clearContent();
        ZombieFollower[] row = {still(level, x0 + 6.5, py, z0 + 5.5), still(level, x0 + 10.5, py, z0 + 5.5), still(level, x0 + 14.5, py, z0 + 5.5)};
        fake.moveTo(x0 + 0.5, py, z0 + 5.5, -90f, 0f);
        fake.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, row[0].getBoundingBox().getCenter());
        var tesla = new net.minecraft.world.item.ItemStack(ModItems.TESLA_GUN.get());
        fake.setItemInHand(hand, tesla);
        fake.getInventory().add(new net.minecraft.world.item.ItemStack(cell, 10));
        GunDrive.begin(fake);
        GunDrive.click(fake);
        used = 5 - GunDrive.mag(fake);
        int zapped = 0;
        for (ZombieFollower z : row) if (z.getHealth() < z.getMaxHealth()) zapped++;
        if (zapped != 3 || used != 1) { ok = false; why.append(" tesla zapped=" + zapped + " shots=" + used); }
        for (ZombieFollower z : row) z.discard();

        // Rocket: 3 cells to fire; the blast hurts the zombie, not the person beside it, and breaks no blocks.
        fake.getInventory().clearContent();
        var launcher = new net.minecraft.world.item.ItemStack(ModItems.ROCKET_LAUNCHER.get());
        fake.setItemInHand(hand, launcher);
        fake.getInventory().add(new net.minecraft.world.item.ItemStack(cell, 10));
        fake.moveTo(x0 + 0.5, py, z0 + 9.5, -90f, 0f);
        GunDrive.begin(fake);
        GunDrive.click(fake);
        used = 1 - GunDrive.mag(fake);
        level.getEntities(com.zombietakeover.registry.ModEntities.ROCKET.get(), e -> true).forEach(net.minecraft.world.entity.Entity::discard);
        ZombieFollower c = still(level, x0 + 10.5, py, z0 + 9.5);
        Civilian bystander = ModEntities.CIVILIAN.get().create(level);
        bystander.moveTo(x0 + 12.5, py, z0 + 9.5, 0, 0);
        bystander.setNoAi(true);
        level.addFreshEntity(bystander);
        var at = new net.minecraft.world.phys.Vec3(x0 + 11.5, py, z0 + 9.5);
        com.zombietakeover.entity.Rocket.explode(level, null, fake, at);
        boolean glassIntact = level.getBlockState(new BlockPos(x0 + 11, py - 1, z0 + 9)).is(Blocks.GLASS);
        if (used != 1 || c.getHealth() >= c.getMaxHealth() || bystander.getHealth() < bystander.getMaxHealth() || !glassIntact) {
            ok = false;
            why.append(" rocket shots=" + used + " zombie=" + c.getHealth() + " person=" + bystander.getHealth() + " glass=" + glassIntact);
        }
        c.discard();
        bystander.discard();
        fake.getInventory().clearContent();
        m.stats().setTeam(fake.getUUID(), Team.NONE);
        check(src, ok, "new_level2_guns_hit", why.toString().trim());
    }

    private static ZombieFollower still(ServerLevel level, double x, double y, double z) {
        ZombieFollower zf = ModEntities.ZOMBIE_FOLLOWER.get().create(level);
        zf.moveTo(x, y, z, 0, 0);
        zf.setNoAi(true);
        level.addFreshEntity(zf);
        return zf;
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

        var sync = m.payload(net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level));
        int[] w = u.warehouseCentre();
        check(src, sync.goalKind() == com.zombietakeover.match.Level2Guide.WAREHOUSE && sync.goalX() == w[0] && sync.goalZ() == w[2],
                "warehouse_on_hud", "HUD gets kind " + sync.goalKind() + " at " + sync.goalX() + "," + sync.goalZ() + ", warehouse at " + w[0] + "," + w[2]);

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

        // Crates don't matter in Level 2: a wrecker standing by one hunts instead of smashing it.
        ZombieFollower wrecker = zombies.stream().filter(ZombieFollower::isWrecker).findFirst().orElse(null);
        com.zombietakeover.city.Lot market = m.layout().lots().stream().filter(l -> l.type() == com.zombietakeover.city.LotType.MARKET).findFirst().orElseThrow();
        int[] crate = m.layout().crates(market).get(0);
        boolean smashes = false;
        boolean crateThere = level.getBlockState(new BlockPos(crate[0], CityBuilder.FLOOR_Y, crate[1])).getBlock() instanceof com.zombietakeover.block.SupplyCrateBlock;
        if (wrecker != null) {
            BlockPos keep = wrecker.blockPosition();
            wrecker.moveTo(crate[0] + 1.5, CityBuilder.FLOOR_Y, crate[1] + 0.5, 0, 0);
            var goal = new com.zombietakeover.entity.ai.SmashCrateGoal(wrecker);
            for (int i = 0; i < 100 && !smashes; i++) smashes = goal.canUse();
            wrecker.moveTo(keep.getX() + 0.5, keep.getY(), keep.getZ() + 0.5, 0, 0);
        }
        check(src, wrecker != null && crateThere && !smashes, "no_crate_smashing_in_level2",
                "wrecker=" + (wrecker != null) + " crate there=" + crateThere + " would smash=" + smashes);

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

        // The last 15 frenzy: faster, and hunting the nearest human on the streets.
        for (int i = 10; i < zombies.size(); i++) zombies.get(i).discard();
        m.recount();
        m.frenzyForTest();
        List<? extends ZombieFollower> last = level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive);
        long fast = last.stream().filter(z -> z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)
                .getModifier(com.zombietakeover.match.MatchManager.FRENZY_SPEED_ID) != null).count();
        long hunting = last.stream().filter(z -> z.getTarget() != null && com.zombietakeover.entity.Sides.isHuman(z.getTarget())).count();
        check(src, !last.isEmpty() && fast == last.size() && hunting == last.size(), "frenzy_hunts",
                m.zombies() + " zombies left: " + fast + " frenzied, " + hunting + " hunting a human");

        for (ZombieFollower z : level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive)) z.discard();
    }

    /** After a game over: a new match in the same world clears the game but keeps what players built. */
    private static void newMatchReset(CommandSourceStack src, ServerLevel level, MatchManager m) {
        int[] road = m.layout().spawnSpots().get(0);
        BlockPos gold = new BlockPos(road[0], CityBuilder.FLOOR_Y, road[1]);
        level.setBlock(gold, Blocks.GOLD_BLOCK.defaultBlockState(), 3);
        com.zombietakeover.city.Lot market = m.layout().lots().stream().filter(l -> l.type() == com.zombietakeover.city.LotType.MARKET).findFirst().orElseThrow();
        int[] c = m.layout().crates(market).get(0);
        BlockPos crate = new BlockPos(c[0], CityBuilder.FLOOR_Y, c[1]);
        level.setBlock(crate, Blocks.AIR.defaultBlockState(), 3);
        BlockPos chest = m.containers().get(0);
        if (level.getBlockEntity(chest) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity box) {
            box.unpackLootTable(null);
            box.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT, 7));
        }

        m.resetForNewMatch();

        int mobs = level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive).size() + people(level).size()
                + level.getEntities(ModEntities.ANTIDOTE_TURRET.get(), Mob::isAlive).size();
        check(src, mobs == 0, "new_match_clears_mobs", mobs + " mobs left");
        boolean frozen = src.getServer().tickRateManager().isFrozen();
        check(src, !m.state().started() && !m.state().finished() && m.state().level() == 1 && !frozen && !m.populated(), "new_match_resets_state",
                "started=" + m.state().started() + " finished=" + m.state().finished() + " level=" + m.state().level() + " frozen=" + frozen);
        boolean crateBack = level.getBlockState(crate).getBlock() instanceof com.zombietakeover.block.SupplyCrateBlock;
        check(src, crateBack && level.getBlockState(gold).is(Blocks.GOLD_BLOCK), "new_match_keeps_builds",
                "crate back=" + crateBack + " gold block=" + level.getBlockState(gold));
        boolean chestEmpty = level.getBlockEntity(chest) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity box2 && box2.isEmpty();
        check(src, chestEmpty, "new_match_empties_chests", "chest at " + chest.toShortString() + " still holds " + (level.getBlockEntity(chest) instanceof net.minecraft.world.Container ct ? ct.getItem(0) : "no container"));
        int wrong = 0, sampled = 0;
        String firstWrong = "";
        for (Long key : m.level2().underground().cells().keySet()) {
            if ((sampled++ % 37) != 0) continue;
            BlockPos pos = BlockPos.of(key);
            BlockState want = m.originalBlock(pos);
            if (level.getBlockState(pos) != want && wrong++ == 0) firstWrong = pos.toShortString() + " is " + level.getBlockState(pos) + ", want " + want;
        }
        check(src, sampled > 0 && wrong == 0, "new_match_fills_underground", wrong + " sampled cells not restored, e.g. " + firstWrong);
    }

    private static final java.util.UUID SWITCHER = java.util.UUID.fromString("5e1f7e57-0000-4000-8000-0000000002a4");
    private static final java.util.UUID PICKER = java.util.UUID.fromString("5e1f7e57-0000-4000-8000-0000000002a5");
    private static final java.util.UUID IDLE = java.util.UUID.fromString("5e1f7e57-0000-4000-8000-0000000002a6");

    /** A fresh match the humans win: Level 2 still starts, and players come back as zombies. */
    private static void humansWinStart(CommandSourceStack src, ServerLevel level, MatchManager m) {
        // Nearly every zombie is gone, so Level 2 has to bring in newcomers.
        List<? extends ZombieFollower> zs = level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive);
        for (int i = 3; i < zs.size(); i++) zs.get(i).discard();
        m.forceTimeUpForTest(MatchState.Result.HUMANS);
        check(src, m.state().level() == 2 && !m.state().finished() && m.state().level2PlayerTeam() == Team.ZOMBIE,
                "level2_after_human_win", "level=" + m.state().level() + " result=" + m.state().result() + " players come back as " + m.state().level2PlayerTeam());

        // Everyone picks a side for Level 2: a pick holds (even for Level 1's winning side), no pick means the comeback.
        var picker = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(PICKER, "zt_l2_picker"));
        var idle = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(IDLE, "zt_l2_idle"));
        m.stats().join(PICKER, "zt_l2_picker");
        m.stats().setTeam(PICKER, Team.HUMAN);
        m.stats().join(IDLE, "zt_l2_idle");
        m.stats().setTeam(IDLE, Team.HUMAN);
        m.chooseTeam(picker, Team.HUMAN);
        check(src, m.level2().acceptingPicks() && m.level2().startingSide(picker) == Team.HUMAN && m.level2().startingSide(idle) == Team.ZOMBIE
                        && m.level2().shieldsPlayers(),
                "level2_pick_honoured", "open=" + m.level2().acceptingPicks() + " picker starts as " + m.level2().startingSide(picker)
                        + ", no pick starts as " + m.level2().startingSide(idle) + ", players shielded=" + m.level2().shieldsPlayers());

        var p = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(SWITCHER, "zt_l2_switcher"));
        m.stats().join(SWITCHER, "zt_l2_switcher");
        m.stats().setTeam(SWITCHER, Team.HUMAN);
        p.getInventory().add(new net.minecraft.world.item.ItemStack(ModItems.RIFLE.get()));
        m.level2().switchSides(p, Team.ZOMBIE);
        check(src, m.stats().team(SWITCHER) == Team.ZOMBIE && p.getInventory().isEmpty() && p.getMaxHealth() > 20,
                "winner_comes_back_as_zombie", "team=" + m.stats().team(SWITCHER) + " empty=" + p.getInventory().isEmpty() + " maxHealth=" + p.getMaxHealth());
    }

    /** After the change-over: both sides topped up, and running out of time hands the game to Level 1's winners. */
    private static void humansWinChangeover(CommandSourceStack src, ServerLevel level, MatchManager m) {
        check(src, !m.level2().acceptingPicks() && !m.level2().shieldsPlayers(), "level2_picks_closed",
                "open=" + m.level2().acceptingPicks() + " shielded=" + m.level2().shieldsPlayers());
        int zombies = level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive).size();
        check(src, !m.level2().changingOver() && zombies >= Config.LEVEL2_ZOMBIES.get(), "zombies_topped_up",
                zombies + " zombies, changingOver=" + m.level2().changingOver());
        List<Mob> people = people(level);
        long under = people.stream().filter(Level2SelfTest::below).count();
        check(src, people.size() == Config.LEVEL2_SURVIVORS.get() && under == people.size(), "survivors_in_bunker_after_human_win",
                people.size() + " people, " + under + " underground");
        // A zombie on the street is pointed at the nearest survivor (in the bunker) and the nearest way down.
        var p = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(SWITCHER, "zt_l2_switcher"));
        p.moveTo(0.5, CityBuilder.FLOOR_Y, 0.5, 0, 0);
        var sync = m.payload(p);
        Mob nearest = people.stream().min(java.util.Comparator.comparingDouble(q -> Math.hypot(q.getX() - 0.5, q.getZ() - 0.5))).orElse(null);
        check(src, nearest != null && sync.goalKind() == com.zombietakeover.match.Level2Guide.SURVIVOR
                        && sync.goalX() == (int) Math.floor(nearest.getX()) && sync.goalZ() == (int) Math.floor(nearest.getZ()) && sync.goalUnder() && sync.wayDown(),
                "zombie_pointed_at_survivor", "kind " + sync.goalKind() + " at " + sync.goalX() + "," + sync.goalZ() + " under=" + sync.goalUnder() + " wayDown=" + sync.wayDown()
                        + ", nearest person at " + (nearest == null ? "none" : nearest.blockPosition().toShortString()));
        // The zombie player who dies while the zombies make the comeback is not out.
        m.onPlayerDied(p, level.damageSources().generic());
        check(src, !m.level2().isOut(SWITCHER) && !m.state().finished(), "attacking_zombie_not_out",
                "out=" + m.level2().isOut(SWITCHER) + " result=" + m.state().result());
        m.stats().setTeam(SWITCHER, Team.NONE);
        m.setLevel2ElapsedForTest(m.state().totalTicks());
    }
}
