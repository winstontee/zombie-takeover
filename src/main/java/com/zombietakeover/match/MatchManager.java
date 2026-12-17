package com.zombietakeover.match;

import com.zombietakeover.Config;
import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.city.CityLayout;
import com.zombietakeover.city.HousePlan;
import com.zombietakeover.city.Lot;
import com.zombietakeover.city.LotType;
import com.zombietakeover.entity.AntidoteTurret;
import com.zombietakeover.entity.Civilian;
import com.zombietakeover.entity.Guard;
import com.zombietakeover.entity.Sides;
import com.zombietakeover.entity.ZombieFollower;
import com.zombietakeover.net.BoardEntry;
import com.zombietakeover.net.CityMapPayload;
import com.zombietakeover.net.MatchEndPayload;
import com.zombietakeover.net.MatchSyncPayload;
import com.zombietakeover.net.OpenTeamChoicePayload;
import com.zombietakeover.registry.ModEntities;
import com.zombietakeover.registry.ModItems;
import com.zombietakeover.world.CityBuilder;
import com.zombietakeover.world.CityChunkGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-side match: teams, population, loot, timer, waves, stats and the end of the match. */
public class MatchManager extends SavedData {
    private static final String NAME = "zombietakeover_match";
    private static final ResourceLocation HEALTH_ID = ZombieTakeover.id("zombie_health");
    private static final ResourceLocation ATTACK_ID = ZombieTakeover.id("zombie_attack");
    static final int COUNT_GRACE_TICKS = 100;

    private final ServerLevel level;
    private final long seed;
    private final int markets;
    private final int depots;
    private final CityLayout layout;
    private final MatchState state;
    private final MatchStats stats = new MatchStats();
    private boolean populated;
    private int residentsAtStart;
    private int waveTimer;
    private int waveCount;
    private int zombies;
    private int humans;
    private boolean announcedEnd;
    private final Momentum momentum = new Momentum(Config.TURRET_INFECTIONS_TRIGGER.get(), Config.TURRET_WINDOW_SECONDS.get() * 20,
            Config.TURRET_ONLINE_SECONDS.get() * 20, Config.TURRET_COOLDOWN_SECONDS.get() * 20);
    /** Match time the turret was destroyed at, or -1 while it stands. */
    private int turretDestroyedAt = -1;
    private @Nullable UUID turretId;
    private int turretActivations;
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    /** Set by {@code /zombietakeover sim}: log how the civilians are kitted out every two minutes. */
    public static boolean logGear;
    /** Ticks since this manager was created or loaded; counts are unreliable until entities finish loading. */
    private int ticksSinceLoad;
    final Level2 level2 = new Level2(this);

    private MatchManager(ServerLevel level, int markets, int depots) {
        this.level = level;
        this.seed = CityChunkGenerator.citySeed(level.getChunkSource().randomState());
        this.markets = markets;
        this.depots = depots;
        this.layout = CityLayout.generate(seed, markets, depots);
        this.state = MatchState.create(layout, Config.TIMER_MINUTES.get() * 60 * 20);
    }

    // ================================================================ lookup

    public static boolean isCityWorld(@Nullable Level level) {
        return level instanceof ServerLevel sl && sl.dimension() == Level.OVERWORLD
                && sl.getChunkSource().getGenerator() instanceof CityChunkGenerator;
    }

    /** The match for this level's server, or null if the overworld isn't a Zombie City. */
    public static @Nullable MatchManager get(@Nullable Level level) {
        if (!(level instanceof ServerLevel sl)) return null;
        ServerLevel ow = sl.getServer().overworld();
        if (!isCityWorld(ow)) return null;
        return ow.getDataStorage().computeIfAbsent(new SavedData.Factory<>(
                () -> new MatchManager(ow, Config.MARKETS.get(), Config.DEPOTS.get()),
                (tag, reg) -> load(ow, tag)), NAME);
    }

    private static Team runningTeam(Player p) {
        if (p.isSpectator() || p.isCreative() || !p.isAlive()) return Team.NONE;
        MatchManager m = get(p.level());
        if (m == null || !m.state.started() || m.state.finished()) return Team.NONE;
        return m.stats.team(p.getUUID());
    }

    /** A Level 2 game is running (including its change-over). */
    public static boolean isLevel2(@Nullable Level level) {
        MatchManager m = get(level);
        return m != null && m.state.started() && !m.state.finished() && m.state.level() == 2;
    }

    public static boolean isZombiePlayer(Player p) { return runningTeam(p) == Team.ZOMBIE; }

    public static boolean isHumanPlayer(Player p) { return runningTeam(p) == Team.HUMAN; }

    /** True while guards hold fire on zombie players (the opening head start). */
    public static boolean shielded(Player p) {
        MatchManager m = get(p.level());
        return m != null && m.state.inHeadStart();
    }

    public MatchState state() { return state; }

    public MatchStats stats() { return stats; }

    public CityLayout layout() { return layout; }

    public long seed() { return seed; }

    public ServerLevel level() { return level; }

    public Level2 level2() { return level2; }

    /** Selftest: Level 1's clock runs out with the zombies ahead, which starts Level 2. */
    public void forceTimeUpForTest() { forceTimeUpForTest(MatchState.Result.ZOMBIES); }

    /** Selftest: Level 1's clock runs out with {@code winner} ahead, which starts Level 2. */
    public void forceTimeUpForTest(MatchState.Result winner) {
        state.restore(true, 0, state.totalTicks(), winner, new HashMap<>(state.cratesLeftView()), 1, true);
        announcedEnd = false;
        end();
    }

    /** Selftest: jump the Level 2 clock to {@code elapsed} ticks in. */
    public void setLevel2ElapsedForTest(int elapsed) {
        int total = state.totalTicks();
        state.restore(true, Math.max(1, total - elapsed), total, MatchState.Result.NONE, new HashMap<>(state.cratesLeftView()), 2, false);
        setDirty();
    }

    private @Nullable List<BlockPos> containers;

    /** Every lootable container in the city (chests and kitchen barrels). */
    public List<BlockPos> containers() {
        if (containers == null) containers = Furnisher.chestPositions(layout);
        return containers;
    }

    public int zombies() { return zombies; }

    public int humans() { return humans; }

    public boolean populated() { return populated; }

    /** How many starting civilians were placed inside houses (not saved; selftest only). */
    public int residentsAtStart() { return residentsAtStart; }

    public Team team(Player p) { return stats.team(p.getUUID()); }

    // ================================================================ antidote turret

    public Momentum.Phase turretPhase() { return momentum.phase(); }

