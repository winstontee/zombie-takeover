package com.zombietakeover.item;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Every gun has a 3D model in hand and keeps its 2D sprite in the inventory. Reads the generated resources. */
class GunAssetsTest {
    static final Path ASSETS = Path.of("src/main/resources/assets/zombietakeover");
    static final List<String> GUNS = List.of("rifle", "laser_gun", "pulse_smg", "plasma_shotgun", "railgun", "flamethrower",
            "freeze_ray", "minigun", "rocket_launcher", "tesla_gun", "auto_shotgun");

    @Test
    void everyGunHasA3dModelAndKeepsItsInventorySprite() throws Exception {
        assertTrue(Files.exists(ASSETS.resolve("textures/item/gun_palette.png")));
        for (String gun : GUNS) {
            String wrapper = Files.readString(ASSETS.resolve("models/item/" + gun + ".json"));
            assertTrue(wrapper.contains("neoforge:separate_transforms"), gun);
            assertTrue(wrapper.contains("\"zombietakeover:item/" + gun + "_3d\""), gun);
            assertTrue(wrapper.contains("\"zombietakeover:item/" + gun + "\""), gun + " keeps its 2D sprite for the inventory");
            assertTrue(Files.exists(ASSETS.resolve("textures/item/" + gun + ".png")), gun);

            String model = Files.readString(ASSETS.resolve("models/item/" + gun + "_3d.json"));
            long boxes = model.split("\"from\"", -1).length - 1;
            assertTrue(boxes >= 6, gun + " has only " + boxes + " boxes");
            assertTrue(model.contains("zombietakeover:item/gun_palette"), gun);
            assertTrue(model.contains("thirdperson_righthand") && model.contains("firstperson_righthand"), gun);
        }
    }

    /** Third person (NPCs, other players, F5) must point the barrel the same way as first person: forward. */
    @Test
    void thirdPersonPointsTheBarrelForwardLikeFirstPerson() throws Exception {
        for (String gun : GUNS) {
            String model = Files.readString(ASSETS.resolve("models/item/" + gun + "_3d.json"));
            for (String side : List.of("righthand", "lefthand"))
                assertEquals(rotation(model, "firstperson_" + side), rotation(model, "thirdperson_" + side), gun + " " + side);
        }
    }

    private static String rotation(String model, String key) {
        var m = java.util.regex.Pattern.compile("\"" + key + "\"\\s*:\\s*\\{\\s*\"rotation\"\\s*:\\s*\\[([^\\]]*)\\]").matcher(model);
        assertTrue(m.find(), key);
        return m.group(1).replaceAll("\\s", "");
    }

    @Test
    void everyGunInTheAmmoListHasAModel() {
        for (String gun : GUNS) assertNotEquals(AmmoKind.NONE, AmmoKind.of("zombietakeover:" + gun), gun);
    }
}
