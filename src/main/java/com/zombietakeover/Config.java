package com.zombietakeover;

import net.neoforged.neoforge.common.ModConfigSpec;

/** COMMON config: layout counts are needed at world generation, before any server config exists. */
public final class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue TIMER_MINUTES = B
            .comment("Match length in minutes.").defineInRange("timerMinutes", 20, 1, 240);
    public static final ModConfigSpec.IntValue STARTING_CIVILIANS = B
            .comment("Civilians spawned when a match starts.").defineInRange("startingCivilians", 120, 0, 1000);
    public static final ModConfigSpec.IntValue STARTING_GUARDS = B
            .comment("Guards spawned when a match starts.").defineInRange("startingGuards", 20, 0, 500);
    public static final ModConfigSpec.IntValue STARTING_ZOMBIES = B
            .comment("Roaming zombies at the city gates when a match starts.").defineInRange("startingZombies", 10, 0, 200);
    public static final ModConfigSpec.DoubleValue PLAYER_RIFLE_DAMAGE = B
            .comment("Damage per rifle shot fired by a human player.").defineInRange("playerRifleDamage", 6.0, 0.0, 100.0);
    public static final ModConfigSpec.IntValue SPAWN_MIN_PLAYER_DISTANCE = B
            .comment("Players spawn at least this many blocks from every other player, when there's room.").defineInRange("spawnMinPlayerDistance", 40, 0, 200);
    public static final ModConfigSpec.IntValue CIVILIAN_LOOT_CHANCE = B
            .comment("An unarmed civilian with no zombie near has a 1-in-N chance each tick to go search a chest for a weapon.").defineInRange("civilianLootChance", 20, 1, 10000);
    public static final ModConfigSpec.IntValue TURRET_INFECTIONS_TRIGGER = B
            .comment("The antidote turret comes online when this many people are infected within the window.").defineInRange("turretInfectionsTrigger", 5, 1, 100);
    public static final ModConfigSpec.IntValue TURRET_WINDOW_SECONDS = B
            .comment("The window, in seconds, that infections are counted over to switch the turret online.").defineInRange("turretWindowSeconds", 60, 5, 600);
    public static final ModConfigSpec.IntValue TURRET_ONLINE_SECONDS = B
            .comment("How long the turret fires once online.").defineInRange("turretOnlineSeconds", 150, 5, 600);
    public static final ModConfigSpec.IntValue TURRET_COOLDOWN_SECONDS = B
            .comment("How long the turret cools down before infections can switch it online again.").defineInRange("turretCooldownSeconds", 30, 0, 1200);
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
            .comment("Civilians per wave with every market standing (scaled down as markets fall).").defineInRange("waveSize", 4, 0, 100);
    public static final ModConfigSpec.IntValue GUARD_EVERY_N_WAVES = B
            .comment("A guard joins every Nth wave.").defineInRange("guardEveryNWaves", 3, 1, 100);
    public static final ModConfigSpec.DoubleValue GUARD_DAMAGE = B
            .comment("Damage per rifle shot.").defineInRange("guardDamage", 2.0, 0.0, 100.0);
    public static final ModConfigSpec.DoubleValue PLAYER_MAX_HEALTH = B
            .comment("Zombie player's max health (vanilla player is 20).").defineInRange("playerMaxHealth", 40.0, 1.0, 1024.0);
    public static final ModConfigSpec.DoubleValue PLAYER_ATTACK_BONUS = B
            .comment("Extra melee damage for the zombie player.").defineInRange("playerAttackBonus", 5.0, 0.0, 100.0);
    public static final ModConfigSpec.DoubleValue HEAL_PER_INFECTION = B
            .comment("Health the zombie player regains per infection.").defineInRange("healPerInfection", 4.0, 0.0, 100.0);

    public static final ModConfigSpec SPEC = B.build();

    private Config() {}
}
