package com.zombietakeover.match;

import com.zombietakeover.Config;
import com.zombietakeover.city.Underground;
import com.zombietakeover.entity.AntidoteTurret;
import com.zombietakeover.entity.Civilian;
import com.zombietakeover.entity.Guard;
import com.zombietakeover.entity.ZombieFollower;
import com.zombietakeover.registry.ModEntities;
import com.zombietakeover.world.UndergroundBuilder;
import net.neoforged.neoforge.network.PacketDistributor;
import com.zombietakeover.net.OpenTeamChoicePayload;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import org.jetbrains.annotations.Nullable;

/**
 * Level 2, after every Level 1: the survivors regroup in a bunker under a house and can arm up in a warehouse across
 * the city, while the zombies roam the streets above. Players come back on the side that lost Level 1, and that side
 * has to wipe out the other before the timer ends; otherwise Level 1's winners win again. Owned by the
 * {@link MatchManager}.
 */
public final class Level2 {
    /** The "city has fallen" screen, while players pick their side; the Level 2 clock starts after it. */
    public static final int CHANGEOVER_TICKS = 400;
    /** With no human player left, survivors still underground arm up and come out after this long. */
    public static final int AI_RELEASE_TICKS = 2 * 60 * 20;
    /** A follower this close to a leader on the other level (surface vs underground) is moved beside them. */
    public static final double FOLLOW_ACROSS = 32.0;
    public static final net.minecraft.resources.ResourceLocation SPEED_ID = com.zombietakeover.ZombieTakeover.id("level2_speed");
    public static final net.minecraft.resources.ResourceLocation RANGE_ID = com.zombietakeover.ZombieTakeover.id("level2_range");
    private static final String FED = "zombietakeover_fed";
    private static final String PANG = "zombietakeover_pang";
    private static final String ARMED = "zombietakeover_l2_armed";
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    private final MatchManager match;
    private final Set<UUID> out = new HashSet<>();
    private final java.util.Map<UUID, Team> picks = new java.util.HashMap<>();
    private int changeover;
    private boolean built = true;
    private boolean moved = true;
    private int survivors;
    private @Nullable Underground plan;
    private @Nullable UndergroundBuilder.Job job;
    private long buildStart;

    Level2(MatchManager match) {
        this.match = match;
    }

    public Underground underground() {
        if (plan == null) plan = Underground.plan(match.layout(), match.seed());
        return plan;
    }

    /** Players can still pick their Level 2 side: until everyone is moved underground or onto the streets. */
    public boolean acceptingPicks() { return changingOver() && !moved; }

    /** The side {@code p} starts Level 2 on: their pick, or the side that lost Level 1. */
    public Team startingSide(ServerPlayer p) {
        return Level2Picks.sideFor(picks.get(p.getUUID()), match.state().level2PlayerTeam());
    }

    /** Players can't be hurt during the change-over, while the pick-a-side screen is up. */
    public boolean shieldsPlayers() { return changingOver(); }

    /** A player on a side picks where they'll be in Level 2. */
    public void pick(ServerPlayer p, Team team) {
        if (!acceptingPicks() || team == Team.NONE) return;
        picks.put(p.getUUID(), team);
        p.sendSystemMessage(Component.translatable(team == Team.ZOMBIE ? "message.zombietakeover.level2_pick_zombie" : "message.zombietakeover.level2_pick_human")
                .withStyle(team == Team.ZOMBIE ? ChatFormatting.DARK_GREEN : ChatFormatting.AQUA));
    }

    public boolean changingOver() { return changeover > 0 || !built || !moved; }

    public boolean built() { return built; }

    public boolean moved() { return moved; }

    public int changeoverTicksLeft() { return changeover; }

    public boolean isOut(UUID id) { return out.contains(id); }

    public Set<UUID> out() { return Collections.unmodifiableSet(out); }

