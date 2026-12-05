package com.zombietakeover.match;

import com.zombietakeover.Config;
import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.city.CityLayout;
import com.zombietakeover.city.Lot;
import com.zombietakeover.city.LotType;
import com.zombietakeover.entity.Civilian;
import com.zombietakeover.entity.Guard;
import com.zombietakeover.entity.ZombieFollower;
import com.zombietakeover.net.MatchSyncPayload;
import com.zombietakeover.registry.ModEntities;
import com.zombietakeover.world.CityBuilder;
import com.zombietakeover.world.CityChunkGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Server-side match: owns the {@link MatchState}, the population and everything that happens on a timer. */
public class MatchManager extends SavedData {
    private static final String NAME = "zombietakeover_match";
    private static final ResourceLocation HEALTH_ID = ZombieTakeover.id("zombie_health");
    private static final ResourceLocation ATTACK_ID = ZombieTakeover.id("zombie_attack");

    private final ServerLevel level;
    private final int markets;
    private final int depots;
    private final CityLayout layout;
    private final MatchState state;
    private boolean populated;
    private int waveTimer;
    private int waveCount;
    private int zombies;
    private int humans;
    private boolean announcedEnd;
    /** Ticks since this manager was created or loaded; counts are unreliable until entities finish loading. */
    private int ticksSinceLoad;
    static final int COUNT_GRACE_TICKS = 100;

    private MatchManager(ServerLevel level, int markets, int depots) {
        this.level = level;
        this.markets = markets;
        this.depots = depots;
        this.layout = CityLayout.generate(CityChunkGenerator.citySeed(level.getChunkSource().randomState()), markets, depots);
        this.state = MatchState.create(layout, Config.TIMER_MINUTES.get() * 60 * 20);
    }

    // ---------------------------------------------------------------- lookup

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

    /** A player counts as a zombie while a match is running in their (city) world. */
    public static boolean isZombiePlayer(Player p) {
        if (p.isSpectator() || p.isCreative() || !p.isAlive()) return false;
        MatchManager m = get(p.level());
        return m != null && m.state.started() && !m.state.finished();
    }

    public MatchState state() { return state; }

    /** True while guards should hold fire on this zombie player (opening head start). */
    public static boolean shielded(Player p) {
        MatchManager m = get(p.level());
        return m != null && m.state.inHeadStart();
    }

    public CityLayout layout() { return layout; }

    public int zombies() { return zombies; }

    public int humans() { return humans; }

    public boolean populated() { return populated; }

    // ---------------------------------------------------------------- ticking

    public void tick(MinecraftServer server) {
        ticksSinceLoad++;
        if (!state.started()) {
            if (!level.players().isEmpty()) start();
            return;
        }
        if (state.finished()) {
            if (!server.tickRateManager().isFrozen()) server.tickRateManager().setFrozen(true);
            if (level.getGameTime() % 20 == 0) sync();
            return;
        }
        if (level.getGameTime() % 20 == 0) {
            recount();
            for (ServerPlayer p : level.players()) p.getFoodData().setFoodLevel(20);
            sync();
            setDirty();
        }
        waveTimer++;
        if (waveTimer >= Config.WAVE_INTERVAL_SECONDS.get() * 20) {
            waveTimer = 0;
            spawnWave();
        }
        if (state.tick(zombies, humans, ticksSinceLoad > COUNT_GRACE_TICKS) != MatchState.Result.NONE) end();
    }

