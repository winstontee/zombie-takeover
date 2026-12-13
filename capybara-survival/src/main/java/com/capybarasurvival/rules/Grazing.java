package com.capybarasurvival.rules;

import java.util.Map;
import java.util.Optional;

/** What a capybara can eat, how much it fills, and what's left of the plant. */
public final class Grazing {
    /** {@link Bite#replaceWith()} value meaning "remove only the top block of the stack" (sugar cane). */
    public static final String TOP = "TOP";
    public static final int CHEW_TICKS = 20;

    /** @param replaceWith a block id, or {@link #TOP} */
    public record Bite(int food, String replaceWith) {}

    private static final String AIR = "minecraft:air";
    private static final Map<String, Bite> TABLE = Map.of(
            "minecraft:short_grass", new Bite(1, AIR),
            "minecraft:fern", new Bite(1, AIR),
            "minecraft:tall_grass", new Bite(2, AIR),
            "minecraft:large_fern", new Bite(2, AIR),
            "minecraft:grass_block", new Bite(1, "minecraft:dirt"),
            "minecraft:seagrass", new Bite(1, "minecraft:water"),
            "minecraft:tall_seagrass", new Bite(1, "minecraft:water"),
            "minecraft:sugar_cane", new Bite(2, TOP),
            "minecraft:melon", new Bite(4, AIR),
            "minecraft:lily_pad", new Bite(1, AIR));

    private Grazing() {}

    public static Optional<Bite> bite(String blockId) { return Optional.ofNullable(TABLE.get(blockId)); }
}
