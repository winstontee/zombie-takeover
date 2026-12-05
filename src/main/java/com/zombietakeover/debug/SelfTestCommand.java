package com.zombietakeover.debug;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.logging.LogUtils;
import com.zombietakeover.Config;
import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.city.Lot;
import com.zombietakeover.city.LotType;
import com.zombietakeover.entity.Civilian;
import com.zombietakeover.entity.Guard;
import com.zombietakeover.entity.ZombieFollower;
import com.zombietakeover.match.MatchManager;
import com.zombietakeover.registry.ModBlocks;
import com.zombietakeover.registry.ModEntities;
import com.zombietakeover.world.CityBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;

import java.util.List;
import java.util.UUID;

/**
 * Operator-only checks used by tools/smoke_test.sh against a live dedicated server:
 * {@code /zombietakeover selftest}, {@code ... selftest_ai} (after ~15 s) and {@code ... status}.
 */
@EventBusSubscriber(modid = ZombieTakeover.MODID)
public final class SelfTestCommand {
    private static final Logger LOG = LogUtils.getLogger();
    private static UUID arenaGuard, arenaTarget, arenaVictim, arenaBiter;

    private SelfTestCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("zombietakeover").requires(s -> s.hasPermission(2))
                .then(Commands.literal("selftest").executes(c -> selftest(c.getSource())))
                .then(Commands.literal("selftest_ai").executes(c -> selftestAi(c.getSource())))
                .then(Commands.literal("status").executes(c -> status(c.getSource())))
                .then(Commands.literal("start").executes(c -> start(c.getSource()))));
    }

    private static int failures;

    private static void check(CommandSourceStack src, boolean ok, String name, String detail) {
        String line = (ok ? "SELFTEST PASS " : "SELFTEST FAIL ") + name + (ok ? "" : ": " + detail);
        if (!ok) failures++;
        LOG.info(line);
        if (src.getEntity() != null) src.sendSystemMessage(Component.literal(line));
    }

    private static int start(CommandSourceStack src) {
        MatchManager m = MatchManager.get(src.getLevel());
        if (m == null) { src.sendFailure(Component.literal("Not a Zombie City world")); return 0; }
        if (!m.state().started()) m.start();
        return 1;
    }

    private static int status(CommandSourceStack src) {
        MatchManager m = MatchManager.get(src.getLevel());
        if (m == null) {
            LOG.info("STATUS city=false");
            return 0;
        }
        m.recount();
        String line = "STATUS city=true started=" + m.state().started() + " populated=" + m.populated()
                + " zombies=" + m.zombies() + " humans=" + m.humans() + " ticksLeft=" + m.state().ticksLeft()
                + " depotsLeft=" + m.state().sitesLeft(LotType.DEPOT) + " result=" + m.state().result();
        LOG.info(line);
        if (src.getEntity() != null) src.sendSystemMessage(Component.literal(line));
        return 1;
    }

    private static int selftest(CommandSourceStack src) {
        failures = 0;
        ServerLevel level = src.getServer().overworld();
        MatchManager m = MatchManager.get(level);
        check(src, m != null, "city_world_detected", "MatchManager.get returned null");
        if (m == null) return 0;

        if (!m.state().started()) {
            // Freshly loaded chunks expose their mobs a few ticks later: start now, test on the next call.
            m.start();
            LOG.info("SELFTEST STARTED - run again in a few seconds");
            return 1;
        }
        m.recount();
        int expectedHumans = Config.STARTING_CIVILIANS.get() + Config.STARTING_GUARDS.get();
        check(src, m.state().started() && m.populated(), "match_started", "started=" + m.state().started());
        // Roaming zombies start hunting at once, so people they already infected still count as spawned.
        int spawnedHumans = m.humans() + m.stats().infections();
        check(src, spawnedHumans == expectedHumans, "population_spawned",
                "humans=" + m.humans() + " infected=" + m.stats().infections() + " expected " + expectedHumans);

        // Crates exist where the layout says, in every market and depot.
        int missing = 0, total = 0;
        for (Lot lot : m.layout().lots()) {
            for (int[] c : m.layout().crates(lot)) {
                total++;
                var expected = lot.type() == LotType.DEPOT ? ModBlocks.AMMO_CRATE.get() : ModBlocks.FOOD_CRATE.get();
                if (!level.getBlockState(new BlockPos(c[0], CityBuilder.FLOOR_Y, c[1])).is(expected)) missing++;
            }
        }
        check(src, total > 0 && missing == 0, "crates_generated", missing + " of " + total + " crates missing");
        int chests = 0, filled = 0;
        for (Lot lot : m.layout().lots()) {
            BlockPos cp = MatchManager.chestPos(lot);
            if (cp == null) continue;
            chests++;
            if (level.getBlockEntity(cp) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest && chest.getLootTable() != null) filled++;
        }
        check(src, chests > 0 && filled == chests, "loot_chests_placed", filled + " of " + chests + " chests have loot");
        // Roll one house chest and one tower chest for real: a missing or broken loot table would leave them empty.
        for (LotType kind : new LotType[]{LotType.HOUSE, LotType.GUARD_POST}) {
            Lot lot = m.layout().lots().stream().filter(l -> l.type() == kind && MatchManager.chestPos(l) != null).findFirst().orElse(null);
            boolean hasItems = false;
            if (lot != null && level.getBlockEntity(MatchManager.chestPos(lot)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
                chest.unpackLootTable(null);
                hasItems = !chest.isEmpty();
            }
            check(src, hasItems, "loot_rolls_" + kind.name().toLowerCase(), "chest in lot " + (lot == null ? "none" : lot.index()) + " rolled empty");
        }
        // Guards may already have shot some starting zombies, and zombies may already have infected people.
        int roamers = m.followerCount();
        int spawned = roamers + m.stats().zombiesDestroyed() - m.stats().infections();
        check(src, roamers > 0 && spawned >= Config.STARTING_ZOMBIES.get(), "starting_zombies_roam",
                "alive=" + roamers + " destroyed=" + m.stats().zombiesDestroyed() + " infected=" + m.stats().infections());
        int[] gate = m.layout().gates().get(0);
        check(src, level.getBlockState(new BlockPos(gate[0], CityBuilder.FLOOR_Y, gate[1])).is(net.minecraft.world.level.block.Blocks.IRON_BARS),
                "gates_closed", "no bars in the north gate");

        // Infection: a person killed by a zombie rises; a person killed otherwise stays dead.
        List<? extends Civilian> civs = level.getEntities(ModEntities.CIVILIAN.get(), Mob::isAlive);
        int followersBefore = m.followerCount();
        Civilian a = civs.get(0), b = civs.get(1);
        ZombieFollower biter = ZombieFollower.rise(level, a);
        a.hurt(level.damageSources().mobAttack(biter), 1000f);
        check(src, m.followerCount() == followersBefore + 2, "zombie_kill_infects",
                "followers " + followersBefore + " -> " + m.followerCount() + " (expected +2: biter and risen)");
        int f2 = m.followerCount();
        b.hurt(level.damageSources().generic(), 1000f);
        check(src, m.followerCount() == f2, "other_death_does_not_infect", "followers " + f2 + " -> " + m.followerCount());
        // Leave the zombies alone: wiping them all out would (correctly) hand the humans the win.

        // Supply depot falls when every crate is gone, and guards' ammo drops.
        Lot depot = m.layout().lots().stream().filter(l -> l.type() == LotType.DEPOT).findFirst().orElseThrow();
        int depotsBefore = m.state().sitesLeft(LotType.DEPOT);
        for (int[] c : m.layout().crates(depot)) m.onCrateBroken(new BlockPos(c[0], CityBuilder.FLOOR_Y, c[1]));
        check(src, m.state().sitesLeft(LotType.DEPOT) == depotsBefore - 1, "depot_falls",
                "depots " + depotsBefore + " -> " + m.state().sitesLeft(LotType.DEPOT));
        double expectedAmmo = (double) (depotsBefore - 1) / m.state().sitesTotal(LotType.DEPOT);
        check(src, Math.abs(m.state().ammoFraction() - expectedAmmo) < 1e-9, "ammo_fraction_drops", "ammo=" + m.state().ammoFraction());

        // A reinforcement wave arrives while markets stand.
        m.recount();
        int before = m.humans();
        m.spawnWave();
        m.recount();
        check(src, m.humans() == before + Config.WAVE_SIZE.get(), "wave_arrives", "humans " + before + " -> " + m.humans());

        // AI arenas on an empty plaza lot; judged by selftest_ai after the server has ticked a while.
        Lot plaza = m.layout().lots().stream().filter(l -> l.type() == LotType.PLAZA).findFirst().orElseThrow();
        int y = CityBuilder.FLOOR_Y;
        Guard g = ModEntities.GUARD.get().create(level);
        g.moveTo(plaza.minX() + 2.5, y, plaza.minZ() + 2.5, 0, 0);
        level.addFreshEntity(g);
        ZombieFollower target = ModEntities.ZOMBIE_FOLLOWER.get().create(level);
        target.moveTo(plaza.minX() + 2.5, y, plaza.minZ() + 12.5, 0, 0);
        target.setNoAi(true); // a sitting duck: zombies now hunt, and this one would charge the guard instead
        level.addFreshEntity(target);
        Civilian victim = ModEntities.CIVILIAN.get().create(level);
        victim.moveTo(plaza.maxX() - 2.5, y, plaza.maxZ() - 2.5, 0, 0);
        level.addFreshEntity(victim);
        ZombieFollower bite = ModEntities.ZOMBIE_FOLLOWER.get().create(level);
        bite.moveTo(plaza.maxX() - 4.5, y, plaza.maxZ() - 2.5, 0, 0);
        level.addFreshEntity(bite);
        arenaGuard = g.getUUID();
        arenaTarget = target.getUUID();
        arenaVictim = victim.getUUID();
        arenaBiter = bite.getUUID();

        LOG.info(failures == 0 ? "SELFTEST DONE ok" : "SELFTEST DONE failures=" + failures);
        return failures == 0 ? 1 : 0;
    }

    private static int selftestAi(CommandSourceStack src) {
        ServerLevel level = src.getServer().overworld();
        var target = level.getEntity(arenaTarget);
        var victim = level.getEntity(arenaVictim);
        boolean targetHurt = target == null || !target.isAlive()
                || ((ZombieFollower) target).getHealth() < ((ZombieFollower) target).getMaxHealth();
        check(src, arenaGuard != null && targetHurt, "guard_shoots_zombies", "zombie near guard untouched");
        boolean victimGone = victim == null || !victim.isAlive();
        check(src, arenaBiter != null && victimGone, "zombie_hunts_people", "civilian next to zombie still alive");
        LOG.info("SELFTEST_AI DONE");
        return 1;
    }
}