    public void recount() {
        int followers = level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive).size();
        int players = (int) level.players().stream().filter(MatchManager::isZombiePlayer).count();
        zombies = followers + players;
        humans = level.getEntities(ModEntities.CIVILIAN.get(), Mob::isAlive).size()
                + level.getEntities(ModEntities.GUARD.get(), Mob::isAlive).size();
    }

    public int followerCount() {
        return level.getEntities(ModEntities.ZOMBIE_FOLLOWER.get(), Mob::isAlive).size();
    }

    // ---------------------------------------------------------------- start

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
            populated = true;
        }
        for (ServerPlayer p : level.players()) prepare(p, true);
        state.start();
        ticksSinceLoad = 0;
        recount();
        setDirty();
        broadcast(Component.translatable("message.zombietakeover.start", Config.TIMER_MINUTES.get()).withStyle(ChatFormatting.DARK_GREEN));
        sync();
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
        for (int i = 0; i < Config.STARTING_CIVILIANS.get(); i++) {
            Lot lot = houses.get(rng.nextInt(houses.size()));
            // Front and back yards, outside the house footprint.
            int lx = rng.nextInt(20), lz = rng.nextBoolean() ? rng.nextInt(3) : 17 + rng.nextInt(3);
            spawnCivilian(lot.minX() + lx + 0.5, lot.minZ() + lz + 0.5);
        }
        for (int i = 0; i < Config.STARTING_GUARDS.get(); i++) {
            boolean atDepot = i % 2 == 1 && !depotLots.isEmpty();
            Lot lot = atDepot ? depotLots.get(rng.nextInt(depotLots.size())) : posts.get(rng.nextInt(posts.size()));
            int lx = atDepot ? 5 + rng.nextInt(10) : 2 + rng.nextInt(4);
            int lz = atDepot ? 5 + rng.nextInt(4) : 2 + rng.nextInt(16);
            spawnGuard(lot.minX() + lx + 0.5, lot.minZ() + lz + 0.5);
        }
    }

    private List<Lot> lotsOf(LotType type) {
        return layout.lots().stream().filter(l -> l.type() == type).toList();
    }

    private void spawnCivilian(double x, double z) {
        Civilian c = ModEntities.CIVILIAN.get().create(level);
        if (c == null) return;
        c.setVariant(level.getRandom().nextInt(Civilian.VARIANTS));
        c.moveTo(x, CityBuilder.FLOOR_Y, z, level.getRandom().nextFloat() * 360f, 0);
        level.addFreshEntity(c);
    }

    private void spawnGuard(double x, double z) {
        Guard g = ModEntities.GUARD.get().create(level);
        if (g == null) return;
        g.moveTo(x, CityBuilder.FLOOR_Y, z, level.getRandom().nextFloat() * 360f, 0);
        level.addFreshEntity(g);
    }

    /** Turns a player into the zombie: stats, survival mode, and (at start) the plaza. */
    public void prepare(ServerPlayer p, boolean teleport) {
        if (p.gameMode.getGameModeForPlayer() == GameType.ADVENTURE || p.gameMode.getGameModeForPlayer() == GameType.SPECTATOR) {
            p.setGameMode(GameType.SURVIVAL);
        }
        applyZombieStats(p);
        if (teleport) {
            p.teleportTo(level, 0.5, CityBuilder.FLOOR_Y, 0.5, p.getYRot(), p.getXRot());
            p.setRespawnPosition(level.dimension(), new BlockPos(0, CityBuilder.FLOOR_Y, 0), 0, true, false);
        }
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
    }

    public static void applyZombieStats(Player p) {
        setModifier(p.getAttribute(Attributes.MAX_HEALTH), HEALTH_ID, Config.PLAYER_MAX_HEALTH.get() - 20.0);
        setModifier(p.getAttribute(Attributes.ATTACK_DAMAGE), ATTACK_ID, Config.PLAYER_ATTACK_BONUS.get());
    }

    private static void setModifier(@Nullable AttributeInstance attr, ResourceLocation id, double amount) {
        if (attr == null) return;
        attr.addOrReplacePermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
    }

    // ---------------------------------------------------------------- events from MatchEvents

    /** Called when a crate in a market or depot is broken. */
    public void onCrateBroken(BlockPos pos) {
        Lot lot = layout.lotAt(pos.getX(), pos.getZ());
        if (lot == null || !lot.isSupplySite()) return;
        if (state.onCrateBroken(lot.index())) {
            boolean depot = lot.type() == LotType.DEPOT;
            int left = state.sitesLeft(lot.type());
            String key = depot ? "message.zombietakeover.depot_fell" : "message.zombietakeover.market_fell";
            broadcast(Component.translatable(key, left, state.sitesTotal(lot.type())).withStyle(ChatFormatting.GOLD));
            level.playSound(null, pos, SoundEvents.WITHER_BREAK_BLOCK, SoundSource.BLOCKS, 0.7f, 0.8f);
        }
        setDirty();
        sync();
    }

    public void onPlayerDied(ServerPlayer p) {
        if (!state.started() || state.finished()) return;
        if (state.onPlayerDeath(followerCount()) != MatchState.Result.NONE) end();
        setDirty();
    }

    // ---------------------------------------------------------------- reinforcements

    public void spawnWave() {
        int size = MatchState.reinforcementSize(Config.WAVE_SIZE.get(), state.sitesLeft(LotType.MARKET), state.sitesTotal(LotType.MARKET));
        if (size == 0) return;
        List<int[]> gates = layout.gates();
        int gi = level.getRandom().nextInt(gates.size());
        int[] g = gates.get(gi);
        // Step a few blocks inside the wall toward the centre.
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

    // ---------------------------------------------------------------- end

    private void end() {
        recount();
        setDirty();
        if (announcedEnd) return;
        announcedEnd = true;
        boolean win = state.result() == MatchState.Result.WIN;
        Component title = Component.translatable(win ? "title.zombietakeover.win" : "title.zombietakeover.loss")
                .withStyle(win ? ChatFormatting.DARK_GREEN : ChatFormatting.RED, ChatFormatting.BOLD);
        Component sub = Component.translatable("title.zombietakeover.score", zombies, humans);
        for (ServerPlayer p : level.players()) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 200, 30));
            p.connection.send(new ClientboundSetTitleTextPacket(title));
            p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
        }
        broadcast(Component.translatable("message.zombietakeover.end").withStyle(ChatFormatting.GRAY));
        sync();
        level.getServer().tickRateManager().setFrozen(true);
    }

    // ---------------------------------------------------------------- sync

    public MatchSyncPayload payload() {
        return new MatchSyncPayload(state.started(), state.ticksLeft(), zombies, humans,
                state.sitesLeft(LotType.DEPOT), state.sitesTotal(LotType.DEPOT),
                state.sitesLeft(LotType.MARKET), state.sitesTotal(LotType.MARKET), state.result().ordinal());
    }

    public void sync() {
        MatchSyncPayload payload = payload();
        for (ServerPlayer p : level.players()) PacketDistributor.sendToPlayer(p, payload);
    }

    private void broadcast(Component msg) {
        level.getServer().getPlayerList().broadcastSystemMessage(msg, false);
    }

    // ---------------------------------------------------------------- persistence

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("Markets", markets);
        tag.putInt("Depots", depots);
        tag.putBoolean("Started", state.started());
        tag.putInt("TicksLeft", state.ticksLeft());
        tag.putInt("TotalTicks", state.totalTicks());
        tag.putString("Result", state.result().name());
        tag.putBoolean("Populated", populated);
        tag.putInt("WaveTimer", waveTimer);
        tag.putInt("WaveCount", waveCount);
        CompoundTag crates = new CompoundTag();
        state.cratesLeftView().forEach((k, v) -> crates.putInt(Integer.toString(k), v));
        tag.put("CratesLeft", crates);
        return tag;
    }

    private static MatchManager load(ServerLevel level, CompoundTag tag) {
        MatchManager m = new MatchManager(level, tag.getInt("Markets"), tag.getInt("Depots"));
        Map<Integer, Integer> crates = new HashMap<>();
        CompoundTag c = tag.getCompound("CratesLeft");
        for (String k : c.getAllKeys()) crates.put(Integer.parseInt(k), c.getInt(k));
        MatchState.Result result;
        try { result = MatchState.Result.valueOf(tag.getString("Result")); } catch (IllegalArgumentException e) { result = MatchState.Result.NONE; }
        int total = tag.contains("TotalTicks") ? tag.getInt("TotalTicks") : tag.getInt("TicksLeft");
        m.state.restore(tag.getBoolean("Started"), tag.getInt("TicksLeft"), total, result, crates);
        m.populated = tag.getBoolean("Populated");
        m.waveTimer = tag.getInt("WaveTimer");
        m.waveCount = tag.getInt("WaveCount");
        m.announcedEnd = result != MatchState.Result.NONE;
        return m;
    }
}
