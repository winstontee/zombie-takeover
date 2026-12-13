package com.capybarasurvival.registry;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.entity.WildCapybara;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = CapybaraSurvival.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, CapybaraSurvival.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<WildCapybara>> WILD_CAPYBARA = ENTITIES.register("capybara",
            () -> EntityType.Builder.of(WildCapybara::new, MobCategory.CREATURE).sized(0.9f, 0.9f).eyeHeight(0.7f)
                    .clientTrackingRange(10).build("capybara"));

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(WILD_CAPYBARA.get(), WildCapybara.createAttributes().build());
    }

    private ModEntities() {}
}