    public int turretSecondsLeft() { return (momentum.phaseTicksLeft(state.elapsedTicks()) + 19) / 20; }

    public int turretDestroyedAt() { return turretDestroyedAt; }

    public static boolean turretOnline(Level level) {
        MatchManager m = get(level);
        return m != null && m.state.started() && !m.state.finished() && m.momentum.phase() == Momentum.Phase.ONLINE;
    }

    public Momentum momentum() { return momentum; }

    /** An infection anywhere builds the zombies' momentum toward switching the turret on. */
    public void recordInfection() {
        momentum.recordInfection(state.elapsedTicks());
    }

    private void updateTurret() {
        Momentum.Phase before = momentum.phase();
        Momentum.Phase now = momentum.update(state.elapsedTicks());
        if (now == before) return;
        if (now == Momentum.Phase.ONLINE) {
            turretActivations++;
            broadcast(Component.translatable("message.zombietakeover.turret_online", Config.TURRET_ONLINE_SECONDS.get()).withStyle(ChatFormatting.AQUA));
        } else if (now == Momentum.Phase.COOLDOWN) {
            broadcast(Component.translatable("message.zombietakeover.turret_cooldown", Config.TURRET_COOLDOWN_SECONDS.get()).withStyle(ChatFormatting.GRAY));
        }
        sync();
        setDirty();
    }

    /** Spawns the turret at the centre of the plaza; also restores one missing from an older or broken save. */
    public void spawnTurret() {
        AntidoteTurret t = ModEntities.ANTIDOTE_TURRET.get().create(level);
        if (t == null) return;
        t.moveTo(0.5, CityBuilder.FLOOR_Y, 0.5, 180f, 0);
        t.setUp(Config.TURRET_HEALTH.get());
        level.addFreshEntity(t);
        turretId = t.getUUID();
        setDirty();
    }

    /**
     * Exactly one turret while it hasn't been destroyed: spawn one if it's missing (an older save, or it never
     * loaded), and if the saved one turns up late next to a replacement, keep the one we know.
     */
    private void keepOneTurret() {
        List<AntidoteTurret> turrets = new ArrayList<>(level.getEntities(ModEntities.ANTIDOTE_TURRET.get(), Mob::isAlive));
        if (turrets.isEmpty()) {
            spawnTurret();
            return;
        }
        AntidoteTurret keep = turrets.stream().filter(t -> t.getUUID().equals(turretId)).findFirst().orElse(turrets.get(0));
        for (AntidoteTurret t : turrets) if (t != keep) t.discard();
        if (!keep.getUUID().equals(turretId)) {
            turretId = keep.getUUID();
            setDirty();
        }
    }

    public int turretCount() {
        return level.getEntities(ModEntities.ANTIDOTE_TURRET.get(), Mob::isAlive).size();
    }

    public void onTurretDestroyed() {
        if (momentum.phase() == Momentum.Phase.DESTROYED) return;
        momentum.destroy();
        turretDestroyedAt = state.elapsedTicks();
        broadcast(Component.translatable("message.zombietakeover.turret_destroyed").withStyle(ChatFormatting.DARK_RED));
        sync();
        setDirty();
    }