    /** Level 1 is over: players pick their Level 2 side while the survivors retreat underground. */
    void begin() {
        ServerLevel level = match.level();
        match.state().startLevel2(Config.LEVEL2_MINUTES.get() * 60 * 20);
        Team comeback = match.state().level2PlayerTeam();
        out.clear();
        picks.clear();
        int onSides = 0;
        for (ServerPlayer p : level.players()) {
            if (match.stats().team(p.getUUID()) == Team.NONE) continue;
            onSides++;
            PacketDistributor.sendToPlayer(p, new OpenTeamChoicePayload(true));
        }
        // Room in the bunker for every player, whichever side they pick.
        survivors = onSides + Config.LEVEL2_SURVIVORS.get();
        changeover = CHANGEOVER_TICKS;
        built = false;
        moved = false;
        job = null;
        for (AntidoteTurret t : level.getEntities(ModEntities.ANTIDOTE_TURRET.get(), Mob::isAlive)) t.discard();

        boolean humansBack = comeback == Team.HUMAN;
        Component title = Component.translatable(humansBack ? "title.zombietakeover.city_fallen" : "title.zombietakeover.zombies_regroup")
                .withStyle(humansBack ? ChatFormatting.DARK_RED : ChatFormatting.DARK_GREEN, ChatFormatting.BOLD);
        Component sub = Component.translatable(humansBack ? "title.zombietakeover.retreat" : "title.zombietakeover.hunt");
        for (ServerPlayer p : level.players()) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(10, CHANGEOVER_TICKS - 30, 20));
            p.connection.send(new ClientboundSetTitleTextPacket(title));
            p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
        }
        match.broadcastMessage(Component.translatable("message.zombietakeover.level2_pick", CHANGEOVER_TICKS / 20).withStyle(ChatFormatting.GOLD));
        LOG.info("LEVEL2 START level1Winner={} comeback={} survivors={} playersOnSides={} zombies={}",
                match.state().level1Winner(), comeback, survivors, onSides, match.zombies());
        match.setDirty();
    }

    /** A player changes sides for Level 2: zombies carry nothing, people start with the usual kit. */
    public void switchSides(ServerPlayer p, Team to) {
        match.stats().setTeam(p.getUUID(), to);
        if (to == Team.ZOMBIE) p.getInventory().clearContent();
        match.preparePlayer(p, to, false);
        if (to == Team.HUMAN) match.giveStarterKit(p);
        p.sendSystemMessage(Component.translatable(to == Team.ZOMBIE ? "message.zombietakeover.now_zombie" : "message.zombietakeover.now_human")
                .withStyle(to == Team.ZOMBIE ? ChatFormatting.DARK_GREEN : ChatFormatting.AQUA));
    }

    /** A new match in the same world: back to "Level 2 hasn't happened". */
    void reset() {
        out.clear();
        picks.clear();
        changeover = 0;
        built = true;
        moved = true;
        survivors = 0;
        job = null;
    }

    /** One tick of the change-over: count down the pick, carve a slice of the underground, then move everyone. */
    void tickChangeover() {
        ServerLevel level = match.level();
        if (changeover > 0) {
            changeover--;
            if (changeover % 20 == 0) match.setDirty();
        }
        if (!built) {
            if (job == null) {
                job = new UndergroundBuilder.Job(underground(), survivors);
                buildStart = System.nanoTime();
            }
            if (job.step(level, UndergroundBuilder.Job.CELLS_PER_TICK)) {
                built = true;
                job = null;
                LOG.info("LEVEL2 BUILT cells={} ms={}", underground().cells().size(), (System.nanoTime() - buildStart) / 1_000_000L);
                match.setDirty();
            }
            return;
        }
        if (!moved && changeover == 0) {
            applyPicks();
            moveEveryone();
            moved = true;
            match.setDirty();
        }
    }

    /** Everyone on a side starts Level 2 where they picked (or with the comeback side if they didn't). */
    private void applyPicks() {
        for (ServerPlayer p : match.level().players()) {
            Team team = match.stats().team(p.getUUID());
            if (team == Team.NONE) continue;
            Team side = startingSide(p);
            if (side != team) switchSides(p, side);
            p.sendSystemMessage(Component.translatable(Level2Picks.briefing(side, match.state().level2PlayerTeam()), Config.LEVEL2_MINUTES.get())
                    .withStyle(ChatFormatting.GOLD));
        }
        picks.clear();
    }

    private void moveEveryone() {
        ServerLevel level = match.level();
        Random rng = new Random(level.getRandom().nextLong());
        List<BlockPos> beds = bunkerSpots();
        int slot = 0;
        List<int[]> streets = spreadSpots(Math.max(1, level.players().size()), rng);
        int street = 0;
        for (ServerPlayer p : level.players()) {
            if (MatchManager.isZombiePlayer(p)) {
                int[] s = streets.get(street++ % streets.size());
                p.teleportTo(level, s[0] + 0.5, com.zombietakeover.world.CityBuilder.FLOOR_Y, s[1] + 0.5, p.getYRot(), 0);
                p.setHealth(p.getMaxHealth());
                continue;
            }
            if (!MatchManager.isHumanPlayer(p)) continue;
            BlockPos at = beds.get(slot++ % beds.size());
            p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot(), 0);
            p.setHealth(p.getMaxHealth());
            p.getFoodData().setFoodLevel(20);
            p.getFoodData().setSaturation(5f);
        }

        // The best-armed people made it down; the rest were lost in the fall of the city.
        List<Mob> people = new ArrayList<>();
        people.addAll(level.getEntities(ModEntities.GUARD.get(), Mob::isAlive));
        people.addAll(level.getEntities(ModEntities.CIVILIAN.get(), Mob::isAlive));
        Collections.shuffle(people, rng);
        people.sort(Comparator.comparingInt(Level2::rank));
        int keep = Math.min(people.size(), Config.LEVEL2_SURVIVORS.get());
        for (int i = 0; i < people.size(); i++) {
            Mob m = people.get(i);
            if (i >= keep) { m.discard(); continue; }
            BlockPos at = beds.get(slot++ % beds.size());
            m.getNavigation().stop();
            m.setTarget(null);
            m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, rng.nextFloat() * 360f, 0);
            m.setHealth(m.getMaxHealth());
        }
        // Whoever won Level 1, there are always people hiding in the bunker.
        for (int i = keep; i < Config.LEVEL2_SURVIVORS.get(); i++) {
            BlockPos at = beds.get(slot++ % beds.size());
            match.spawnCivilian(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        }

        // About forty zombies stay, spread across the city; the rest wander off.
        List<ZombieFollower> zombies = new ArrayList<>(level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive));
        Collections.shuffle(zombies, rng);
        int keepZ = Math.min(zombies.size(), Config.LEVEL2_ZOMBIES.get());
        List<int[]> spots = spreadSpots(Math.max(keepZ, Config.LEVEL2_ZOMBIES.get()), rng);
        for (int i = 0; i < zombies.size(); i++) {
            ZombieFollower z = zombies.get(i);
            if (i >= keepZ) { z.discard(); continue; }
            int[] s = spots.get(i % spots.size());
            z.getNavigation().stop();
            z.setTarget(null);
            z.moveTo(s[0] + 0.5, com.zombietakeover.world.CityBuilder.FLOOR_Y, s[1] + 0.5, rng.nextFloat() * 360f, 0);
        }
        // ...and always a full pack of zombies, even after the humans cured or killed them all.
        for (int i = keepZ; i < Config.LEVEL2_ZOMBIES.get(); i++) {
            int[] s = spots.get(i % spots.size());
            ZombieFollower z = ModEntities.ZOMBIE_FOLLOWER.get().create(level);
            if (z == null) continue;
            z.moveTo(s[0] + 0.5, com.zombietakeover.world.CityBuilder.FLOOR_Y, s[1] + 0.5, rng.nextFloat() * 360f, 0);
            level.addFreshEntity(z);
        }
        match.recount();
        LOG.info("LEVEL2 MOVED people={} zombies={} humans={}", Math.max(keep, Config.LEVEL2_SURVIVORS.get()),
                Math.max(keepZ, Config.LEVEL2_ZOMBIES.get()), match.humans());
    }

    /** Guards first, then armed civilians, then fighters, then everyone else. */
    private static int rank(Mob m) {
        if (m instanceof Guard) return 0;
        if (m instanceof Civilian c) return c.armed() ? 1 : c.fighter() ? 2 : 3;
        return 4;
    }

    /** Free floor cells in the bunker, nearest the middle first. */
    private List<BlockPos> bunkerSpots() {
        ServerLevel level = match.level();
        int[] c = underground().bunkerSpawn();
        List<BlockPos> spots = new ArrayList<>();
        for (int r = 0; r <= 6 && spots.size() < 60; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    BlockPos p = new BlockPos(c[0] + dx, c[1], c[2] + dz);
                    if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir() && level.getBlockState(p.below()).isSolid()) {
                        spots.add(p);
                    }
                }
            }
        }
        if (spots.isEmpty()) spots.add(new BlockPos(c[0], c[1], c[2]));
        return spots;
    }

    /** Road spots across the city, kept apart from each other and away from the bunker. */
    private List<int[]> spreadSpots(int n, Random rng) {
        List<int[]> all = new ArrayList<>(match.layout().spawnSpots());
        Collections.shuffle(all, rng);
        int[] b = underground().bunkerSpawn();
        List<int[]> picked = new ArrayList<>();
        for (int gap = 24; gap >= 0 && picked.size() < n; gap -= 8) {
            for (int[] s : all) {
                if (picked.size() >= n) break;
                if (Math.hypot(s[0] - b[0], s[1] - b[2]) < 40) continue;
                boolean ok = true;
                for (int[] q : picked) if (Math.hypot(s[0] - q[0], s[1] - q[1]) < gap) { ok = false; break; }
                if (ok && !picked.contains(s)) picked.add(s);
            }
        }
        if (picked.isEmpty()) picked.add(all.get(0));
        return picked;
    }

    // ------------------------------------------------------------------ during Level 2

    /** Once a second during Level 2: hungry zombies, survivors following, arming and the AI release. */
    void tick() {
        ServerLevel level = match.level();
        long now = level.getGameTime();
        if (now % 20 != 0) return;
        for (ZombieFollower z : level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive)) hunger(z, now);
        for (ServerPlayer p : level.players()) {
            if (MatchManager.isZombiePlayer(p)) modifier(p, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, SPEED_ID, 0.3);
        }
        boolean anyHumanPlayer = false;
        for (ServerPlayer p : level.players()) anyHumanPlayer |= MatchManager.isHumanPlayer(p);
        boolean release = !anyHumanPlayer && match.state().elapsedTicks() >= AI_RELEASE_TICKS;
        int[] w = underground().warehouseCentre();
        List<Mob> people = new ArrayList<>();
        people.addAll(level.getEntities(ModEntities.GUARD.get(), Mob::isAlive));
        people.addAll(level.getEntities(ModEntities.CIVILIAN.get(), Mob::isAlive));
        Random rng = new Random(now);
        for (Mob m : people) {
            boolean below = underground(m.getY());
            if (below && Math.abs(m.getX() - w[0]) <= 16 && Math.abs(m.getZ() - w[2]) <= 16) armFromWarehouse(m);
            if (release && below) {
                armFromWarehouse(m);
                List<int[]> exits = underground().exits();
                int[] e = exits.get(rng.nextInt(exits.size()));
                m.getNavigation().stop();
                m.moveTo(e[0] + 0.5, com.zombietakeover.world.CityBuilder.FLOOR_Y, e[2] + 0.5, rng.nextFloat() * 360f, 0);
            }
        }
        for (ServerPlayer p : level.players()) if (MatchManager.isHumanPlayer(p)) bringFollowers(p, rng);
    }

    /**
     * Survivors within {@value #FOLLOW_ACROSS} blocks of {@code leader} but on the other level (surface vs
     * underground) are moved beside them. Returns how many were moved.
     */
    public int bringFollowers(net.minecraft.world.entity.player.Player leader, Random rng) {
        ServerLevel level = match.level();
        boolean leaderBelow = underground(leader.getY());
        net.minecraft.world.phys.AABB near = leader.getBoundingBox().inflate(FOLLOW_ACROSS);
        List<Mob> people = new ArrayList<>();
        people.addAll(level.getEntitiesOfClass(Guard.class, near, Mob::isAlive));
        people.addAll(level.getEntitiesOfClass(Civilian.class, near, Mob::isAlive));
        int moved = 0;
        for (Mob m : people) {
            if (m.distanceTo(leader) > FOLLOW_ACROSS || underground(m.getY()) == leaderBelow) continue;
            besideLeader(m, leader, rng);
            moved++;
        }
        return moved;
    }

    static boolean underground(double y) {
        return Level2Guide.underground(y);
    }

    /** Where {@code p}'s HUD and map point: the warehouse for survivors, the nearest survivor for zombies. */
    public Level2Guide.Guide guideFor(ServerPlayer p) {
        ServerLevel level = match.level();
        List<double[]> people = new ArrayList<>();
        boolean zombie = MatchManager.isZombiePlayer(p);
        if (zombie) {
            for (Mob m : level.getEntities(ModEntities.CIVILIAN.get(), Mob::isAlive)) people.add(new double[]{m.getX(), m.getY(), m.getZ()});
            for (Mob m : level.getEntities(ModEntities.GUARD.get(), Mob::isAlive)) people.add(new double[]{m.getX(), m.getY(), m.getZ()});
            for (ServerPlayer o : level.players()) if (MatchManager.isHumanPlayer(o)) people.add(new double[]{o.getX(), o.getY(), o.getZ()});
        }
        return Level2Guide.forPlayer(zombie, p.getX(), p.getY(), p.getZ(), underground().warehouseCentre(), people, underground().exits());
    }

    /** Followers can't climb the ladders: when their leader goes up or down, they're brought along. */
    private void besideLeader(Mob m, net.minecraft.world.entity.player.Player leader, Random rng) {
        ServerLevel level = match.level();
        BlockPos base = leader.blockPosition();
        for (int tries = 0; tries < 12; tries++) {
            BlockPos p = base.offset(rng.nextInt(5) - 2, 0, rng.nextInt(5) - 2);
            if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir() && level.getBlockState(p.below()).isSolid()) {
                m.getNavigation().stop();
                m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, m.getYRot(), 0);
                return;
            }
        }
        m.getNavigation().stop();
        m.moveTo(leader.getX(), leader.getY(), leader.getZ(), m.getYRot(), 0);
    }

    /** Once per survivor: the best gun from the warehouse, a stack of cells and a set of armour. */
    void armFromWarehouse(Mob m) {
        CompoundTag data = m.getPersistentData();
        if (data.getBoolean(ARMED)) return;
        data.putBoolean(ARMED, true);
        if (m instanceof Civilian c) {
            c.arm(Level2Weapons.forSurvivor(Math.floorMod(m.getUUID().hashCode(), 4)).get(0).copy(), 64);
            c.tryWear(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
            c.tryWear(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE));
            c.tryWear(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_LEGGINGS));
            c.tryWear(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_BOOTS));
        } else {
            for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[]{
                    net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                    net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
                if (!m.getItemBySlot(slot).isEmpty()) continue;
                net.minecraft.world.item.Item piece = switch (slot) {
                    case HEAD -> net.minecraft.world.item.Items.IRON_HELMET;
                    case CHEST -> net.minecraft.world.item.Items.IRON_CHESTPLATE;
                    case LEGS -> net.minecraft.world.item.Items.IRON_LEGGINGS;
                    default -> net.minecraft.world.item.Items.IRON_BOOTS;
                };
                m.setItemSlot(slot, new net.minecraft.world.item.ItemStack(piece));
            }
        }
    }

    public static boolean armedFromWarehouse(Mob m) { return m.getPersistentData().getBoolean(ARMED); }

    /** Faster, keener-nosed and starving: a pang every 15 s without a meal, down to the hunger floor. */
    private void hunger(ZombieFollower z, long now) {
        modifier(z, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, SPEED_ID, 0.3);
        modifier(z, net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE, RANGE_ID, 0.5);
        CompoundTag data = z.getPersistentData();
        if (!data.contains(FED)) data.putLong(FED, now);
        long last = Math.max(data.getLong(FED), data.getLong(PANG));
        if (Hunger.due(now - last)) {
            data.putLong(PANG, now);
            float h = Hunger.drained(z.getHealth());
            if (h < z.getHealth()) z.setHealth(h);
        }
    }

    /** A zombie that infects someone has eaten: the hunger clock starts again. */
    void feed(ZombieFollower z) { feedAt(z, match.level().getGameTime()); }

    /** When {@code z} last ate (game time); the selftest backdates it to check the hunger pangs. */
    public void feedAt(ZombieFollower z, long gameTime) {
        CompoundTag data = z.getPersistentData();
        data.putLong(FED, gameTime);
        data.remove(PANG);
    }

    public static boolean hungry(ZombieFollower z) {
        var s = z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        return s != null && s.getModifier(SPEED_ID) != null;
    }

    private static void modifier(net.minecraft.world.entity.LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr,
                                 net.minecraft.resources.ResourceLocation id, double amount) {
        var inst = e.getAttribute(attr);
        if (inst == null || inst.getModifier(id) != null) return;
        inst.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(id, amount,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    /** A zombie player died while the survivors make their comeback: they're out for the rest of the game. */
    void markOut(ServerPlayer p) {
        out.add(p.getUUID());
        match.setDirty();
    }

    /** An out player comes back (respawn or rejoin): they watch. */
    void spectate(ServerPlayer p) {
        p.setGameMode(GameType.SPECTATOR);
        p.sendSystemMessage(Component.translatable("message.zombietakeover.out").withStyle(ChatFormatting.GRAY));
    }

    void save(CompoundTag tag) {
        tag.putInt("L2Changeover", changeover);
        tag.putBoolean("L2Built", built);
        tag.putBoolean("L2Moved", moved);
        tag.putInt("L2Survivors", survivors);
        CompoundTag pickTag = new CompoundTag();
        picks.forEach((id, t) -> pickTag.putString(id.toString(), t.name()));
        tag.put("L2Picks", pickTag);
        ListTag list = new ListTag();
        for (UUID id : out) list.add(NbtUtils.createUUID(id));
        tag.put("L2Out", list);
    }

    void load(CompoundTag tag) {
        changeover = tag.getInt("L2Changeover");
        // Older saves and Level 1 have nothing to build.
        built = !tag.contains("L2Built") || tag.getBoolean("L2Built");
        moved = !tag.contains("L2Moved") || tag.getBoolean("L2Moved");
        survivors = tag.getInt("L2Survivors");
        CompoundTag pickTag = tag.getCompound("L2Picks");
        for (String k : pickTag.getAllKeys()) {
            try { picks.put(UUID.fromString(k), Team.valueOf(pickTag.getString(k))); } catch (IllegalArgumentException ignored) { }
        }
        for (Tag t : tag.getList("L2Out", Tag.TAG_INT_ARRAY)) out.add(NbtUtils.loadUUID(t));
    }
}
