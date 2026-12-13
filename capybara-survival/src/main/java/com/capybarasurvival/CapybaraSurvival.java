package com.capybarasurvival;

import com.capybarasurvival.registry.ModWorldgen;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(CapybaraSurvival.MODID)
public final class CapybaraSurvival {
    public static final String MODID = "capybarasurvival";

    public CapybaraSurvival(IEventBus modBus, ModContainer container) {
        ModWorldgen.GENERATORS.register(modBus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
