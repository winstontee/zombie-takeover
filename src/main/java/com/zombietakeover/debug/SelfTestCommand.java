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
import com.zombietakeover.entity.AntidoteDart;
import com.zombietakeover.entity.Sides;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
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
    private static UUID arenaGuard, arenaTarget, arenaVictim, arenaBiter, arenaCatTarget, arenaFightTarget, arenaStray, arenaWidow, arenaLooter, arenaDarted, arenaArmed, arenaGatherer, arenaHealer, arenaLaserTarget, arenaGunner, arenaFlamer, arenaFlameTarget, arenaWrecker;
    private static BlockPos wreckCrate;
    private static int wreckLot, wreckCratesBefore;
    private static BlockPos gearChest;
    private static int curesBeforeDart;
    private static double[] herdCentre;
    private static BlockPos armingChest;

    private SelfTestCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("zombietakeover")
                .then(Commands.literal("side").executes(c -> side(c.getSource())))
                .then(Commands.literal("creative").executes(c -> creative(c.getSource())))
                .then(Commands.literal("newmatch").executes(c -> newMatch(c.getSource()))));
        d.register(Commands.literal("zombietakeover") // admin and test commands: operators only
                .then(Commands.literal("selftest").requires(ZombieTakeoverAdmin.OP).executes(c -> selftest(c.getSource())))
                .then(Commands.literal("selftest_ai").requires(ZombieTakeoverAdmin.OP).executes(c -> selftestAi(c.getSource())))
                .then(Commands.literal("status").requires(ZombieTakeoverAdmin.OP).executes(c -> status(c.getSource())))
                .then(Commands.literal("selftest_guns").requires(ZombieTakeoverAdmin.OP).executes(c -> GunSelfTest.run(c.getSource())))
                .then(Commands.literal("sim").requires(ZombieTakeoverAdmin.OP).executes(c -> sim(c.getSource())))
                .then(Commands.literal("start").requires(ZombieTakeoverAdmin.OP).executes(c -> start(c.getSource())))
                .then(Commands.literal("build_underground").requires(ZombieTakeoverAdmin.OP).executes(c -> buildUnderground(c.getSource())))
                .then(Commands.literal("selftest_level2").requires(ZombieTakeoverAdmin.OP).then(Commands.argument("step", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 11))
                        .executes(c -> Level2SelfTest.run(c.getSource(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "step"))))));
    }

    /** Operator-only subcommands; {@code side} and {@code creative} are for everyone. */
    private static final class ZombieTakeoverAdmin {
        static final java.util.function.Predicate<CommandSourceStack> OP = s -> s.hasPermission(2);
    }

    private static int failures;

    static void check(CommandSourceStack src, boolean ok, String name, String detail) {
        String line = (ok ? "SELFTEST PASS " : "SELFTEST FAIL ") + name + (ok ? "" : ": " + detail);
        if (!ok) failures++;
        LOG.info(line);
        if (src.getEntity() != null) src.sendSystemMessage(Component.literal(line));
    }

    /**
     * Herds, tested on a glass platform high above the plaza where no human is in sight: a lone zombie should
     * walk 30 blocks to a group of three; and a zombie that spots a person brings nearby herd-mates along.
     */
    /**
     * Futuristic guns on a sky platform: a laser shot passes through a person and hits the zombie behind, using one
     * energy cell; the pulse SMG keeps firing while held; a civilian with a laser shoots a zombie (checked by
     * selftest_ai).
     */
    private static void gunTest(CommandSourceStack src, ServerLevel level, MatchManager m) {
        int py = CityBuilder.FLOOR_Y + 60, x0 = 60, z0 = -90; // inside the walls, or keepInside would pull the targets away
        for (int x = x0 - 1; x <= x0 + 14; x++)
            for (int z = z0 - 1; z <= z0 + 6; z++) level.setBlock(new BlockPos(x, py - 1, z), Blocks.GLASS.defaultBlockState(), 2);
        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.fromString("5e1f7e57-0000-4000-8000-0000000001a5"), "zt_selftest_gun");
        var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, profile);
        m.stats().join(fake.getUUID(), "zt_selftest_gun");
        m.stats().setTeam(fake.getUUID(), com.zombietakeover.match.Team.HUMAN);
        var cell = com.zombietakeover.registry.ModItems.ENERGY_CELL.get();
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;

        fake.getInventory().clearContent();
        fake.moveTo(x0 + 0.5, py, z0 + 1.5, -90f, 0f);
        Civilian bystander = spawnStill(level, ModEntities.CIVILIAN.get().create(level), x0 + 4.5, py, z0 + 1.5);
        ZombieFollower shot = spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 10.5, py, z0 + 1.5);
        fake.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, shot.getBoundingBox().getCenter());
        fake.setItemInHand(hand, new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.LASER_GUN.get()));
        fake.getInventory().add(new net.minecraft.world.item.ItemStack(cell, 5));
        GunDrive.begin(fake);
        GunDrive.click(fake);
        int cellsLeft = GunDrive.mag(fake);
        check(src, shot.getHealth() < shot.getMaxHealth() && bystander.getHealth() == bystander.getMaxHealth() && cellsLeft == 11,
                "laser_hits_zombie_through_people", "zombie " + shot.getHealth() + "/" + shot.getMaxHealth() + ", person "
                        + bystander.getHealth() + "/" + bystander.getMaxHealth() + ", shots left " + cellsLeft);
        check(src, shot.getMaxHealth() - shot.getHealth() >= 12f, "laser_hits_harder",
                "one laser shot took " + (shot.getMaxHealth() - shot.getHealth()) + " health (want at least 12)");
        bystander.discard();
        shot.discard();

        fake.getInventory().clearContent();
        ZombieFollower sprayed = spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 10.5, py, z0 + 3.5);
        fake.moveTo(x0 + 0.5, py, z0 + 3.5, -90f, 0f);
        fake.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, sprayed.getBoundingBox().getCenter());
        var smg = new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.PULSE_SMG.get());
        fake.setItemInHand(hand, smg);
        fake.getInventory().add(new net.minecraft.world.item.ItemStack(cell, 30));
        GunDrive.begin(fake);
        GunDrive.hold(fake, 20);
        GunDrive.release(fake);
        int fired = 30 - GunDrive.mag(fake);
        check(src, fired >= 5 && sprayed.getHealth() < sprayed.getMaxHealth(), "smg_fires_while_held",
                fired + " shots in 20 ticks, zombie " + sprayed.getHealth() + "/" + sprayed.getMaxHealth());
        sprayed.discard();
        fake.getInventory().clearContent();
        m.stats().setTeam(fake.getUUID(), com.zombietakeover.match.Team.NONE);

        Civilian gunner = ModEntities.CIVILIAN.get().create(level);
        gunner.moveTo(x0 + 1.5, py, z0 + 5.5, -90f, 0);
        gunner.arm(new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.LASER_GUN.get()), 10);
        gunner.setInvulnerable(true);
        arenaGunner = gunner.getUUID();
        level.addFreshEntity(gunner);
        arenaLaserTarget = spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 8.5, py, z0 + 5.5).getUUID();

        var table = level.getServer().reloadableRegistries().getLootTable(Furnisher.ARMORY);
        boolean laser = false, smgFound = false, cells = false;
        for (int i = 0; i < 400 && !(laser && smgFound && cells); i++) {
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
            for (var st : table.getRandomItems(params)) {
                laser |= st.is(com.zombietakeover.registry.ModItems.LASER_GUN.get());
                smgFound |= st.is(com.zombietakeover.registry.ModItems.PULSE_SMG.get());
                cells |= st.is(cell);
            }
        }
        var kitchen = level.getServer().reloadableRegistries().getLootTable(Furnisher.KITCHEN);
        int cats = 0;
        for (int i = 0; i < 200; i++) {
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
            for (var st : kitchen.getRandomItems(params)) if (st.is(com.zombietakeover.registry.ModItems.FERAL_CAT.get())) cats++;
        }
        check(src, cats >= 20, "cats_in_kitchen_loot", cats + " feral cats in 200 kitchen rolls (want at least 20)");
        check(src, laser && smgFound && cells, "guns_in_tower_loot", "in 400 tower rolls: laser=" + laser + " smg=" + smgFound + " cells=" + cells);
    }

    /** Rolls a chest loot table {@code rolls} times and counts each item that comes out. */
    private static java.util.Map<net.minecraft.world.item.Item, Integer> roll(ServerLevel level,
            net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> key, int rolls) {
        var table = level.getServer().reloadableRegistries().getLootTable(key);
        var counts = new java.util.HashMap<net.minecraft.world.item.Item, Integer>();
        for (int i = 0; i < rolls; i++) {
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
            for (var st : table.getRandomItems(params)) counts.merge(st.getItem(), 1, Integer::sum);
        }
        return counts;
    }

    /**
     * The second batch of weapons on another sky platform: the plasma shotgun's spread, the railgun's piercing
     * charged shot, the flamethrower, the freeze ray, thrown junk and the broom; where they turn up; and that a
     * civilian with a flamethrower uses it (checked by selftest_ai).
     */
    private static void arsenalTest(CommandSourceStack src, ServerLevel level, MatchManager m) {
        int py = CityBuilder.FLOOR_Y + 60, x0 = -100, z0 = -100; // inside the force-loaded city, so the civilian here ticks
        for (int x = x0 - 1; x <= x0 + 18; x++)
            for (int z = z0 - 1; z <= z0 + 24; z++) level.setBlock(new BlockPos(x, py - 1, z), Blocks.GLASS.defaultBlockState(), 2);
        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.fromString("5e1f7e57-0000-4000-8000-0000000001a6"), "zt_selftest_arsenal");
        var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, profile);
        m.stats().join(fake.getUUID(), "zt_selftest_arsenal");
        m.stats().setTeam(fake.getUUID(), com.zombietakeover.match.Team.HUMAN);
        var cell = com.zombietakeover.registry.ModItems.ENERGY_CELL.get();
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var eyes = net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES;
        java.util.function.Function<ZombieFollower, String> hp = z -> z.getHealth() + "/" + z.getMaxHealth();
        java.util.function.Predicate<ZombieFollower> hurt = z -> z.getHealth() < z.getMaxHealth();

        // Plasma shotgun: one blast fans out over three zombies side by side, two cells.
        fake.getInventory().clearContent();
        fake.moveTo(x0 + 0.5, py, z0 + 2.5, -90f, 0f);
        List<ZombieFollower> fan = List.of(
                spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 5.5, py, z0 + 1.5),
                spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 5.5, py, z0 + 2.5),
                spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 5.5, py, z0 + 3.5));
        fake.lookAt(eyes, fan.get(1).getBoundingBox().getCenter());
        fake.setItemInHand(hand, new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.PLASMA_SHOTGUN.get()));
        fake.getInventory().add(new net.minecraft.world.item.ItemStack(cell, 10));
        GunDrive.begin(fake);
        GunDrive.click(fake);
        long fanHit = fan.stream().filter(hurt).count();
        int fanShots = 6 - GunDrive.mag(fake);
        check(src, fanHit == 3 && fanShots == 1, "shotgun_spreads", fanHit + " of 3 zombies hit, " + fanShots + " shots used");
        float fanMiddle = fan.get(1).getMaxHealth() - fan.get(1).getHealth();
        fan.forEach(ZombieFollower::discard);

        // Railgun: a quick tap does nothing; a full charge pierces a whole line of zombies for four cells.
        fake.getInventory().clearContent();
        fake.moveTo(x0 + 0.5, py, z0 + 6.5, -90f, 0f);
        List<ZombieFollower> line = List.of(
                spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 6.5, py, z0 + 6.5),
                spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 10.5, py, z0 + 6.5),
                spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 14.5, py, z0 + 6.5));
        fake.lookAt(eyes, line.get(2).getBoundingBox().getCenter());
        var rail = new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.RAILGUN.get());
        fake.setItemInHand(hand, rail);
        fake.getInventory().add(new net.minecraft.world.item.ItemStack(cell, 10));
        GunDrive.begin(fake);
        GunDrive.hold(fake, 5);
        GunDrive.release(fake);
        boolean tapIdle = line.stream().noneMatch(hurt) && GunDrive.mag(fake) == 4;
        GunDrive.hold(fake, 25);
        GunDrive.release(fake);
        long railHit = line.stream().filter(hurt).count();
        int railShots = 4 - GunDrive.mag(fake);
        check(src, tapIdle && railHit == 3 && railShots == 1, "railgun_pierces_line",
                "tap did nothing=" + tapIdle + ", charged shot hit " + railHit + " of 3, " + railShots + " shots used");
        line.forEach(ZombieFollower::discard);

        // Flamethrower: held for half a second, it sets a zombie four blocks off alight.
        fake.getInventory().clearContent();
        fake.moveTo(x0 + 0.5, py, z0 + 9.5, -90f, 0f);
        ZombieFollower torched = spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 4.5, py, z0 + 9.5);
        fake.lookAt(eyes, torched.getBoundingBox().getCenter());
        var flamer = new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.FLAMETHROWER.get());
        fake.setItemInHand(hand, flamer);
        fake.getInventory().add(new net.minecraft.world.item.ItemStack(cell, 10));
        GunDrive.begin(fake);
        GunDrive.hold(fake, 10);
        GunDrive.release(fake);
        int flameShots = 50 - GunDrive.mag(fake);
        check(src, torched.isOnFire() && flameShots == 5, "flamethrower_ignites",
                "zombie on fire=" + torched.isOnFire() + ", " + flameShots + " sprays in 10 ticks");
        float torchedLoss = torched.getMaxHealth() - torched.getHealth();
        // Once lit, it burns to death within 3 seconds.
        for (int t = 0; t < com.zombietakeover.item.FlameBurn.TICKS; t++) com.zombietakeover.item.FlameBurns.tick();
        check(src, !torched.isAlive(), "flamethrower_kills_in_3s", "zombie health after 3 s alight=" + torched.getHealth());
        torched.discard();

        // Freeze ray: the zombie can't move, and while frozen its bite does nothing.
        fake.getInventory().clearContent();
        fake.moveTo(x0 + 0.5, py, z0 + 12.5, -90f, 0f);
        ZombieFollower iced = spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 12.5, py, z0 + 12.5);
        fake.lookAt(eyes, iced.getBoundingBox().getCenter());
        fake.setItemInHand(hand, new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.FREEZE_RAY.get()));
        fake.getInventory().add(new net.minecraft.world.item.ItemStack(cell, 10));
        GunDrive.begin(fake);
        GunDrive.click(fake);
        var slow = iced.getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
        check(src, com.zombietakeover.item.FreezeRayItem.isFrozen(iced) && slow != null && slow.getAmplifier() >= 9
                        && GunDrive.mag(fake) == 7, "freeze_ray_freezes",
                "slowness=" + slow + ", shots left " + GunDrive.mag(fake));
        float icedLoss = iced.getMaxHealth() - iced.getHealth();
        check(src, fanMiddle >= 8f && torchedLoss >= 2f && icedLoss >= 2f, "new_guns_hit_harder",
                "shotgun centre zombie lost " + fanMiddle + " (want 8+), flamethrower " + torchedLoss + " (want 2+), freeze ray " + icedLoss + " (want 2+)");
        Civilian bitten = spawnStill(level, ModEntities.CIVILIAN.get().create(level), x0 + 13.5, py, z0 + 12.5);
        iced.doHurtTarget(bitten);
        check(src, bitten.getHealth() == bitten.getMaxHealth(), "frozen_zombie_cant_bite",
                "person bitten by a frozen zombie: " + bitten.getHealth() + "/" + bitten.getMaxHealth());
        bitten.discard();
        iced.discard();

        // Junk: each throwable hurts a zombie three blocks away; baseballs and rocks can be picked up again.
        var junk = List.of(com.zombietakeover.registry.ModItems.BASEBALL.get(), com.zombietakeover.registry.ModItems.ROCK.get(),
                com.zombietakeover.registry.ModItems.TOMATO.get(), com.zombietakeover.registry.ModItems.COCONUT.get());
        StringBuilder junkWhy = new StringBuilder();
        boolean junkOk = true, ballBack = false;
        for (int i = 0; i < junk.size(); i++) {
            fake.getInventory().clearContent();
            double jz = z0 + 15.5 + i * 2;
            fake.moveTo(x0 + 0.5, py, jz, -90f, 0f);
            ZombieFollower mark = spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 3.5, py, jz);
            fake.lookAt(eyes, mark.getBoundingBox().getCenter());
            fake.getCooldowns().removeCooldown(junk.get(i));
            fake.setItemInHand(hand, new net.minecraft.world.item.ItemStack(junk.get(i), 2));
            fake.getItemInHand(hand).use(level, fake, hand);
            var box = new net.minecraft.world.phys.AABB(x0 - 1, py - 1, jz - 2, x0 + 6, py + 3, jz + 2);
            for (int t = 0; t < 30; t++) level.getEntitiesOfClass(com.zombietakeover.entity.ThrownJunk.class, box).forEach(net.minecraft.world.entity.Entity::tick);
            boolean ok = hurt.test(mark) && fake.getItemInHand(hand).getCount() == 1;
            junkOk &= ok;
            if (!ok) junkWhy.append(junk.get(i)).append(" zombie ").append(hp.apply(mark)).append(" left in hand ").append(fake.getItemInHand(hand).getCount()).append("; ");
            if (i == 0) ballBack = !level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box,
                    e -> e.getItem().is(junk.get(0))).isEmpty();
            level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box).forEach(net.minecraft.world.entity.Entity::discard);
            mark.discard();
        }
        check(src, junkOk, "junk_throwables_hurt", junkWhy.toString());
        check(src, ballBack, "baseball_can_be_picked_up", "no baseball lying near the zombie after the throw");

        // Broom: barely hurts, but sweeps a zombie well back.
        fake.getInventory().clearContent();
        fake.moveTo(x0 + 10.5, py, z0 + 15.5, -90f, 0f);
        ZombieFollower swept = spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 11.8, py, z0 + 15.5);
        var broom = new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.BROOM.get());
        fake.setItemInHand(hand, broom);
        // A fake player never ticks, so apply the held item's attributes by hand.
        broom.forEachModifier(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                (attr, mod) -> fake.getAttribute(attr).addOrUpdateTransientModifier(mod));
        fake.attack(swept);
        broom.forEachModifier(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                (attr, mod) -> fake.getAttribute(attr).removeModifier(mod.id()));
        double push = swept.getDeltaMovement().horizontalDistance();
        check(src, push > 0.6 && swept.getHealth() >= swept.getMaxHealth() - 2f, "broom_sweeps_back",
                "zombie pushed " + String.format("%.2f", push) + ", health " + hp.apply(swept));
        swept.discard();
        fake.getInventory().clearContent();
        m.stats().setTeam(fake.getUUID(), com.zombietakeover.match.Team.NONE);

        // Civilians rank them sensibly.
        int railS = Civilian.scoreOf(new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.RAILGUN.get()), true);
        int laserS = Civilian.scoreOf(new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.LASER_GUN.get()), true);
        int freezeS = Civilian.scoreOf(new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.FREEZE_RAY.get()), true);
        int flameS = Civilian.scoreOf(new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.FLAMETHROWER.get()), true);
        int shotS = Civilian.scoreOf(new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.PLASMA_SHOTGUN.get()), true);
        int panS = Civilian.scoreOf(new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.FRYING_PAN.get()), true);
        int broomS = Civilian.scoreOf(new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.BROOM.get()), true);
        int rockS = Civilian.scoreOf(new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.ROCK.get()), true);
        int pineS = Civilian.scoreOf(new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.PINEAPPLE.get()), true);
        int dryRail = Civilian.scoreOf(new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.RAILGUN.get()), false);
        check(src, railS > laserS && shotS > 50 && flameS > 50 && freezeS > 40 && broomS > 0 && broomS < panS
                        && rockS > 0 && rockS < pineS && dryRail == 0, "new_weapons_ranked",
                "rail=" + railS + " laser=" + laserS + " shotgun=" + shotS + " flame=" + flameS + " freeze=" + freezeS
                        + " pan=" + panS + " broom=" + broomS + " rock=" + rockS + " pineapple=" + pineS + " dry rail=" + dryRail);

        Civilian flamerCiv = ModEntities.CIVILIAN.get().create(level);
        flamerCiv.moveTo(x0 + 10.5, py, z0 + 20.5, -90f, 0);
        flamerCiv.arm(new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.FLAMETHROWER.get()), 40);
        flamerCiv.setInvulnerable(true);
        arenaFlamer = flamerCiv.getUUID();
        level.addFreshEntity(flamerCiv);
        arenaFlameTarget = spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 14.5, py, z0 + 20.5).getUUID();

        var tower = roll(level, Furnisher.ARMORY, 400);
        var homes = roll(level, Furnisher.KITCHEN, 200);
        roll(level, Furnisher.BEDROOM, 200).forEach((k, v) -> homes.merge(k, v, Integer::sum));
        StringBuilder missing = new StringBuilder();
        for (var it : List.of(com.zombietakeover.registry.ModItems.PLASMA_SHOTGUN.get(), com.zombietakeover.registry.ModItems.RAILGUN.get(),
                com.zombietakeover.registry.ModItems.FLAMETHROWER.get(), com.zombietakeover.registry.ModItems.FREEZE_RAY.get()))
            if (!tower.containsKey(it)) missing.append(it).append(" ");
        check(src, missing.isEmpty(), "new_guns_in_tower_loot", "never in 400 tower rolls: " + missing);
        StringBuilder junkMissing = new StringBuilder();
        for (var it : List.of(com.zombietakeover.registry.ModItems.BASEBALL.get(), com.zombietakeover.registry.ModItems.ROCK.get(),
                com.zombietakeover.registry.ModItems.TOMATO.get(), com.zombietakeover.registry.ModItems.COCONUT.get(),
                com.zombietakeover.registry.ModItems.BROOM.get()))
            if (homes.getOrDefault(it, 0) < 5) junkMissing.append(it).append("=").append(homes.getOrDefault(it, 0)).append(" ");
        check(src, junkMissing.isEmpty(), "junk_in_house_loot", "under 5 in 400 house rolls: " + junkMissing);
    }

    /**
     * A wrecker zombie a few steps from a market crate, with nobody nearby: by selftest_ai it should have smashed
     * the crate, and the market should count one crate fewer.
     */
    private static void wreckerSetup(ServerLevel level, MatchManager m) {
        Lot market = m.layout().lots().stream().filter(l -> l.type() == LotType.MARKET).findFirst().orElseThrow();
        int[] c = m.layout().crates(market).get(0);
        wreckCrate = new BlockPos(c[0], CityBuilder.FLOOR_Y, c[1]);
        wreckLot = market.index();
        wreckCratesBefore = m.state().cratesLeft(wreckLot);
        var near = new net.minecraft.world.phys.AABB(wreckCrate).inflate(10);
        level.getEntitiesOfClass(Mob.class, near, e -> !(e instanceof ZombieFollower)).forEach(Mob::discard);
        ZombieFollower wrecker = ModEntities.ZOMBIE_FOLLOWER.get().create(level);
        for (int i = 0; i < 1000 && !wrecker.isWrecker(); i++) wrecker.setUUID(UUID.randomUUID());
        wrecker.moveTo(c[0] + 0.5, CityBuilder.FLOOR_Y, c[1] - 3.5, 0, 0);
        wrecker.setInvulnerable(true);
        level.addFreshEntity(wrecker);
        arenaWrecker = wrecker.getUUID();
    }

    /** A zombie player breaks a crate with exactly six punches, and holding the button breaks one about as fast. */
    private static void crateHitsTest(CommandSourceStack src, ServerLevel level, MatchManager m) {
        Lot market = m.layout().lots().stream().filter(l -> l.type() == LotType.MARKET).skip(1).findFirst().orElseThrow();
        int[] c = m.layout().crates(market).get(0);
        BlockPos pos = new BlockPos(c[0], CityBuilder.FLOOR_Y, c[1]);
        // Wrecker zombies may already have hit this crate: clear them away and start the count from zero.
        level.getEntitiesOfClass(ZombieFollower.class, new net.minecraft.world.phys.AABB(pos).inflate(16)).forEach(ZombieFollower::discard);
        m.resetCrateHitsForTest(pos);
        int before = m.state().cratesLeft(market.index());
        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.fromString("5e1f7e57-0000-4000-8000-00000000c4a7"), "zt_selftest_punch");
        var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, profile);
        m.stats().join(fake.getUUID(), "zt_selftest_punch");
        m.stats().setTeam(fake.getUUID(), com.zombietakeover.match.Team.ZOMBIE);
        fake.moveTo(c[0] + 0.5, CityBuilder.FLOOR_Y, c[1] - 1.5, 0, 0);
        boolean standingAfterFive = true;
        for (int i = 1; i <= 6; i++) {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock(
                    fake, pos, net.minecraft.core.Direction.NORTH,
                    net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action.START));
            if (i == 5) standingAfterFive = level.getBlockState(pos).getBlock() instanceof com.zombietakeover.block.SupplyCrateBlock;
        }
        boolean gone = !(level.getBlockState(pos).getBlock() instanceof com.zombietakeover.block.SupplyCrateBlock);
        int after = m.state().cratesLeft(market.index());
        check(src, standingAfterFive && gone && after == before - 1, "crate_breaks_in_six_hits",
                "standing after 5 punches=" + standingAfterFive + ", gone after 6=" + gone + ", market crates " + before + " -> " + after);
        m.stats().setTeam(fake.getUUID(), com.zombietakeover.match.Team.NONE);
        float hardness = com.zombietakeover.registry.ModBlocks.AMMO_CRATE.get().defaultBlockState().getDestroySpeed(level, pos);
        check(src, hardness <= 1.0f, "crate_breaks_quickly_by_holding", "crate hardness " + hardness + " (want 1.0 or less)");
    }

    /** Fighters get the configured health, others 16; a hurt civilian with no zombie near slowly recovers. */
    private static void toughnessTest(CommandSourceStack src, ServerLevel level) {
        Civilian fighter = null, other = null;
        for (int i = 0; i < 200 && (fighter == null || other == null); i++) {
            Civilian c = ModEntities.CIVILIAN.get().create(level);
            if (c.fighter() && fighter == null) fighter = c;
            else if (!c.fighter() && other == null) other = c;
        }
        check(src, fighter != null && other != null && fighter.getMaxHealth() == Config.FIGHTER_HEALTH.get().floatValue() && fighter.getHealth() == fighter.getMaxHealth()
                        && other.getMaxHealth() == 16f
                        && other.getMaxHealth() == 16f, "fighter_health_from_config",
                "fighter " + (fighter == null ? "?" : fighter.getHealth() + "/" + fighter.getMaxHealth())
                        + ", other " + (other == null ? "?" : other.getHealth() + "/" + other.getMaxHealth()));
        int px = 70, py = CityBuilder.FLOOR_Y + 60, pz = 70;
        level.setBlock(new BlockPos(px, py - 1, pz), Blocks.GLASS.defaultBlockState(), 2);
        Civilian healer = spawnStill(level, ModEntities.CIVILIAN.get().create(level), px + 0.5, py, pz + 0.5);
        healer.setHealth(4f);
        arenaHealer = healer.getUUID();
    }

    private static void herdTest(CommandSourceStack src, ServerLevel level) {
        int py = CityBuilder.FLOOR_Y + 60, x0 = -20, z0 = -2;
        for (int x = x0 - 1; x <= x0 + 36; x++) {
            for (int z = z0 - 1; z <= z0 + 5; z++) {
                boolean rim = x == x0 - 1 || x == x0 + 36 || z == z0 - 1 || z == z0 + 5;
                level.setBlock(new BlockPos(x, py - 1, z), Blocks.GLASS.defaultBlockState(), 2);
                if (rim) for (int h = 0; h < 2; h++) level.setBlock(new BlockPos(x, py + h, z), Blocks.GLASS.defaultBlockState(), 2);
            }
        }
        // Herd alert, checked at once and before the herd exists: a mate 10 blocks away takes the same target.
        ZombieFollower spotter = spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 12.5, py, z0 + 1.5);
        ZombieFollower mate = spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 22.5, py, z0 + 1.5);
        Civilian bait = spawnStill(level, ModEntities.CIVILIAN.get().create(level), x0 + 13.5, py, z0 + 3.5);
        spotter.setTarget(bait);
        check(src, mate.getTarget() == bait, "herd_alert", "mate's target is " + mate.getTarget());
        spotter.discard();
        mate.discard();
        bait.discard();
        // A zombie whose person is gone (infected, killed) must let go, or it stands still for good.
        ZombieFollower widow = ModEntities.ZOMBIE_FOLLOWER.get().create(level);
        widow.moveTo(x0 + 33.5, py, z0 + 4.5, 0, 0);
        level.addFreshEntity(widow);
        Civilian gone = spawnStill(level, ModEntities.CIVILIAN.get().create(level), x0 + 30.5, py, z0 + 4.5);
        widow.setTarget(gone);
        gone.discard();
        arenaWidow = widow.getUUID();
        for (int i = 0; i < 3; i++) spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 31.5 + i, py, z0 + 1.5 + i);
        herdCentre = new double[]{x0 + 32.5, z0 + 2.5};
        ZombieFollower stray = ModEntities.ZOMBIE_FOLLOWER.get().create(level);
        stray.moveTo(x0 + 1.5, py, z0 + 2.5, 0, 0);
        level.addFreshEntity(stray);
        arenaStray = stray.getUUID();
    }

    /**
     * Antidotes: a fake zombie player rummages an unrolled chest (antidote and bread) and gets the antidote only,
     * then drinks it and is back on the human side. The fake player is taken off the leaderboard afterwards.
     */
    private static void antidoteTest(CommandSourceStack src, ServerLevel level, MatchManager m) {
        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.fromString("5e1f7e57-0000-4000-8000-00000000a11d"), "zt_selftest");
        var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, profile);
        m.stats().join(fake.getUUID(), "zt_selftest");
        m.stats().setTeam(fake.getUUID(), com.zombietakeover.match.Team.ZOMBIE);
        fake.getInventory().clearContent();
        BlockPos at = new BlockPos(0, CityBuilder.FLOOR_Y + 80, 0);
        level.setBlock(at, Blocks.CHEST.defaultBlockState(), 2);
        int found = 0;
        boolean breadLeft = false;
        if (level.getBlockEntity(at) instanceof RandomizableContainerBlockEntity c) {
            c.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                    com.zombietakeover.ZombieTakeover.id("chests/test_antidote")), 1L);
            m.rummage(fake, c);
            found = fake.getInventory().countItem(com.zombietakeover.registry.ModItems.ANTIDOTE.get());
            breadLeft = c.countItem(net.minecraft.world.item.Items.BREAD) == 1;
        }
        check(src, found == 1 && breadLeft, "rummage_rolls_loot", "antidotes taken=" + found + ", bread left in chest=" + breadLeft);
        // Zombie players pick up dropped antidotes, and nothing else.
        fake.getInventory().clearContent();
        fake.moveTo(0.5, CityBuilder.FLOOR_Y + 81, 0.5);
        var antidoteDrop = new net.minecraft.world.entity.item.ItemEntity(level, 0.5, CityBuilder.FLOOR_Y + 81, 0.5,
                new net.minecraft.world.item.ItemStack(com.zombietakeover.registry.ModItems.ANTIDOTE.get()));
        var breadDrop = new net.minecraft.world.entity.item.ItemEntity(level, 0.5, CityBuilder.FLOOR_Y + 81, 0.5,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD));
        for (var drop : List.of(antidoteDrop, breadDrop)) {
            drop.setNoPickUpDelay();
            level.addFreshEntity(drop);
            drop.playerTouch(fake);
        }
        int gotAntidote = fake.getInventory().countItem(com.zombietakeover.registry.ModItems.ANTIDOTE.get());
        int gotBread = fake.getInventory().countItem(net.minecraft.world.item.Items.BREAD);
        check(src, gotAntidote == 1 && gotBread == 0, "zombie_pickup_antidote_only", "antidotes=" + gotAntidote + " bread=" + gotBread);
        antidoteDrop.discard();
        breadDrop.discard();
        int curesBefore = m.stats().cures();
        boolean cured = m.cure(fake);
        check(src, cured && m.stats().team(fake.getUUID()) == com.zombietakeover.match.Team.HUMAN && m.stats().cures() == curesBefore + 1,
                "antidote_cures", "cure=" + cured + " team=" + m.stats().team(fake.getUUID()) + " cures " + curesBefore + "->" + m.stats().cures());
        m.stats().setTeam(fake.getUUID(), com.zombietakeover.match.Team.NONE);
        fake.getInventory().clearContent();
        level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
    }

    /**
     * The antidote gun. Momentum is driven through the match and put straight back, so the real turret never fires
     * on the AI arenas (all of them are within its range). A separate test turret on a sky platform fires one real
     * dart at a zombie that stands still; selftest_ai checks it became a person.
     */
    private static void turretTest(CommandSourceStack src, ServerLevel level, MatchManager m) {
        check(src, m.turretCount() == 1, "turret_spawned", m.turretCount() + " turrets");
        var mo = m.momentum();
        var phase = mo.phase();
        long endsAt = mo.phaseEndsAt();
        long[] recent = mo.recent();
        for (int i = 0; i < 8; i++) m.recordInfection();
        var now = mo.update(m.state().elapsedTicks());
        check(src, phase == com.zombietakeover.match.Momentum.Phase.OFFLINE && now == com.zombietakeover.match.Momentum.Phase.ONLINE,
                "turret_goes_online", "phase " + phase + " -> " + now + " after 8 infections");
        // Hold the real turret in cooldown through the AI phase: the live match's own infections would otherwise
        // switch it on, and every AI arena is within its range.
        mo.restore(com.zombietakeover.match.Momentum.Phase.COOLDOWN, m.state().elapsedTicks() + 90 * 20, new long[0]);

        int py = CityBuilder.FLOOR_Y + 60, x0 = 40, z0 = 40;
        var box = new net.minecraft.world.phys.AABB(x0 - 1, py - 1, z0 - 1, x0 + 10, py + 3, z0 + 3);
        level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box).forEach(net.minecraft.world.entity.Entity::discard);
        for (int x = x0 - 1; x <= x0 + 10; x++) for (int z = z0 - 1; z <= z0 + 3; z++) level.setBlock(new BlockPos(x, py - 1, z), Blocks.GLASS.defaultBlockState(), 2);
        var gun = spawnStill(level, ModEntities.ANTIDOTE_TURRET.get().create(level), x0 + 0.5, py, z0 + 1.5);
        ZombieFollower darted = spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), x0 + 7.5, py, z0 + 1.5);
        arenaDarted = darted.getUUID();
        curesBeforeDart = m.stats().cures(); // the dart zombie below, plus the zombie player cured by a dart
        gun.fireAt(darted);
        gun.discard();

        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.fromString("5e1f7e57-0000-4000-8000-00000000da27"), "zt_selftest_dart");
        var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, profile);
        m.stats().join(fake.getUUID(), "zt_selftest_dart");
        m.stats().setTeam(fake.getUUID(), com.zombietakeover.match.Team.ZOMBIE);
        fake.removeAllEffects();
        AntidoteDart.hitZombie(level, gun, fake);
        check(src, m.stats().team(fake.getUUID()) == com.zombietakeover.match.Team.HUMAN, "dart_cures_player",
                "a zombie player hit by an antidote dart is on team " + m.stats().team(fake.getUUID()));
        m.stats().setTeam(fake.getUUID(), com.zombietakeover.match.Team.NONE);
    }

    /** Last of all: only zombies can hurt the real turret, and smashing it ends it for the match. */
    private static void smashTurret(CommandSourceStack src, ServerLevel level, MatchManager m) {
        var turrets = level.getEntities(ModEntities.ANTIDOTE_TURRET.get(), net.minecraft.world.entity.Mob::isAlive);
        if (turrets.isEmpty()) {
            check(src, false, "turret_smashable", "no turret to smash");
            return;
        }
        var t = turrets.get(0);
        int py = CityBuilder.FLOOR_Y + 60;
        Civilian person = spawnStill(level, ModEntities.CIVILIAN.get().create(level), 50.5, py, 60.5);
        ZombieFollower smasher = spawnStill(level, ModEntities.ZOMBIE_FOLLOWER.get().create(level), 52.5, py, 60.5);
        float before = t.getHealth();
        t.hurt(level.damageSources().mobAttack(person), 50f);
        boolean spared = t.getHealth() == before;
        t.hurt(level.damageSources().mobAttack(smasher), 10_000f);
        person.discard();
        smasher.discard();
        check(src, spared && !t.isAlive() && m.turretPhase() == com.zombietakeover.match.Momentum.Phase.DESTROYED && m.turretDestroyedAt() >= 0,
                "turret_smashable", "person's hit ignored=" + spared + " dead=" + !t.isAlive() + " phase=" + m.turretPhase());
    }

    /** An AI-only match for tools/balance.sh: start with nobody playing and sprint through the whole timer. */
    private static int sim(CommandSourceStack src) {
        MatchManager m = MatchManager.get(src.getServer().overworld());
        if (m == null || m.state().started()) {
            LOG.info("SIM refused: " + (m == null ? "not a Zombie City world" : "match already started"));
            return 0;
        }
        m.start();
        MatchManager.logGear = true;
        int ticks = m.state().ticksLeft() + 200;
        // Room for a Level 2 too, if Level 1 ends on time with people left; an earlier end just idles frozen.
        if (com.zombietakeover.Config.LEVEL2_ENABLED.get()) {
            ticks += com.zombietakeover.Config.LEVEL2_MINUTES.get() * 60 * 20 + com.zombietakeover.match.Level2.CHANGEOVER_TICKS + 400;
        }
        src.getServer().getCommands().performPrefixedCommand(src.getServer().createCommandSourceStack(), "tick sprint " + ticks);
        LOG.info("SIM started, sprinting " + ticks + " ticks: startingZombies=" + com.zombietakeover.Config.STARTING_ZOMBIES.get()
                + " turretInfectionsTrigger=" + com.zombietakeover.Config.TURRET_INFECTIONS_TRIGGER.get()
                + " civilianLootChance=" + com.zombietakeover.Config.CIVILIAN_LOOT_CHANCE.get()
                + " guardDamage=" + com.zombietakeover.Config.GUARD_DAMAGE.get()
                + " zombieSpeed=" + com.zombietakeover.Config.ZOMBIE_SPEED.get() + " turretRange=" + com.zombietakeover.Config.TURRET_RANGE.get());
        return 1;
    }

    /** Why the arming test's looter may not have reached its chest. */
    private static String looterState(ServerLevel level) {
        if (!(level.getEntity(arenaLooter) instanceof Civilian c) || !c.isAlive()) return "looter gone (infected or dead)";
        double zd = level.getEntitiesOfClass(LivingEntity.class, c.getBoundingBox().inflate(32), Sides::isZombie).stream()
                .mapToDouble(c::distanceTo).min().orElse(-1);
        return String.format("looter %.1f from chest, searched=%b, nearest zombie %.1f, panicking=%b",
                Math.sqrt(c.distanceToSqr(armingChest.getX() + 0.5, armingChest.getY(), armingChest.getZ() + 0.5)),
                c.searched(armingChest.asLong()), zd, c.isPanicking());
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

    /** Debug: carve the Level 2 underground now and log how long it took. */
    private static int buildUnderground(CommandSourceStack src) {
        MatchManager m = MatchManager.get(src.getLevel());
        if (m == null) { src.sendFailure(Component.literal("Not a Zombie City world")); return 0; }
        long t = System.nanoTime();
        com.zombietakeover.city.Underground u = com.zombietakeover.city.Underground.plan(m.layout(), src.getLevel().getSeed());
        long planMs = (System.nanoTime() - t) / 1_000_000L;
        long ms = com.zombietakeover.world.UndergroundBuilder.build(src.getLevel(), u, 20);
        LOG.info("UNDERGROUND cells={} plan_ms={} build_ms={}", u.cells().size(), planMs, ms);
        return 1;
    }

    /** Anyone: open the pick-a-side screen again (to join the match from Creative mode). */
    private static int side(CommandSourceStack src) {
        MatchManager m = MatchManager.get(src.getLevel());
        if (m == null || !(src.getEntity() instanceof net.minecraft.server.level.ServerPlayer p)) return 0;
        m.openSidePicker(p);
        return 1;
    }

    /** Anyone: leave your side and build in Creative mode. */
    private static int creative(CommandSourceStack src) {
        MatchManager m = MatchManager.get(src.getLevel());
        if (m == null || !(src.getEntity() instanceof net.minecraft.server.level.ServerPlayer p)) return 0;
        m.goCreative(p);
        return 1;
    }

    /** Anyone once the match is over, operators at any time: a new match in this world, builds kept. */
    private static int newMatch(CommandSourceStack src) {
        MatchManager m = MatchManager.get(src.getLevel());
        if (m == null) { src.sendFailure(Component.literal("Not a Zombie City world")); return 0; }
        var player = src.getEntity() instanceof net.minecraft.server.level.ServerPlayer p ? p : null;
        return m.requestNewMatch(src.hasPermission(2), player) ? 1 : 0;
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
                + " depotsLeft=" + m.state().sitesLeft(LotType.DEPOT) + " result=" + m.state().result()
                + " turrets=" + m.turretCount() + " turret=" + m.turretPhase()
                + " level=" + m.state().level() + " out=" + m.level2().out().size() + " l2built=" + m.level2().built();
        LOG.info(line);
        if (src.getEntity() != null) src.sendSystemMessage(Component.literal(line));
        return 1;
    }

    /** Nobody stays outside the walls: a zombie standing outside is put back on a road inside. */
    private static void wallsTest(CommandSourceStack src, ServerLevel level, MatchManager m) {
        int x = m.layout().half() + 6;
        level.getChunk(x >> 4, 0);
        ZombieFollower out = ModEntities.ZOMBIE_FOLLOWER.get().create(level);
        out.moveTo(x + 0.5, CityBuilder.FLOOR_Y, 0.5, 0, 0);
        out.setNoAi(true);
        level.addFreshEntity(out);
        m.keepInsideForTest();
        boolean inside = m.layout().inside(out.getBlockX(), out.getBlockZ()) && out.getBlockY() == CityBuilder.FLOOR_Y;
        check(src, inside, "escapee_brought_back", "zombie now at " + out.blockPosition());
        out.discard();
    }

    /**
     * Creative: a player on a side who goes Creative is on no side and nobody's target; joining a side again
     * empties the Creative inventory first.
     */
    private static void creativeTest(CommandSourceStack src, ServerLevel level, MatchManager m) {
        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.fromString("5e1f7e57-0000-4000-8000-0000000001c7"), "zt_selftest_builder");
        var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, profile);
        m.stats().join(fake.getUUID(), "zt_selftest_builder");
        m.stats().setTeam(fake.getUUID(), com.zombietakeover.match.Team.ZOMBIE);
        m.goCreative(fake);
        boolean off = m.team(fake) == com.zombietakeover.match.Team.NONE && fake.isCreative()
                && !com.zombietakeover.entity.Sides.isHuman(fake) && !com.zombietakeover.entity.Sides.isZombie(fake);
        check(src, off, "creative_on_no_side", "team=" + m.team(fake) + " creative=" + fake.isCreative());
        fake.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_BLOCK, 64));
        m.chooseTeam(fake, com.zombietakeover.match.Team.HUMAN);
        boolean clean = m.team(fake) == com.zombietakeover.match.Team.HUMAN && !fake.isCreative()
                && fake.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND_BLOCK) == 0;
        check(src, clean, "creative_leaves_items_behind", "team=" + m.team(fake) + " creative=" + fake.isCreative()
                + " diamond blocks=" + fake.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND_BLOCK));
        m.stats().setTeam(fake.getUUID(), com.zombietakeover.match.Team.NONE);
        fake.getInventory().clearContent();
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

        // Crates exist where the layout says, in every market and depot, apart from any wreckers already smashed.
        int missing = 0, total = 0, smashed = 0;
        for (Lot lot : m.layout().lots()) {
            if (lot.isSupplySite()) smashed += m.layout().crates(lot).size() - m.state().cratesLeft(lot.index());
            for (int[] c : m.layout().crates(lot)) {
                total++;
                var expected = lot.type() == LotType.DEPOT ? ModBlocks.AMMO_CRATE.get() : ModBlocks.FOOD_CRATE.get();
                if (!level.getBlockState(new BlockPos(c[0], CityBuilder.FLOOR_Y, c[1])).is(expected)) missing++;
            }
        }
        check(src, total > 0 && missing == smashed, "crates_generated", missing + " of " + total + " crates missing, " + smashed + " smashed by zombies");
        // v0.3 houses: furniture, stairs, chests, residents.
        List<BlockPos> containers = Furnisher.chestPositions(m.layout());
        // Civilians (and zombie players) empty chests from the moment the match begins, so only check each container
        // is there; the loot_rolls_* checks below prove each table yields items.
        int unplaced = 0;
        for (BlockPos cp : containers) {
            if (!(level.getBlockEntity(cp) instanceof RandomizableContainerBlockEntity)) unplaced++;
        }
        check(src, containers.size() >= 75, "chest_count", containers.size() + " lootable containers");
        int bedrooms = 0, withAntidote = 0;
        for (Lot l : m.layout().lots()) {
            if (l.type() != LotType.HOUSE || HousePlan.chestSpots(l).size() < 2) continue;
            bedrooms++;
            if (level.getBlockEntity(Furnisher.at(l, HousePlan.chestSpots(l).get(1))) instanceof RandomizableContainerBlockEntity c
                    && c.countItem(com.zombietakeover.registry.ModItems.ANTIDOTE.get()) > 0) withAntidote++;
        }
        int wanted = Math.min(Config.ANTIDOTES_PER_CITY.get(), bedrooms);
        check(src, withAntidote >= wanted, "antidotes_placed", withAntidote + " of " + bedrooms + " bedroom chests hold an antidote, wanted at least " + wanted);
        check(src, unplaced == 0, "loot_chests_placed", unplaced + " of " + containers.size() + " containers missing");
        List<Lot> houses = m.layout().lots().stream().filter(l -> l.type() == LotType.HOUSE).toList();
        long noChest = houses.stream().filter(l -> !level.getBlockState(Furnisher.at(l, HousePlan.chestSpots(l).get(0))).is(Blocks.CHEST)).count();
        check(src, noChest == 0, "every_house_has_chest", noChest + " houses without a kitchen chest");
        List<Lot> twoStorey = houses.stream().filter(HousePlan::twoStorey).toList();
        long noStairs = twoStorey.stream().filter(l -> !level.getBlockState(Furnisher.at(l, HousePlan.stairSteps(l).get(0))).is(Blocks.OAK_STAIRS)).count();
        int noLadder = 0;
        String ladderWhy = "";
        for (Lot l : m.layout().lots()) {
            if (l.type() != LotType.HOUSE) continue;
            int[] c = HousePlan.roofLadder();
            for (int dy = 0; dy <= HousePlan.roof(l); dy++) {
                int[] w = l.toWorld(c[0], c[1]);
                BlockPos lp = new BlockPos(w[0], CityBuilder.FLOOR_Y + dy, w[1]);
                var st = level.getBlockState(lp);
                if (!st.is(Blocks.LADDER) || !st.canSurvive(level, lp)) {
                    noLadder++;
                    if (ladderWhy.isEmpty()) ladderWhy = " first gap: lot " + l.index() + " dy " + dy + " is " + st;
                    break;
                }
            }
        }
        check(src, noLadder == 0, "roof_ladders", noLadder + " houses without a ladder to the roof;" + ladderWhy);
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
        // Roll each table straight from the registry: the chests in the world may already have been looted.
        var tables = List.of(Furnisher.KITCHEN, Furnisher.BEDROOM, Furnisher.ARMORY, Furnisher.MARKET);
        String[] names = {"kitchen", "bedroom", "guard_post", "market"};
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        for (int i = 0; i < tables.size(); i++) {
            var table = level.getServer().reloadableRegistries().getLootTable(tables.get(i));
            int empty = 0;
            for (int roll = 0; roll < 5; roll++) if (table.getRandomItems(params).isEmpty()) empty++;
            check(src, table != net.minecraft.world.level.storage.loot.LootTable.EMPTY && empty == 0, "loot_rolls_" + names[i],
                    empty + " of 5 rolls of chests/" + names[i] + " came up empty");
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
        // The match is live: keep roaming zombies from blocking the search or infecting the looter mid-test.
        looter.setInvulnerable(true);
        level.getEntitiesOfClass(ZombieFollower.class, new net.minecraft.world.phys.AABB(armingChest).inflate(32)).forEach(ZombieFollower::discard);
        level.addFreshEntity(looter);
        arenaLooter = looter.getUUID();

        // An armed fighter keeps gathering: it puts on the armour in a chest and swaps a stone sword for an iron one.
        Lot home2 = m.layout().lots().stream().filter(l -> l.type() == LotType.HOUSE).skip(5).findFirst().orElseThrow();
        gearChest = Furnisher.at(home2, HousePlan.chestSpots(home2).get(0));
        if (level.getBlockEntity(gearChest) instanceof RandomizableContainerBlockEntity c) {
            c.setLootTable(null, 0);
            c.clearContent();
            c.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE));
            c.setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET));
            c.setItem(2, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
        }
        Civilian gatherer = ModEntities.CIVILIAN.get().create(level);
        gatherer.moveTo(gearChest.getX() + 1.5, gearChest.getY(), gearChest.getZ() + 0.5, 0, 0);
        gatherer.arm(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_SWORD), 0);
        gatherer.setLootChance(1);
        gatherer.setInvulnerable(true);
        level.getEntitiesOfClass(ZombieFollower.class, new net.minecraft.world.phys.AABB(gearChest).inflate(32)).forEach(ZombieFollower::discard);
        level.addFreshEntity(gatherer);
        arenaGatherer = gatherer.getUUID();
        toughnessTest(src, level);
        gunTest(src, level, m);
        wallsTest(src, level, m);
        creativeTest(src, level, m);
        arsenalTest(src, level, m);
        wreckerSetup(level, m);
        crateHitsTest(src, level, m);
        herdTest(src, level);
        antidoteTest(src, level, m);
        turretTest(src, level, m);
        Lot plaza3 = m.layout().lots().stream().filter(l -> l.type() == LotType.PLAZA).skip(2).findFirst().orElseThrow();
        Civilian fighter = ModEntities.CIVILIAN.get().create(level);
        fighter.moveTo(plaza3.minX() + 3.5, y, plaza3.minZ() + 3.5, 0, 0);
        fighter.arm(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD), 0);
        arenaArmed = fighter.getUUID();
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
        // It may since have found a gun or bow and kept the sword as its backup.
        boolean someoneHasIt = level.getEntity(arenaLooter) instanceof Civilian looter
                && (looter.getMainHandItem().is(net.minecraft.world.item.Items.IRON_SWORD)
                    || looter.getOffhandItem().is(net.minecraft.world.item.Items.IRON_SWORD));
        check(src, swordTaken && someoneHasIt, "civilian_arms_from_chest", "sword taken=" + swordTaken + ", held by the looter=" + someoneHasIt + "; " + looterState(level));
        var laserTarget = level.getEntity(arenaLaserTarget);
        check(src, laserTarget == null || (laserTarget instanceof ZombieFollower lt && lt.getHealth() < lt.getMaxHealth()),
                "civilian_fires_laser", "zombie next to a laser civilian " + (laserTarget instanceof ZombieFollower lt ? lt.getHealth() + "/" + lt.getMaxHealth() : "gone"));
        var flameTarget = level.getEntity(arenaFlameTarget);
        check(src, flameTarget == null || (flameTarget instanceof ZombieFollower ft && (ft.getHealth() < ft.getMaxHealth() || ft.isOnFire())),
                "civilian_uses_flamethrower", "zombie near a flamethrower civilian " + (flameTarget instanceof ZombieFollower ft ? ft.getHealth() + "/" + ft.getMaxHealth() : "gone")
                        + "; civilian " + (level.getEntity(arenaFlamer) instanceof Civilian fc ? fc.blockPosition().toShortString() + " weapon=" + fc.weapon()
                        + " target=" + fc.getTarget() + " goals=" + fc.goalSelector.getAvailableGoals().stream().filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).toList() : "gone"));
        MatchManager wm = MatchManager.get(level);
        boolean crateGone = wreckCrate != null && !(level.getBlockState(wreckCrate).getBlock() instanceof com.zombietakeover.block.SupplyCrateBlock);
        int cratesNow = wm == null ? -1 : wm.state().cratesLeft(wreckLot);
        // Other wreckers may join in, so at least one crate fewer.
        check(src, crateGone && cratesNow >= 0 && cratesNow <= wreckCratesBefore - 1, "zombie_smashes_crate",
                "crate at " + (wreckCrate == null ? "?" : wreckCrate.toShortString()) + " gone=" + crateGone + ", market crates " + wreckCratesBefore + " -> " + cratesNow
                        + "; wrecker " + (level.getEntity(arenaWrecker) instanceof ZombieFollower w ? w.blockPosition().toShortString() + " target=" + w.getTarget() : "gone"));
        var healer = level.getEntity(arenaHealer);
        check(src, healer instanceof Civilian h && h.isAlive() && h.getHealth() > 4f, "civilian_recovers",
                "hurt civilian at " + (healer instanceof Civilian h ? h.getHealth() : "(gone)") + " health, started at 4");
        String gear = "gatherer gone";
        boolean geared = false;
        if (level.getEntity(arenaGatherer) instanceof Civilian g) {
            var head = g.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
            var chest = g.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
            boolean upgraded = !g.getMainHandItem().is(net.minecraft.world.item.Items.STONE_SWORD)
                    && !g.getOffhandItem().is(net.minecraft.world.item.Items.STONE_SWORD) && g.armed();
            geared = !head.isEmpty() && !chest.isEmpty() && upgraded;
            gear = "head=" + head + " chest=" + chest + " main=" + g.getMainHandItem() + " off=" + g.getOffhandItem()
                    + " searched=" + g.searched(gearChest.asLong());
        }
        check(src, geared, "civilian_gathers_gear", gear);
        var fightTarget = level.getEntity(arenaFightTarget);
        boolean fought = fightTarget == null || !fightTarget.isAlive()
                || ((ZombieFollower) fightTarget).getHealth() < ((ZombieFollower) fightTarget).getMaxHealth();
        check(src, arenaFightTarget != null && fought, "armed_civilian_fights", "zombie next to an armed civilian untouched");
        var stray = level.getEntity(arenaStray);
        double strayD = stray == null ? -1 : Math.hypot(stray.getX() - herdCentre[0], stray.getZ() - herdCentre[1]);
        check(src, stray != null && stray.isAlive() && strayD <= 10, "zombie_joins_herd", "stray zombie " + String.format("%.1f", strayD) + " blocks from the herd");
        var widow = level.getEntity(arenaWidow);
        check(src, widow instanceof ZombieFollower w && w.getTarget() == null, "stale_target_dropped",
                "zombie still targets " + (widow instanceof ZombieFollower w ? w.getTarget() : "(missing zombie)"));
        // Only the fighting share of civilians ever picks up a weapon; the arena civilians were handed theirs.
        long nonFighters = 0, armedNonFighters = 0;
        for (Civilian c : level.getEntities(ModEntities.CIVILIAN.get(), Civilian::isAlive)) {
            if (c.getUUID().equals(arenaArmed) || c.getUUID().equals(arenaGunner) || c.getUUID().equals(arenaFlamer) || c.fighter()) continue;
            nonFighters++;
            if (c.armed()) armedNonFighters++;
        }
        check(src, nonFighters > 0 && armedNonFighters == 0, "non_fighters_stay_unarmed",
                armedNonFighters + " of " + nonFighters + " non-fighting civilians are armed");
        MatchManager tm = MatchManager.get(level);
        var dartedNow = level.getEntity(arenaDarted);
        boolean personThere = !level.getEntitiesOfClass(Civilian.class,
                new net.minecraft.world.phys.AABB(40 + 7.5, CityBuilder.FLOOR_Y + 60, 40 + 1.5, 40 + 7.5, CityBuilder.FLOOR_Y + 60, 40 + 1.5).inflate(1.5)).isEmpty();
        check(src, tm != null && dartedNow == null && personThere && tm.stats().cures() == curesBeforeDart + 2, "dart_cures_zombie",
                "zombie still there=" + (dartedNow != null) + " civilian there=" + personThere
                        + " cures " + curesBeforeDart + "->" + (tm == null ? "?" : tm.stats().cures()));
        if (tm != null) smashTurret(src, level, tm);
        LOG.info("SELFTEST_AI DONE");
        return 1;
    }
}
