package com.capybarasurvival;

import com.capybarasurvival.entity.Predator;
import com.capybarasurvival.registry.ModEntities;
import com.capybarasurvival.registry.ModItems;
import com.capybarasurvival.registry.ModWorldgen;
import com.capybarasurvival.rules.DeathCause;
import com.capybarasurvival.run.Respawn;
import com.capybarasurvival.run.RunEvents;
import com.capybarasurvival.spawn.HerdSpawner;
import java.util.Optional;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(CapybaraSurvival.MODID)
public final class CapybaraSurvival {
    public static final String MODID = "capybarasurvival";
    public static final Logger LOG = LogUtils.getLogger();

    public CapybaraSurvival(IEventBus modBus, ModContainer container) {
        ModWorldgen.GENERATORS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        Respawn.ensureHerd = HerdSpawner::ensureHerdSoon;
        RunEvents.grabState = com.capybarasurvival.player.Grab::state;
        RunEvents.predatorCause = s -> s.getEntity() instanceof Predator p ? Optional.of(DeathCause.of(p.kind())) : Optional.empty();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
