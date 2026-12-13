package com.zombietakeover.registry;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.item.Gun;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

/** One original shot sound per gun (made by tools/gen_gun_sounds.py). */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ZombieTakeover.MODID);
    private static final Map<Gun, DeferredHolder<SoundEvent, SoundEvent>> SHOTS = new EnumMap<>(Gun.class);

    static {
        for (Gun g : Gun.values()) {
            SHOTS.put(g, SOUNDS.register(g.soundName(), () -> SoundEvent.createVariableRangeEvent(ZombieTakeover.id(g.soundName()))));
        }
    }

    private static final DeferredHolder<SoundEvent, SoundEvent> RELOAD =
            SOUNDS.register("gun.reload", () -> SoundEvent.createVariableRangeEvent(ZombieTakeover.id("gun.reload")));

    private ModSounds() {}

    public static SoundEvent reload() { return RELOAD.get(); }

    public static SoundEvent shot(Gun gun) { return SHOTS.get(gun).get(); }
}
