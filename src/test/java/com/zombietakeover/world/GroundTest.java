package com.zombietakeover.world;

import com.zombietakeover.city.CityLayout;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GroundTest {
    private static final Pattern LAYER = Pattern.compile("\"block\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"height\"\\s*:\\s*(\\d+)");

    @Test
    void groundLayersPutTheStreetAtFloorYWithRoomBelow() throws Exception {
        String json;
        try (var in = Objects.requireNonNull(getClass().getResourceAsStream("/data/zombietakeover/worldgen/world_preset/zombie_city.json"))) {
            json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        // Only the overworld's flat layers: the first "layers" array.
        int start = json.indexOf("\"layers\""), end = json.indexOf(']', start);
        var m = LAYER.matcher(json.substring(start, end));
        int y = -64, stone = 0;
        String top = null;
        while (m.find()) {
            top = m.group(1);
            int h = Integer.parseInt(m.group(2));
            if (top.equals("minecraft:stone")) stone += h;
            y += h;
        }
        assertEquals("minecraft:grass_block", top);
        assertEquals(CityLayout.FLOOR_Y, y, "the first air layer above the ground is the street level");
        assertTrue(stone >= 20, "room under the streets for sewers: " + stone + " stone layers");
    }
}
