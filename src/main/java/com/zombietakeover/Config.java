package com.zombietakeover;

import net.neoforged.neoforge.common.ModConfigSpec;

/** COMMON config: layout counts are needed at world generation, before any server config exists. */
public final class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    /** Bumped whenever the shipped balance changes; older files get their balance settings reset once. */
    public static final int BALANCE_VERSION = 4;
    public static final ModConfigSpec.IntValue CONFIG_VERSION = B
            .comment("Balance version of this file. Don't edit: when the mod's balance changes, the balance settings",
                    "(starting zombies, zombie speed, civilians arming, antidote gun, guard damage) are reset to the new",
                    "defaults once, and this number goes up. Your changes after that are kept.")
            .defineInRange("configVersion", 0, 0, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue TIMER_MINUTES = B
            .comment("Match length in minutes (the first game).").defineInRange("timerMinutes", 15, 1, 240);
    public static final ModConfigSpec.BooleanValue LEVEL2_ENABLED = B
            .comment("After the first game, whoever won, Level 2 begins: players come back on the side that lost, the survivors",
                    "retreat underground, and the comeback side must wipe out the other before its timer ends.").define("level2Enabled", true);
    public static final ModConfigSpec.IntValue LEVEL2_SURVIVORS = B
            .comment("Computer-controlled people in the bunker when Level 2 begins: the best-armed survivors, topped up with people who hid there (every human player goes too).")
            .defineInRange("level2Survivors", 20, 0, 200);
    public static final ModConfigSpec.IntValue LEVEL2_ZOMBIES = B
            .comment("Zombie mobs roaming the city when Level 2 begins: survivors of the first game, topped up with newcomers; the rest are gone.").defineInRange("level2Zombies", 40, 0, 500);
    public static final ModConfigSpec.IntValue LEVEL2_MINUTES = B
            .comment("Level 2 length in minutes. If it runs out before the comeback side wipes out the other, the first game's winners win again.").defineInRange("level2Minutes", 15, 1, 240);
    public static final ModConfigSpec.IntValue STARTING_CIVILIANS = B
            .comment("Civilians spawned when a match starts.").defineInRange("startingCivilians", 90, 0, 1000);
    public static final ModConfigSpec.IntValue STARTING_GUARDS = B
            .comment("Guards spawned when a match starts.").defineInRange("startingGuards", 14, 0, 500);
    public static final ModConfigSpec.IntValue STARTING_ZOMBIES = B
            .comment("Roaming zombies at the city gates when a match starts.").defineInRange("startingZombies", 50, 0, 200);
    public static final ModConfigSpec.DoubleValue LASER_DAMAGE = B
            .comment("Damage per Laser Gun shot.").defineInRange("laserDamage", 12.0, 0.0, 100.0);
    public static final ModConfigSpec.DoubleValue PULSE_DAMAGE = B
            .comment("Damage per Pulse SMG shot (it fires about 6 a second).").defineInRange("pulseDamage", 3.0, 0.0, 100.0);
    public static final ModConfigSpec.IntValue ZOMBIE_WRECKER_PERCENT = B
            .comment("Percent of zombie mobs that go for market and depot crates before people.").defineInRange("zombieWreckerPercent", 25, 0, 100);
    public static final ModConfigSpec.IntValue CRATE_HITS = B
            .comment("Hits it takes to smash a food or ammo crate, for zombie players and zombie mobs.").defineInRange("crateHits", 6, 1, 100);
    public static final ModConfigSpec.DoubleValue PLAYER_RIFLE_DAMAGE = B
            .comment("Damage per rifle shot fired by a human player.").defineInRange("playerRifleDamage", 9.0, 0.0, 100.0);
    public static final ModConfigSpec.IntValue SPAWN_MIN_PLAYER_DISTANCE = B
            .comment("Players spawn at least this many blocks from every other player, when there's room.").defineInRange("spawnMinPlayerDistance", 40, 0, 200);
    public static final ModConfigSpec.IntValue CIVILIAN_LOOT_CHANCE = B
            .comment("An unarmed civilian with no zombie near has a 1-in-N chance each tick to go search a chest for a weapon.").defineInRange("civilianLootChance", 20, 1, 10000);
    public static final ModConfigSpec.IntValue CIVILIAN_FIGHTER_PERCENT = B
            .comment("Percent of civilians who will look for weapons and fight. The rest never arm themselves and only run.")
            .defineInRange("civilianFighterPercent", 50, 0, 100);
    public static final ModConfigSpec.IntValue ANTIDOTES_PER_CITY = B
            .comment("Bedroom chests that get a guaranteed antidote when a match starts (on top of the chests' own small chance).")
            .defineInRange("antidotesPerCity", 5, 0, 100);
    public static final ModConfigSpec.DoubleValue FIGHTER_HEALTH = B
            .comment("Health of civilians who fight (others have 16).").defineInRange("fighterHealth", 16.0, 1.0, 200.0);
    public static final ModConfigSpec.IntValue CIVILIAN_RECOVER_SECONDS = B
            .comment("A hurt civilian with no zombie within 12 blocks recovers 1 health this often. 0 turns recovery off.")
            .defineInRange("civilianRecoverSeconds", 10, 0, 600);
    public static final ModConfigSpec.IntValue TURRET_INFECTIONS_TRIGGER = B
            .comment("The antidote turret comes online when this many people are infected within the window.").defineInRange("turretInfectionsTrigger", 5, 1, 100);
    public static final ModConfigSpec.IntValue TURRET_WINDOW_SECONDS = B
            .comment("The window, in seconds, that infections are counted over to switch the turret online.").defineInRange("turretWindowSeconds", 60, 5, 600);
    public static final ModConfigSpec.IntValue TURRET_ONLINE_SECONDS = B
            .comment("How long the turret fires once online.").defineInRange("turretOnlineSeconds", 120, 5, 600);
    public static final ModConfigSpec.IntValue TURRET_COOLDOWN_SECONDS = B
            .comment("How long the turret cools down before infections can switch it online again.").defineInRange("turretCooldownSeconds", 45, 0, 1200);
    public static final ModConfigSpec.IntValue TURRET_HEALTH = B
            .comment("Antidote turret health. Only zombies can damage it.").defineInRange("turretHealth", 150, 10, 2000);
    public static final ModConfigSpec.DoubleValue ZOMBIE_SPEED = B
            .comment("Zombie mob walking speed. A fleeing person runs at about 0.33; a chasing zombie at about 1.25x this.").defineInRange("zombieSpeed", 0.235, 0.1, 1.0);
    public static final ModConfigSpec.IntValue TURRET_RANGE = B
            .comment("How far, in blocks, the antidote turret can shoot.").defineInRange("turretRange", 64, 8, 128);
    public static final ModConfigSpec.IntValue MARKETS = B
            .comment("Food markets in a newly generated city.").defineInRange("markets", 3, 1, 10);
    public static final ModConfigSpec.IntValue DEPOTS = B
            .comment("Ammo depots in a newly generated city.").defineInRange("depots", 4, 1, 10);
    public static final ModConfigSpec.IntValue WAVE_INTERVAL_SECONDS = B
            .comment("Seconds between reinforcement waves while a food market stands.").defineInRange("waveIntervalSeconds", 60, 10, 3600);
    public static final ModConfigSpec.IntValue WAVE_SIZE = B
            .comment("Civilians per wave with every market standing (scaled down as markets fall).").defineInRange("waveSize", 2, 0, 100);
    public static final ModConfigSpec.IntValue GUARD_EVERY_N_WAVES = B
            .comment("A guard joins every Nth wave.").defineInRange("guardEveryNWaves", 3, 1, 100);
    public static final ModConfigSpec.DoubleValue GUARD_DAMAGE = B
            .comment("Damage per rifle shot.").defineInRange("guardDamage", 3.0, 0.0, 100.0);
    public static final ModConfigSpec.DoubleValue PLAYER_MAX_HEALTH = B
            .comment("Zombie player's max health (vanilla player is 20).").defineInRange("playerMaxHealth", 40.0, 1.0, 1024.0);
    public static final ModConfigSpec.DoubleValue PLAYER_ATTACK_BONUS = B
            .comment("Extra melee damage for the zombie player.").defineInRange("playerAttackBonus", 5.0, 0.0, 100.0);
    public static final ModConfigSpec.DoubleValue HEAL_PER_INFECTION = B
            .comment("Health the zombie player regains per infection.").defineInRange("healPerInfection", 4.0, 0.0, 100.0);

    public static final ModConfigSpec SPEC = B.build();

    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    /** The settings the balance pass tunes, and the match length; reset together when BALANCE_VERSION goes up. */
    private static java.util.List<ModConfigSpec.ConfigValue<?>> balanceSettings() {
        return java.util.List.of(TIMER_MINUTES, STARTING_CIVILIANS, STARTING_GUARDS, STARTING_ZOMBIES, WAVE_SIZE, ZOMBIE_SPEED, CIVILIAN_LOOT_CHANCE, CIVILIAN_FIGHTER_PERCENT, FIGHTER_HEALTH, CIVILIAN_RECOVER_SECONDS, ANTIDOTES_PER_CITY, LASER_DAMAGE, PULSE_DAMAGE,
                PLAYER_RIFLE_DAMAGE, ZOMBIE_WRECKER_PERCENT, CRATE_HITS,
                TURRET_INFECTIONS_TRIGGER, TURRET_WINDOW_SECONDS, TURRET_ONLINE_SECONDS, TURRET_COOLDOWN_SECONDS,
                TURRET_HEALTH, TURRET_RANGE, GUARD_DAMAGE);
    }

    public static void onLoad(net.neoforged.fml.event.config.ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() != SPEC || CONFIG_VERSION.get() >= BALANCE_VERSION) return;
        LOG.info("Zombie Takeover config: balance settings reset to the version {} defaults (file was version {})",
                BALANCE_VERSION, CONFIG_VERSION.get());
        for (ModConfigSpec.ConfigValue<?> v : balanceSettings()) resetToDefault(v);
        CONFIG_VERSION.set(BALANCE_VERSION);
        SPEC.save();
    }

    private static <T> void resetToDefault(ModConfigSpec.ConfigValue<T> v) { v.set(v.getDefault()); }

    private Config() {}
}