    private void logGear() {
        int civ = 0, fighters = 0, armed = 0, armoured = 0, full = 0, gatherers = 0;
        for (Civilian c : level.getEntities(ModEntities.CIVILIAN.get(), Civilian::isAlive)) {
            civ++;
            if (c.fighter()) fighters++;
            if (c.armed()) armed++;
            int pieces = 0;
            for (net.minecraft.world.entity.EquipmentSlot s : new net.minecraft.world.entity.EquipmentSlot[]{
                    net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                    net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
                if (!c.getItemBySlot(s).isEmpty()) pieces++;
            }
            if (pieces > 0) armoured++;
            if (pieces == 4) full++;
            if (c.wantsGear()) gatherers++;
        }
        LOG.info("GEAR t={} civilians={} fighters={} armed={} armoured={} fullArmour={} stillGathering={} zombies={}",
                state.elapsedTicks() / 20, civ, fighters, armed, armoured, full, gatherers, zombies);
    }

    /** A dart turned a zombie mob back into a person. */
    public void onDartCure() {
        stats.countCure();
        recount();
        setDirty();
    }

    // ================================================================ ticking

    public void tick(MinecraftServer server) {
        ticksSinceLoad++;
        if (level.getGameTime() % 100 == 0) remindUnpicked();
        if (level.getGameTime() % 20 == 0) holdPickersInPlace();
        if (!state.started()) return;
        if (state.finished()) {
            if (!server.tickRateManager().isFrozen()) server.tickRateManager().setFrozen(true);
            if (level.getGameTime() % 20 == 0) sync();
            return;
        }
        if (level.getGameTime() % 20 == 0) {
            keepInside();
            recount();
            if (!(state.level() == 2 && level2.changingOver())) frenzy();
            for (ServerPlayer p : level.players()) if (isZombiePlayer(p)) p.getFoodData().setFoodLevel(20);
            sync();
            setDirty();
        }
        if (state.level() == 2) {
            // The clock waits while the city falls and everyone is moved underground.
            if (level2.changingOver()) { level2.tickChangeover(); return; }
            level2.tick();
            if (state.tick(zombies, humans, ticksSinceLoad > COUNT_GRACE_TICKS) != MatchState.Result.NONE) end();
            return;
        }
        updateTurret();
        if (logGear && state.elapsedTicks() % 2400 == 0) logGear();
        if (ticksSinceLoad > COUNT_GRACE_TICKS && level.getGameTime() % 100 == 0 && momentum.phase() != Momentum.Phase.DESTROYED) {
            keepOneTurret();
        }
        waveTimer++;
        if (waveTimer >= Config.WAVE_INTERVAL_SECONDS.get() * 20) {
            waveTimer = 0;
            spawnWave();
        }
        if (state.tick(zombies, humans, ticksSinceLoad > COUNT_GRACE_TICKS) != MatchState.Result.NONE) end();
    }

    public static final ResourceLocation FRENZY_SPEED_ID = com.zombietakeover.ZombieTakeover.id("frenzy_speed");
    public static final ResourceLocation FRENZY_RANGE_ID = com.zombietakeover.ZombieTakeover.id("frenzy_range");

    /**
     * {@code /zombietakeover newmatch} or the end-screen button: anyone once the match is over, operators at any
     * time. Returns true if the new match was set up.
     */
    public boolean requestNewMatch(boolean operator, @Nullable ServerPlayer asker) {
        if (!NewMatch.allowed(state.started(), state.finished(), operator)) {
            if (asker != null) {
                asker.sendSystemMessage(Component.translatable(state.started() ? "message.zombietakeover.new_match_running" : "message.zombietakeover.new_match_none")
                        .withStyle(ChatFormatting.GRAY));
            }
            return false;
        }
        resetForNewMatch();
        return true;
    }

    /**
     * Resets the match in this world for a new game, as if nobody had picked a side yet: mobs, items and
     * projectiles go, crates come back, the city's chests and barrels are emptied (the next start fills them), Level 2's underground is filled back in, scores and sides are cleared and
     * players go back to the pick. Every block players built stays, and so do decorations (frames, paintings,
     * armour stands, carts and boats). The next pick starts the match, which repopulates and refurnishes the city.
     */
    public void resetForNewMatch() {
        boolean undergroundUsed = state.level() == 2;
        for (ServerPlayer p : level.players()) {
            removeZombieStats(p);
            p.removeAllEffects();
            p.clearFire();
            if (!p.isCreative()) p.getInventory().clearContent();
            p.setHealth(p.getMaxHealth());
            p.getFoodData().setFoodLevel(20);
            p.getFoodData().setSaturation(5f);
        }
        List<Entity> gone = new ArrayList<>();
        for (Entity e : level.getAllEntities()) {
            if (e instanceof Player) continue;
            boolean mob = e instanceof LivingEntity && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand);
            if (mob || e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof net.minecraft.world.entity.ExperienceOrb
                    || e instanceof net.minecraft.world.entity.projectile.Projectile) gone.add(e);
        }
        gone.forEach(Entity::discard);
        if (undergroundUsed) restoreUnderground();
        for (Lot lot : layout.lots()) {
            if (!lot.isSupplySite()) continue;
            var crate = lot.type() == LotType.DEPOT ? com.zombietakeover.registry.ModBlocks.AMMO_CRATE.get() : com.zombietakeover.registry.ModBlocks.FOOD_CRATE.get();
            for (int[] c : layout.crates(lot)) level.setBlock(new BlockPos(c[0], CityBuilder.FLOOR_Y, c[1]), crate.defaultBlockState(), 3);
        }
        crateHits.clear();
        for (BlockPos pos : containers()) {
            if (level.getBlockEntity(pos) instanceof net.minecraft.world.Container box) box.clearContent();
        }

        int ticks = Config.TIMER_MINUTES.get() * 60 * 20;
        state.restore(false, ticks, ticks, MatchState.Result.NONE, MatchState.create(layout, ticks).cratesLeftView(), 1, false);
        stats.restore(List.of(), 0, 0, 0);
        momentum.restore(Momentum.Phase.OFFLINE, 0, new long[0]);
        level2.reset();
        populated = false;
        residentsAtStart = 0;
        waveTimer = 0;
        waveCount = 0;
        announcedEnd = false;
        turretDestroyedAt = -1;
        turretId = null;
        turretActivations = 0;
        frenzyAnnouncedLevel = 0;
        ticksSinceLoad = 0;
        level.getServer().tickRateManager().setFrozen(false);

        for (ServerPlayer p : level.players()) {
            stats.join(p.getUUID(), p.getGameProfile().getName());
            if (!p.isCreative()) holdForPick(p);
        }
        broadcast(Component.translatable("message.zombietakeover.new_match").withStyle(ChatFormatting.GOLD));
        LOG.info("NEW MATCH underground restored={}", undergroundUsed);
        recount();
        sync();
        setDirty();
    }

    /** Fills Level 2's bunker, sewers and warehouse back in with what the world generator put there. */
    private void restoreUnderground() {
        int flags = net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE;
        for (Long key : level2.underground().cells().keySet()) {
            BlockPos pos = BlockPos.of(key);
            net.minecraft.world.level.block.state.BlockState want = originalBlock(pos);
            if (level.getBlockState(pos) == want) continue;
            // Empty chests first, or replacing them spills their contents.
            if (level.getBlockEntity(pos) instanceof net.minecraft.world.Container c) c.clearContent();
            level.setBlock(pos, want, flags);
        }
    }

    /** The block the world generator put at {@code pos}: the city's own blocks, or the flat world's layers. */
    public net.minecraft.world.level.block.state.BlockState originalBlock(BlockPos pos) {
        int dy = pos.getY() - CityBuilder.FLOOR_Y;
        if (dy >= -1 && dy <= CityBuilder.MAX_HEIGHT) {
            var city = CityBuilder.blockAt(layout, pos.getX(), dy, pos.getZ());
            if (city != null) return city;
        }
        if (level.getChunkSource().getGenerator() instanceof net.minecraft.world.level.levelgen.FlatLevelSource flat) {
            var layers = flat.settings().getLayers();
            int i = pos.getY() - level.getMinBuildHeight();
            if (i >= 0 && i < layers.size() && layers.get(i) != null) return layers.get(i);
        }
        return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
    }

    /** Selftest: run the once-a-second frenzy check now. */
    public void frenzyForTest() { frenzy(); }

    private int frenzyAnnouncedLevel;

