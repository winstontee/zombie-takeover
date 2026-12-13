package com.zombietakeover;

import com.zombietakeover.registry.ModBlocks;
import com.zombietakeover.registry.ModEntities;
import com.zombietakeover.registry.ModItems;
import com.zombietakeover.registry.ModWorldgen;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(ZombieTakeover.MODID)
public final class ZombieTakeover {
    public static final String MODID = "zombietakeover";

    public ZombieTakeover(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        modBus.addListener(Config::onLoad);
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModWorldgen.GENERATORS.register(modBus);
        com.zombietakeover.registry.ModSounds.SOUNDS.register(modBus);
        com.zombietakeover.registry.ModComponents.COMPONENTS.register(modBus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
