package com.zombietakeover.debug;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.logging.LogUtils;
import com.zombietakeover.Config;
import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.city.Lot;
import com.zombietakeover.city.LotType;
import com.zombietakeover.entity.Civilian;
import com.zombietakeover.entity.FeralCat;
import com.zombietakeover.entity.ThrownPineapple;
import com.zombietakeover.entity.Guard;
import com.zombietakeover.entity.ZombieFollower;
import com.zombietakeover.match.Furnisher;
import com.zombietakeover.match.MatchManager;
import com.zombietakeover.city.HousePlan;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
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
    private static UUID arenaGuard, arenaTarget, arenaVictim, arenaBiter, arenaCatTarget, arenaFightTarget;
    private static BlockPos armingChest;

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

    /** Adds a mob that stands still, for deterministic checks. */
    private static <T extends Mob> T spawnStill(ServerLevel level, T mob, double x, double y, double z) {
        mob.moveTo(x, y, z, 0, 0);
        mob.setNoAi(true);
        level.addFreshEntity(mob);
        return mob;
    }

    /** Can a mob standing at lot cell {@code from} plan a complete path to lot cell {@code to}? */
    private static boolean reachable(Civilian walker, Lot l, int[] from, int[] to, StringBuilder why) {
        BlockPos f = Furnisher.at(l, from);
        walker.moveTo(f.getX() + 0.5, f.getY(), f.getZ() + 0.5, 0, 0);
        var path = walker.getNavigation().createPath(Furnisher.at(l, to), 0);
        if (path != null && path.canReach()) return true;
        why.append(" lot").append(l.index()).append(" ").append(java.util.Arrays.toString(from)).append("->").append(java.util.Arrays.toString(to))
                .append(path == null ? "=null" : "=ends@" + path.getEndNode().asBlockPos().subtract(Furnisher.at(l, new int[]{0, 0, 0})).toShortString());
        return false;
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
        // v0.3 houses: furniture, stairs, chests, residents.
        List<BlockPos> containers = Furnisher.chestPositions(m.layout());
        // Civilians start opening chests (which rolls and clears the loot table) as soon as the match begins,
        // so check the containers exist here; the loot_rolls_* checks below prove each table yields items.
        int unfilled = 0;
        for (BlockPos cp : containers) {
            if (!(level.getBlockEntity(cp) instanceof RandomizableContainerBlockEntity r) || (r.getLootTable() == null && r.isEmpty())) unfilled++;
        }
        check(src, containers.size() >= 75, "chest_count", containers.size() + " lootable containers");
        check(src, unfilled == 0, "loot_chests_placed", unfilled + " of " + containers.size() + " containers missing or empty with no loot table");
        List<Lot> houses = m.layout().lots().stream().filter(l -> l.type() == LotType.HOUSE).toList();
        long noChest = houses.stream().filter(l -> !level.getBlockState(Furnisher.at(l, HousePlan.chestSpots(l).get(0))).is(Blocks.CHEST)).count();
        check(src, noChest == 0, "every_house_has_chest", noChest + " houses without a kitchen chest");
        List<Lot> twoStorey = houses.stream().filter(HousePlan::twoStorey).toList();
        long noStairs = twoStorey.stream().filter(l -> !level.getBlockState(Furnisher.at(l, HousePlan.stairSteps(l).get(0))).is(Blocks.OAK_STAIRS)).count();
        check(src, !twoStorey.isEmpty() && noStairs == 0, "stairs_built", noStairs + " of " + twoStorey.size() + " two-storey houses lack stairs");
        int residents = m.residentsAtStart();
        check(src, residents >= Math.round(Config.STARTING_CIVILIANS.get() * 0.6) - 1, "civilians_indoors",
                residents + " of " + Config.STARTING_CIVILIANS.get() + " started indoors");
        int unreachable = 0, tried = 0;
        StringBuilder why = new StringBuilder();
        Civilian walker = ModEntities.CIVILIAN.get().create(level);
        walker.setOnGround(true); // ground navigation won't plan for a mob that isn't standing anywhere
        // Upstairs trips are routed via the foot of the stairs (see LootChestGoal), so test both legs.
        for (Lot l : twoStorey.subList(0, Math.min(5, twoStorey.size()))) {
            for (int[] c : HousePlan.chestSpots(l)) {
                int[] from = c[1] == 0 ? new int[]{9, 0, 1} : HousePlan.stairFoot();
                tried++;
                if (!reachable(walker, l, from, new int[]{c[0] + 1, c[1], c[2]}, why)) unreachable++;
            }
            tried++;
            if (!reachable(walker, l, new int[]{9, 0, 1}, HousePlan.stairFoot(), why)) unreachable++;
        }
        check(src, tried > 0 && unreachable == 0, "chests_reachable", unreachable + " of " + tried + " chests unreachable from the door:" + why);
        List<int[]> spots = m.layout().spawnSpots();
        long offRoad = spots.stream().filter(sp -> !level.getBlockState(new BlockPos(sp[0], CityBuilder.FLOOR_Y - 1, sp[1])).is(Blocks.GRAY_CONCRETE)).count();
        check(src, spots.size() > 50 && offRoad == 0, "spawn_spots_ok", spots.size() + " spots, " + offRoad + " not on road concrete");
        // Roll real loot from each table: a missing or broken table would leave the container empty.
        Lot firstTwo = twoStorey.isEmpty() ? houses.get(0) : twoStorey.get(0);
        Lot post = m.layout().lots().stream().filter(l -> l.type() == LotType.GUARD_POST).findFirst().orElseThrow();
        Lot market = m.layout().lots().stream().filter(l -> l.type() == LotType.MARKET).findFirst().orElseThrow();
        BlockPos[] rolls = {Furnisher.at(firstTwo, HousePlan.chestSpots(firstTwo).get(0)), Furnisher.at(firstTwo, HousePlan.chestSpots(firstTwo).get(1)),
                Furnisher.towerChest(post), Furnisher.marketChest(market)};
        String[] names = {"kitchen", "bedroom", "guard_post", "market"};
        for (int i = 0; i < rolls.length; i++) {
            boolean hasItems = false;
            if (level.getBlockEntity(rolls[i]) instanceof RandomizableContainerBlockEntity r) {
                r.unpackLootTable(null);
                hasItems = !r.isEmpty();
            }
            check(src, hasItems, "loot_rolls_" + names[i], "container at " + rolls[i].toShortString() + " rolled empty");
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
        victim.setNoAi(true); // tests that zombies hunt, not whether a civilian can outrun one
        level.addFreshEntity(victim);
        ZombieFollower bite = ModEntities.ZOMBIE_FOLLOWER.get().create(level);
        bite.moveTo(plaza.maxX() - 4.5, y, plaza.maxZ() - 2.5, 0, 0);
        level.addFreshEntity(bite);
        arenaGuard = g.getUUID();
        arenaTarget = target.getUUID();
        arenaVictim = victim.getUUID();
        arenaBiter = bite.getUUID();

        // Weird weapons, on a second plaza lot.
        Lot plaza2 = m.layout().lots().stream().filter(l -> l.type() == LotType.PLAZA).skip(1).findFirst().orElseThrow();
        double px = plaza2.minX() + 4.5, pz = plaza2.minZ() + 4.5;
        Civilian thrower = spawnStill(level, ModEntities.CIVILIAN.get().create(level), px - 6, y, pz);
        ZombieFollower blasted = spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), px + 1, y, pz);
        Civilian bystander = spawnStill(level, ModEntities.CIVILIAN.get().create(level), px - 1, y, pz);
        net.minecraft.world.entity.item.ItemEntity drop = new net.minecraft.world.entity.item.ItemEntity(level, px, y, pz + 1,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD));
        level.addFreshEntity(drop);
        float bystanderBefore = bystander.getHealth();
        ThrownPineapple.burst(level, null, thrower, new net.minecraft.world.phys.Vec3(px, y + 0.5, pz));
        check(src, blasted.getHealth() < blasted.getMaxHealth(), "pineapple_hurts_zombie", "zombie health " + blasted.getHealth());
        check(src, bystander.getHealth() == bystanderBefore && drop.isAlive(), "pineapple_spares_humans",
                "bystander " + bystanderBefore + "->" + bystander.getHealth() + ", drop alive=" + drop.isAlive());
        blasted.discard();
        bystander.discard();
        drop.discard();
        ZombieFollower catTarget = spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), px + 8, y, pz + 8);
        FeralCat.release(level, thrower, new net.minecraft.world.phys.Vec3(px + 6, y, pz + 8));
        arenaCatTarget = catTarget.getUUID();
        thrower.discard();

        // Armed civilians: one arms itself from a chest holding only a sword; one with a sword attacks a zombie.
        Lot home = m.layout().lots().stream().filter(l -> l.type() == LotType.HOUSE).skip(3).findFirst().orElseThrow();
        armingChest = Furnisher.at(home, HousePlan.chestSpots(home).get(0));
        if (level.getBlockEntity(armingChest) instanceof RandomizableContainerBlockEntity c) {
            c.setLootTable(null, 0);
            c.clearContent();
            c.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
        }
        Civilian looter = ModEntities.CIVILIAN.get().create(level);
        looter.moveTo(armingChest.getX() + 1.5, armingChest.getY(), armingChest.getZ() + 0.5, 0, 0);
        looter.setLootChance(1);
        level.addFreshEntity(looter);
        Lot plaza3 = m.layout().lots().stream().filter(l -> l.type() == LotType.PLAZA).skip(2).findFirst().orElseThrow();
        Civilian fighter = ModEntities.CIVILIAN.get().create(level);
        fighter.moveTo(plaza3.minX() + 3.5, y, plaza3.minZ() + 3.5, 0, 0);
        fighter.arm(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD), 0);
        level.addFreshEntity(fighter);
        arenaFightTarget = spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), plaza3.minX() + 6.5, y, plaza3.minZ() + 3.5).getUUID();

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
        var biter = level.getEntity(arenaBiter);
        check(src, arenaBiter != null && victimGone, "zombie_hunts_people", "civilian next to zombie still alive at "
                + (victim == null ? "?" : victim.blockPosition().toShortString()) + "; biter "
                + (biter == null ? "gone" : (biter.isAlive() ? "alive" : "dead") + " at " + biter.blockPosition().toShortString()
                + (biter instanceof ZombieFollower zf ? " target=" + zf.getTarget() : "")));
        var catTarget = level.getEntity(arenaCatTarget);
        boolean scratched = catTarget == null || !catTarget.isAlive()
                || ((ZombieFollower) catTarget).getHealth() < ((ZombieFollower) catTarget).getMaxHealth();
        check(src, arenaCatTarget != null && scratched, "feral_cat_attacks", "zombie next to a feral cat untouched");
        boolean swordTaken = !(level.getBlockEntity(armingChest) instanceof RandomizableContainerBlockEntity c)
                || c.countItem(net.minecraft.world.item.Items.IRON_SWORD) == 0;
        boolean someoneHasIt = !level.getEntitiesOfClass(Civilian.class, new net.minecraft.world.phys.AABB(armingChest).inflate(16),
                c -> c.getMainHandItem().is(net.minecraft.world.item.Items.IRON_SWORD)).isEmpty();
        check(src, swordTaken && someoneHasIt, "civilian_arms_from_chest", "sword taken=" + swordTaken + ", held by a civilian=" + someoneHasIt);
        var fightTarget = level.getEntity(arenaFightTarget);
        boolean fought = fightTarget == null || !fightTarget.isAlive()
                || ((ZombieFollower) fightTarget).getHealth() < ((ZombieFollower) fightTarget).getMaxHealth();
        check(src, arenaFightTarget != null && fought, "armed_civilian_fights", "zombie next to an armed civilian untouched");
        LOG.info("SELFTEST_AI DONE");
        return 1;
    }
}