    /**
     * The last {@link Frenzy#THRESHOLD} zombies frenzy: every zombie mob is faster, can track across the whole city
     * and goes for the nearest human on the streets. Ends (modifiers off) if the count climbs back above it.
     */
    private void frenzy() {
        List<? extends ZombieFollower> followers = level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive);
        if (!Frenzy.active(zombies)) {
            for (ZombieFollower z : followers) {
                var speed = z.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null) speed.removeModifier(FRENZY_SPEED_ID);
                var range = z.getAttribute(Attributes.FOLLOW_RANGE);
                if (range != null) range.removeModifier(FRENZY_RANGE_ID);
            }
            return;
        }
        if (frenzyAnnouncedLevel != state.level()) {
            frenzyAnnouncedLevel = state.level();
            broadcast(Component.translatable("message.zombietakeover.frenzy").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }
        List<LivingEntity> prey = new ArrayList<>();
        prey.addAll(level.getEntities(ModEntities.CIVILIAN.get(), Mob::isAlive));
        prey.addAll(level.getEntities(ModEntities.GUARD.get(), Mob::isAlive));
        for (ServerPlayer p : level.players()) if (isHumanPlayer(p)) prey.add(p);
        prey.removeIf(h -> !Frenzy.onStreet(h.getY(), CityBuilder.FLOOR_Y));
        for (ZombieFollower z : followers) {
            var speed = z.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && !speed.hasModifier(FRENZY_SPEED_ID)) {
                speed.addTransientModifier(new AttributeModifier(FRENZY_SPEED_ID, Frenzy.SPEED_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
            var range = z.getAttribute(Attributes.FOLLOW_RANGE);
            if (range != null && !range.hasModifier(FRENZY_RANGE_ID)) {
                range.addTransientModifier(new AttributeModifier(FRENZY_RANGE_ID, Frenzy.FOLLOW_RANGE - range.getBaseValue(), AttributeModifier.Operation.ADD_VALUE));
            }
            LivingEntity t = z.getTarget();
            if (t != null && t.isAlive() && Sides.isHuman(t)) continue;
            LivingEntity nearest = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity h : prey) {
                double d = h.distanceToSqr(z);
                if (d < best) { best = d; nearest = h; }
            }
            if (nearest != null) z.setTarget(nearest);
        }
    }

    /** Selftest: run the once-a-second wall check now. */
    public void keepInsideForTest() { keepInside(); }

    /**
     * Nobody stays outside the walls: any character outside the city (players on a side, people, zombies, cats) is
     * put back on the nearest road inside. Creative and spectator players and the antidote turret are left alone.
     */
    private void keepInside() {
        List<LivingEntity> escaped = new ArrayList<>();
        for (Entity e : level.getAllEntities()) {
            if (!(e instanceof LivingEntity l) || !l.isAlive() || l instanceof com.zombietakeover.entity.AntidoteTurret) continue;
            if (l instanceof Player p && (p.isSpectator() || p.isCreative() || stats.team(p.getUUID()) == Team.NONE)) continue;
            if (!layout.inside(l.getBlockX(), l.getBlockZ())) escaped.add(l);
        }
        for (LivingEntity l : escaped) {
            int[] s = layout.nearestSpot(l.getBlockX(), l.getBlockZ());
            LOG.info("ESCAPED {} {} {} {} {}", net.minecraft.world.entity.EntityType.getKey(l.getType()), l.getName().getString(),
                    l.getBlockX(), l.getBlockY(), l.getBlockZ());
            if (l instanceof Mob mob) mob.getNavigation().stop();
            if (l instanceof ServerPlayer sp) sp.teleportTo(level, s[0] + 0.5, CityBuilder.FLOOR_Y, s[1] + 0.5, sp.getYRot(), sp.getXRot());
            else l.teleportTo(s[0] + 0.5, CityBuilder.FLOOR_Y, s[1] + 0.5);
            l.fallDistance = 0;
        }
    }

    public void recount() {
        int followers = followerCount();
        int zp = 0, hp = 0;
        for (ServerPlayer p : level.players()) {
            if (isZombiePlayer(p)) zp++;
            else if (isHumanPlayer(p)) hp++;
        }
        zombies = followers + zp;
        humans = level.getEntities(ModEntities.CIVILIAN.get(), Mob::isAlive).size()
                + level.getEntities(ModEntities.GUARD.get(), Mob::isAlive).size() + hp;
    }

    public int followerCount() {
        return level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive).size();
    }

    // ================================================================ joining and teams

    public void onPlayerJoin(ServerPlayer p) {
        stats.join(p.getUUID(), p.getGameProfile().getName());
        PacketDistributor.sendToPlayer(p, new CityMapPayload(seed, markets, depots));
        Team team = stats.team(p.getUUID());
        if (level2.isOut(p.getUUID())) {
            level2.spectate(p);
        } else if (team == Team.NONE && !state.finished() && !p.isCreative()) {
            holdForPick(p);
        } else if (team == Team.ZOMBIE) {
            applyZombieStats(p);
        }
        PacketDistributor.sendToPlayer(p, payload(p));
        setDirty();
    }

    /** Spectating above the plaza until they pick a side. */
    private void holdForPick(ServerPlayer p) {
        p.setGameMode(GameType.SPECTATOR);
        p.teleportTo(level, 0.5, CityBuilder.FLOOR_Y + 25, 0.5, p.getYRot(), 30f);
        PacketDistributor.sendToPlayer(p, new OpenTeamChoicePayload(false));
    }

    /** Players still choosing a side can't fly around scouting where everyone is. */
    private void holdPickersInPlace() {
        for (ServerPlayer p : level.players()) {
            if (stats.team(p.getUUID()) != Team.NONE || !p.isSpectator() || state.finished()) continue;
            if (p.distanceToSqr(0.5, CityBuilder.FLOOR_Y + 25, 0.5) > 4) p.teleportTo(level, 0.5, CityBuilder.FLOOR_Y + 25, 0.5, p.getYRot(), 30f);
        }
    }

    private void remindUnpicked() {
        if (state.finished()) return;
        for (ServerPlayer p : level.players()) {
            if (stats.team(p.getUUID()) == Team.NONE && !p.isCreative()) PacketDistributor.sendToPlayer(p, new OpenTeamChoicePayload(false));
        }
    }

    /** A player picks a side. Sides are final for the match. */
    public void chooseTeam(ServerPlayer p, Team team) {
        stats.join(p.getUUID(), p.getGameProfile().getName());
        // At the end of Level 1, players on a side pick where they'll be in Level 2.
        if (state.level() == 2 && !state.finished() && level2.acceptingPicks() && stats.team(p.getUUID()) != Team.NONE) {
            level2.pick(p, team);
            return;
        }
        if (team == Team.NONE || stats.team(p.getUUID()) != Team.NONE || state.finished()) return;
        stats.setTeam(p.getUUID(), team);
        if (!state.started()) start();
        // Nothing comes along from Creative mode.
        if (p.isCreative()) p.getInventory().clearContent();
        preparePlayer(p, team, true);
        if (team == Team.HUMAN) giveStarterKit(p);
        p.sendSystemMessage(Component.translatable(team == Team.ZOMBIE ? "message.zombietakeover.howto_zombie" : "message.zombietakeover.howto_human",
                Config.TIMER_MINUTES.get()).withStyle(ChatFormatting.GRAY));
        recount();
        sync();
        setDirty();
    }

    /**
     * A player leaves their side (if any) to build in Creative mode: on no side, not counted, nobody's target. It
     * doesn't start the match. {@code /zombietakeover side} brings them back.
     */
    public void goCreative(ServerPlayer p) {
        stats.join(p.getUUID(), p.getGameProfile().getName());
        if (stats.team(p.getUUID()) != Team.NONE) {
            stats.setTeam(p.getUUID(), Team.NONE);
            removeZombieStats(p);
        }
        p.setGameMode(GameType.CREATIVE);
        p.sendSystemMessage(Component.translatable("message.zombietakeover.creative").withStyle(ChatFormatting.GRAY));
        recount();
        sync();
        setDirty();
    }

    /** {@code /zombietakeover side}: the pick-a-side screen again, for a player on no side. */
    public void openSidePicker(ServerPlayer p) {
        if (state.level() == 2 && !state.finished() && level2.acceptingPicks() && stats.team(p.getUUID()) != Team.NONE) {
            PacketDistributor.sendToPlayer(p, new OpenTeamChoicePayload(true));
            return;
        }
        if (stats.team(p.getUUID()) != Team.NONE || state.finished()) {
            p.sendSystemMessage(Component.translatable("message.zombietakeover.already_on_side").withStyle(ChatFormatting.GRAY));
            return;
        }
        PacketDistributor.sendToPlayer(p, new OpenTeamChoicePayload(false));
    }

    /** Puts a player into the match on their side: mode, stats and (optionally) spawn point. */
    public void preparePlayer(ServerPlayer p, Team team, boolean teleport) {
        p.setGameMode(GameType.SURVIVAL);
        if (team == Team.ZOMBIE) applyZombieStats(p);
        else removeZombieStats(p);
        if (teleport) teleportSecretly(p, team);
        p.setRespawnPosition(level.dimension(), new BlockPos(0, CityBuilder.FLOOR_Y, 0), 0, true, false);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
    }

    /** A random road spot far from other players and from the other side's mobs. */
    public BlockPos secretSpot(ServerPlayer p, Team team) {
        List<double[]> players = new ArrayList<>(), enemies = new ArrayList<>();
        for (ServerPlayer o : level.players()) {
            if (o != p && !o.isSpectator() && stats.team(o.getUUID()) != Team.NONE) players.add(new double[]{o.getX(), o.getZ()});
        }
        if (team == Team.HUMAN) {
            for (Mob z : level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive)) enemies.add(new double[]{z.getX(), z.getZ()});
        } else {
            for (Mob h : level.getEntities(ModEntities.CIVILIAN.get(), Mob::isAlive)) enemies.add(new double[]{h.getX(), h.getZ()});
            for (Mob h : level.getEntities(ModEntities.GUARD.get(), Mob::isAlive)) enemies.add(new double[]{h.getX(), h.getZ()});
        }
        int[] s = SpawnPicker.pick(layout.spawnSpots(), players, enemies, Config.SPAWN_MIN_PLAYER_DISTANCE.get(), 16,
                new java.util.Random(level.getRandom().nextLong()));
        return new BlockPos(s[0], CityBuilder.FLOOR_Y, s[1]);
    }

    private void teleportSecretly(ServerPlayer p, Team team) {
        BlockPos at = secretSpot(p, team);
        p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360f, 0);
    }

    /**
     * A zombie player drinks an antidote: back on the human side, zombie stats gone, kills kept, and moved to a
     * random spot so their old teammates don't know where they went. Returns true if they were cured.
     */
    public boolean cure(ServerPlayer p) {
        if (!state.started() || state.finished() || !stats.cure(p.getUUID())) return false;
        removeZombieStats(p);
        teleportSecretly(p, Team.HUMAN);
        p.sendSystemMessage(Component.translatable("message.zombietakeover.cured").withStyle(ChatFormatting.AQUA));
        stats.countCure();
        recount();
        sync();
        setDirty();
        return true;
    }

    /** A zombie player rummages a chest: it rolls its loot (if nobody has yet), and only antidotes come out. */
    public void rummage(ServerPlayer p, net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c) {
        c.unpackLootTable(p);
        int found = 0;
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack st = c.getItem(i);
            if (!st.is(ModItems.ANTIDOTE.get())) continue;
            int before = st.getCount();
            ItemStack left = st.copy();
            p.getInventory().add(left);
            found += before - left.getCount();
            c.setItem(i, left);
        }
        c.setChanged();
        p.sendSystemMessage(Component.translatable(found > 0 ? "message.zombietakeover.found_antidote" : "message.zombietakeover.nothing_useful", found)
                .withStyle(found > 0 ? ChatFormatting.AQUA : ChatFormatting.GRAY));
    }

    void giveStarterKit(ServerPlayer p) {
        p.getInventory().add(new ItemStack(Items.STONE_SWORD));
        p.getInventory().add(new ItemStack(Items.BREAD, 3));
    }

    public static void applyZombieStats(Player p) {
        setModifier(p.getAttribute(Attributes.MAX_HEALTH), HEALTH_ID, Config.PLAYER_MAX_HEALTH.get() - 20.0);
        setModifier(p.getAttribute(Attributes.ATTACK_DAMAGE), ATTACK_ID, Config.PLAYER_ATTACK_BONUS.get());
    }

    public static void removeZombieStats(Player p) {
        AttributeInstance h = p.getAttribute(Attributes.MAX_HEALTH), a = p.getAttribute(Attributes.ATTACK_DAMAGE);
        if (h != null) h.removeModifier(HEALTH_ID);
        if (a != null) a.removeModifier(ATTACK_ID);
        AttributeInstance s = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (s != null) s.removeModifier(Level2.SPEED_ID);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    private static void setModifier(@Nullable AttributeInstance attr, ResourceLocation id, double amount) {
        if (attr == null) return;
        attr.addOrReplacePermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
    }

    // ================================================================ start

    public void start() {
        MinecraftServer server = level.getServer();
        GameRules rules = level.getGameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
        rules.getRule(GameRules.RULE_DO_IMMEDIATE_RESPAWN).set(true, server);
        level.setDayTime(6000);
        level.setWeatherParameters(12000, 0, false, false);
        if (level.getDifficulty() == Difficulty.PEACEFUL) server.setDifficulty(Difficulty.NORMAL, true);
        level.setDefaultSpawnPos(new BlockPos(0, CityBuilder.FLOOR_Y, 0), 0);

        loadCity();
        if (!populated) {
            populate();
            Furnisher.furnish(level, layout, level.getRandom());
            spawnTurret();
            populated = true;
        }
        state.start();
        ticksSinceLoad = 0;
        recount();
        setDirty();
    }

    /** Force-loads every chunk of the city so the whole population keeps ticking and counting. */
    private void loadCity() {
        int min = (-layout.half() - 2) >> 4, max = (layout.half() + 1) >> 4;
        for (int cx = min; cx <= max; cx++) {
            for (int cz = min; cz <= max; cz++) {
                level.setChunkForced(cx, cz, true);
                level.getChunk(cx, cz);
            }
        }
    }

    private void populate() {
        RandomSource rng = level.getRandom();
        List<Lot> houses = lotsOf(LotType.HOUSE);
        List<Lot> posts = lotsOf(LotType.GUARD_POST);
        List<Lot> depotLots = lotsOf(LotType.DEPOT);
        // Most people are at home: one per house first, then the rest of the indoor share at random.
        int total = Config.STARTING_CIVILIANS.get();
        int indoors = Math.round(total * 0.6f);
        residentsAtStart = 0;
        for (int i = 0; i < total; i++) {
            Lot lot = i < houses.size() ? houses.get(i) : houses.get(rng.nextInt(houses.size()));
            if (i < indoors) {
                List<int[]> spots = HousePlan.indoorSpots(lot);
                int[] s = spots.get(rng.nextInt(spots.size()));
                int[] w = lot.toWorld(s[0], s[2]);
                spawnCivilian(w[0] + 0.5, CityBuilder.FLOOR_Y + s[1], w[1] + 0.5);
                residentsAtStart++;
            } else {
                int lx = rng.nextInt(20), lz = rng.nextBoolean() ? rng.nextInt(3) : 17 + rng.nextInt(3);
                int[] w = lot.toWorld(lx, lz);
                spawnCivilian(w[0] + 0.5, CityBuilder.FLOOR_Y, w[1] + 0.5);
            }
        }
        for (int i = 0; i < Config.STARTING_GUARDS.get(); i++) {
            boolean atDepot = i % 2 == 1 && !depotLots.isEmpty();
            Lot lot = atDepot ? depotLots.get(rng.nextInt(depotLots.size())) : posts.get(rng.nextInt(posts.size()));
            int lx = atDepot ? 5 + rng.nextInt(10) : 2 + rng.nextInt(4);
            int lz = atDepot ? 5 + rng.nextInt(4) : 2 + rng.nextInt(16);
            int[] w = lot.toWorld(lx, lz);
            spawnGuard(w[0] + 0.5, w[1] + 0.5);
        }
        // Patient zeros: roaming zombies on the outer roads, so there is an outbreak even with no zombie players.
        for (int i = 0; i < Config.STARTING_ZOMBIES.get(); i++) {
            int[] g = layout.gates().get(i % layout.gates().size());
            double x = g[0] + 0.5 - Math.signum(g[0]) * 4, z = g[1] + 0.5 - Math.signum(g[1]) * 4;
            ZombieFollower zf = ModEntities.ZOMBIE_FOLLOWER.get().create(level);
            if (zf == null) continue;
            zf.moveTo(x + rng.nextInt(3) - 1, CityBuilder.FLOOR_Y, z + rng.nextInt(3) - 1, rng.nextFloat() * 360f, 0);
            level.addFreshEntity(zf);
        }
    }

    private List<Lot> lotsOf(LotType type) {
        return layout.lots().stream().filter(l -> l.type() == type).toList();
    }

    private void spawnCivilian(double x, double z) { spawnCivilian(x, CityBuilder.FLOOR_Y, z); }

    void spawnCivilian(double x, double y, double z) {
        Civilian c = ModEntities.CIVILIAN.get().create(level);
        if (c == null) return;
        c.setVariant(level.getRandom().nextInt(Civilian.VARIANTS));
        c.moveTo(x, y, z, level.getRandom().nextFloat() * 360f, 0);
        level.addFreshEntity(c);
    }

    private void spawnGuard(double x, double z) {
        Guard g = ModEntities.GUARD.get().create(level);
        if (g == null) return;
        g.moveTo(x, CityBuilder.FLOOR_Y, z, level.getRandom().nextFloat() * 360f, 0);
        level.addFreshEntity(g);
    }

    // ================================================================ deaths and kills

    private static @Nullable UUID playerId(@Nullable Entity e) {
        return e instanceof ServerPlayer p ? p.getUUID() : null;
    }

    /** A civilian, guard or zombie mob died. */
    public void onMobKilled(LivingEntity victim, DamageSource source) {
        Entity killer = source.getEntity();
        boolean byZombie = killer instanceof LivingEntity lk && Sides.isZombie(lk);
        if ((victim instanceof Civilian || victim instanceof Guard) && byZombie) {
            ZombieFollower risen = ZombieFollower.rise(level, victim);
            if (state.level() == 2) {
                if (killer instanceof ZombieFollower z) level2.feed(z);
                level2.feed(risen);
            }
            stats.countInfection();
            recordInfection();
            level.playSound(null, victim.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.HOSTILE, 0.8f, 1.0f);
            if (killer instanceof ServerPlayer p) {
                stats.addKill(p.getUUID());
                p.heal(Config.HEAL_PER_INFECTION.get().floatValue());
            }
        } else if (victim instanceof ZombieFollower) {
            stats.countZombieDestroyed();
            if (killer instanceof ServerPlayer p && isHumanPlayer(p)) stats.addKill(p.getUUID());
        }
        setDirty();
    }

    /** A player in the match died. Human players killed by zombies join the zombies. */
    public void onPlayerDied(ServerPlayer p, DamageSource source) {
        if (!state.started() || state.finished()) return;
        Team team = stats.team(p.getUUID());
        if (team == Team.NONE) return;
        stats.addDeath(p.getUUID());
        Entity killer = source.getEntity();
        UUID killerId = playerId(killer);
        if (killerId != null && stats.team(killerId).isEnemyOf(team)) stats.addKill(killerId);

        if (team == Team.HUMAN && killer instanceof LivingEntity lk && Sides.isZombie(lk)) {
            if (state.level() == 2 && killer instanceof ZombieFollower z) level2.feed(z);
            stats.infect(p.getUUID());
            stats.countInfection();
            recordInfection();
            broadcast(Component.translatable("message.zombietakeover.player_infected", p.getDisplayName()).withStyle(ChatFormatting.DARK_GREEN));
        } else if (team == Team.ZOMBIE) {
            // Out for good only when the survivors are making the comeback; zombies on the attack keep coming back.
            if (state.level() == 2 && state.level2PlayerTeam() == Team.HUMAN) level2.markOut(p);
            int others = followerCount();
            for (ServerPlayer o : level.players()) if (o != p && isZombiePlayer(o)) others++;
            if (state.onZombiePlayerDeath(others) != MatchState.Result.NONE) end();
        }
        setDirty();
    }

    /** After respawning: zombies come back in the body of a nearby zombie mob; humans at the plaza. */
    public void onRespawn(ServerPlayer p) {
        if (level2.isOut(p.getUUID())) {
            level2.spectate(p);
            return;
        }
        Team team = stats.team(p.getUUID());
        if (team == Team.NONE) {
            if (!state.finished() && !p.isCreative()) holdForPick(p);
            return;
        }
        boolean live = state.started() && !state.finished();
        List<? extends ZombieFollower> bodies = team == Team.ZOMBIE && live ? level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive) : List.<ZombieFollower>of();
        preparePlayer(p, team, live && bodies.isEmpty());
        if (bodies.isEmpty()) return;
        // Come back in the body of a random zombie: somewhere nobody knows.
        ZombieFollower z = bodies.get(level.getRandom().nextInt(bodies.size()));
        p.teleportTo(level, z.getX(), z.getY(), z.getZ(), z.getYRot(), 0);
        z.discard();
    }

    private final java.util.Map<BlockPos, Integer> crateHits = new java.util.HashMap<>();

    /**
     * One hit on a market or depot crate, by a zombie player or a zombie mob. The configured number of hits smashes
     * it. Returns true if this hit smashed it.
     */
    public boolean hitCrate(BlockPos pos, net.minecraft.world.entity.Entity breaker) {
        if (!(level.getBlockState(pos).getBlock() instanceof com.zombietakeover.block.SupplyCrateBlock)) {
            crateHits.remove(pos);
            return false;
        }
        int needed = Config.CRATE_HITS.get();
        int hits = crateHits.merge(pos.immutable(), 1, Integer::sum);
        level.playSound(null, pos, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.BLOCKS, 0.6f, 1.0f);
        if (hits < needed) {
            level.destroyBlockProgress(breaker.getId(), pos, Math.min(9, hits * 10 / needed));
            return false;
        }
        crateHits.remove(pos);
        level.destroyBlockProgress(breaker.getId(), pos, -1);
        level.destroyBlock(pos, false, breaker);
        onCrateBroken(pos);
        return true;
    }

    /** Selftest: forget any hits a crate has taken. */
    public void resetCrateHitsForTest(BlockPos pos) { crateHits.remove(pos); }

    /** Called when a crate in a market or depot is broken. */
    public void onCrateBroken(BlockPos pos) {
        crateHits.remove(pos);
        Lot lot = layout.lotAt(pos.getX(), pos.getZ());
        if (lot == null || !lot.isSupplySite()) return;
        if (state.onCrateBroken(lot.index())) {
            boolean depot = lot.type() == LotType.DEPOT;
            String key = depot ? "message.zombietakeover.depot_fell" : "message.zombietakeover.market_fell";
            broadcast(Component.translatable(key, state.sitesLeft(lot.type()), state.sitesTotal(lot.type())).withStyle(ChatFormatting.GOLD));
            level.playSound(null, pos, SoundEvents.WITHER_BREAK_BLOCK, SoundSource.BLOCKS, 0.7f, 0.8f);
        }
        setDirty();
        sync();
    }

    // ================================================================ reinforcements

    public void spawnWave() {
        int size = MatchState.reinforcementSize(Config.WAVE_SIZE.get(), state.sitesLeft(LotType.MARKET), state.sitesTotal(LotType.MARKET));
        if (size == 0) return;
        List<int[]> gates = layout.gates();
        int gi = level.getRandom().nextInt(gates.size());
        int[] g = gates.get(gi);
        double x = g[0] + 0.5 - Math.signum(g[0]) * (Math.abs(g[0]) > 50 ? 4 : 0);
        double z = g[1] + 0.5 - Math.signum(g[1]) * (Math.abs(g[1]) > 50 ? 4 : 0);
        for (int i = 0; i < size; i++) spawnCivilian(x + level.getRandom().nextInt(3) - 1, z + level.getRandom().nextInt(3) - 1);
        waveCount++;
        if (waveCount % Config.GUARD_EVERY_N_WAVES.get() == 0) spawnGuard(x, z);
        String[] names = {"north", "south", "west", "east"};
        for (ServerPlayer p : level.players()) {
            p.displayClientMessage(Component.translatable("message.zombietakeover.wave", size,
                    Component.translatable("direction.zombietakeover." + names[gi])).withStyle(ChatFormatting.YELLOW), true);
        }
        setDirty();
    }

    // ================================================================ end

    private void end() {
        recount();
        setDirty();
        if (announcedEnd) return;
        boolean zombiesWon = state.result() == MatchState.Result.ZOMBIES;
        if (state.level() == 1) {
            // One line per first game for tools/balance.sh.
            LOG.info("MATCH END result={} ticks={} zombies={} humans={} infections={} cures={} turret={} turretOnline={}",
                    state.result(), state.elapsedTicks(), zombies, humans, stats.infections(), stats.cures(),
                    momentum.phase() == Momentum.Phase.DESTROYED ? "DESTROYED@" + turretDestroyedAt : momentum.phase().name(), turretActivations);
            if (Config.LEVEL2_ENABLED.get() && state.qualifiesForLevel2()) {
                level2.begin();
                sync();
                return;
            }
        }
        announcedEnd = true;
        // One line per whole game (both levels) for tools/balance.sh LEVEL2=1.
        LOG.info("GAME OVER level={} result={} ticks={} zombies={} humans={} infections={} cures={}",
                state.level(), state.result(), state.elapsedTicks(), zombies, humans, stats.infections(), stats.cures());
        Component title = Component.translatable(zombiesWon ? "title.zombietakeover.zombies_win" : "title.zombietakeover.humans_win")
                .withStyle(zombiesWon ? ChatFormatting.DARK_GREEN : ChatFormatting.AQUA, ChatFormatting.BOLD);
        Component sub = Component.translatable("title.zombietakeover.score", zombies, humans);
        MatchEndPayload summary = endPayload();
        for (ServerPlayer p : level.players()) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 100, 20));
            p.connection.send(new ClientboundSetTitleTextPacket(title));
            p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
            PacketDistributor.sendToPlayer(p, summary);
        }
        broadcast(Component.translatable("message.zombietakeover.end").withStyle(ChatFormatting.GRAY));
        sync();
        level.getServer().tickRateManager().setFrozen(true);
    }

    public MatchEndPayload endPayload() {
        int df = state.sitesTotal(LotType.DEPOT) - state.sitesLeft(LotType.DEPOT);
        int mf = state.sitesTotal(LotType.MARKET) - state.sitesLeft(LotType.MARKET);
        return new MatchEndPayload(state.result().ordinal(), state.elapsedTicks(), zombies, humans,
                stats.infections(), stats.zombiesDestroyed(), df, state.sitesTotal(LotType.DEPOT), mf, state.sitesTotal(LotType.MARKET),
                stats.cures(), turretDestroyedAt, state.level(), board());
    }

    // ================================================================ sync

    private List<BoardEntry> board() {
        return stats.leaderboard().stream()
                .map(e -> new BoardEntry(e.id(), e.name(), e.team().ordinal(), e.kills(), e.deaths())).toList();
    }

    public MatchSyncPayload payload(ServerPlayer p) {
        List<Integer> fallen = new ArrayList<>();
        for (Lot lot : layout.lots()) if (lot.isSupplySite() && state.hasFallen(lot.index())) fallen.add(lot.index());
        Level2Guide.Guide g = state.level() == 2 && !state.finished() && !level2.changingOver() ? level2.guideFor(p) : Level2Guide.Guide.EMPTY;
        return new MatchSyncPayload(state.started(), state.ticksLeft(), zombies, humans,
                state.sitesLeft(LotType.DEPOT), state.sitesTotal(LotType.DEPOT),
                state.sitesLeft(LotType.MARKET), state.sitesTotal(LotType.MARKET), state.result().ordinal(),
                stats.team(p.getUUID()).ordinal(), momentum.phase().ordinal(), turretSecondsLeft(), state.level(),
                level2.changeoverTicksLeft(), g.kind(), g.x(), g.z(), g.under(), g.hasWayDown(), g.downX(), g.downZ(), fallen, board());
    }

    public void sync() {
        for (ServerPlayer p : level.players()) PacketDistributor.sendToPlayer(p, payload(p));
    }

    void broadcastMessage(Component msg) { broadcast(msg); }

    private void broadcast(Component msg) {
        level.getServer().getPlayerList().broadcastSystemMessage(msg, false);
    }

    // ================================================================ persistence

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("Markets", markets);
        tag.putInt("Depots", depots);
        tag.putBoolean("Started", state.started());
        tag.putInt("TicksLeft", state.ticksLeft());
        tag.putInt("TotalTicks", state.totalTicks());
        tag.putString("Result", state.result().name());
        tag.putInt("Level", state.level());
        tag.putBoolean("EndedOnTime", state.endedOnTime());
        tag.putString("Level1Winner", state.level1Winner().name());
        level2.save(tag);
        tag.putBoolean("Populated", populated);
        tag.putInt("WaveTimer", waveTimer);
        tag.putInt("WaveCount", waveCount);
        CompoundTag crates = new CompoundTag();
        state.cratesLeftView().forEach((k, v) -> crates.putInt(Integer.toString(k), v));
        tag.put("CratesLeft", crates);
        ListTag players = new ListTag();
        for (MatchStats.Entry e : stats.all()) {
            CompoundTag row = new CompoundTag();
            row.putUUID("Id", e.id());
            row.putString("Name", e.name());
            row.putString("Team", e.team().name());
            row.putInt("Kills", e.kills());
            row.putInt("Deaths", e.deaths());
            players.add(row);
        }
        tag.put("Players", players);
        tag.putInt("Infections", stats.infections());
        tag.putInt("ZombiesDestroyed", stats.zombiesDestroyed());
        tag.putInt("Cures", stats.cures());
        tag.putString("TurretPhase", momentum.phase().name());
        tag.putLong("TurretPhaseEndsAt", momentum.phaseEndsAt());
        tag.putLongArray("TurretRecent", momentum.recent());
        tag.putInt("TurretDestroyedAt", turretDestroyedAt);
        if (turretId != null) tag.putUUID("TurretId", turretId);
        tag.putInt("TurretActivations", turretActivations);
        return tag;
    }

    private static MatchManager load(ServerLevel level, CompoundTag tag) {
        MatchManager m = new MatchManager(level, tag.getInt("Markets"), tag.getInt("Depots"));
        Map<Integer, Integer> crates = new HashMap<>();
        CompoundTag c = tag.getCompound("CratesLeft");
        for (String k : c.getAllKeys()) crates.put(Integer.parseInt(k), c.getInt(k));
        MatchState.Result result = switch (tag.getString("Result")) {
            case "ZOMBIES", "WIN" -> MatchState.Result.ZOMBIES;
            case "HUMANS", "LOSS" -> MatchState.Result.HUMANS;
            default -> MatchState.Result.NONE;
        };
        int total = tag.contains("TotalTicks") ? tag.getInt("TotalTicks") : tag.getInt("TicksLeft");
        m.state.restore(tag.getBoolean("Started"), tag.getInt("TicksLeft"), total, result, crates,
                tag.contains("Level") ? tag.getInt("Level") : 1, tag.getBoolean("EndedOnTime"));
        // Saves from before 0.4.2 only reached Level 2 after a zombie win.
        m.state.restoreLevel1Winner("HUMANS".equals(tag.getString("Level1Winner")) ? MatchState.Result.HUMANS : MatchState.Result.ZOMBIES);
        m.level2.load(tag);
        m.populated = tag.getBoolean("Populated");
        m.waveTimer = tag.getInt("WaveTimer");
        m.waveCount = tag.getInt("WaveCount");
        m.announcedEnd = result != MatchState.Result.NONE;
        List<MatchStats.Entry> rows = new ArrayList<>();
        for (Tag t : tag.getList("Players", Tag.TAG_COMPOUND)) {
            CompoundTag row = (CompoundTag) t;
            Team team;
            try { team = Team.valueOf(row.getString("Team")); } catch (IllegalArgumentException e) { team = Team.NONE; }
            rows.add(new MatchStats.Entry(row.getUUID("Id"), row.getString("Name"), team, row.getInt("Kills"), row.getInt("Deaths")));
        }
        m.stats.restore(rows, tag.getInt("Infections"), tag.getInt("ZombiesDestroyed"), tag.getInt("Cures"));
        Momentum.Phase phase = Momentum.Phase.OFFLINE;
        try {
            if (tag.contains("TurretPhase")) phase = Momentum.Phase.valueOf(tag.getString("TurretPhase"));
        } catch (IllegalArgumentException ignored) { }
        m.momentum.restore(phase, tag.getLong("TurretPhaseEndsAt"), tag.getLongArray("TurretRecent"));
        m.turretDestroyedAt = tag.contains("TurretDestroyedAt") ? tag.getInt("TurretDestroyedAt") : -1;
        if (tag.hasUUID("TurretId")) m.turretId = tag.getUUID("TurretId");
        m.turretActivations = tag.getInt("TurretActivations");
        return m;
    }
}
