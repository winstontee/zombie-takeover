package com.capybarasurvival.registry;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.entity.Anaconda;
import com.capybarasurvival.entity.Caiman;
import com.capybarasurvival.entity.Jaguar;
import com.capybarasurvival.entity.Puma;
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

    public static final DeferredHolder<EntityType<?>, EntityType<Jaguar>> JAGUAR = ENTITIES.register("jaguar",
            () -> EntityType.Builder.of(Jaguar::new, MobCategory.CREATURE).sized(1.0f, 0.95f).eyeHeight(0.8f)
                    .clientTrackingRange(10).build("jaguar"));
    public static final DeferredHolder<EntityType<?>, EntityType<Puma>> PUMA = ENTITIES.register("puma",
            () -> EntityType.Builder.of(Puma::new, MobCategory.CREATURE).sized(0.9f, 0.9f).eyeHeight(0.75f)
                    .clientTrackingRange(10).build("puma"));

    public static final DeferredHolder<EntityType<?>, EntityType<Caiman>> CAIMAN = ENTITIES.register("caiman",
            () -> EntityType.Builder.of(Caiman::new, MobCategory.CREATURE).sized(1.2f, 0.6f).eyeHeight(0.45f)
                    .clientTrackingRange(10).build("caiman"));
    public static final DeferredHolder<EntityType<?>, EntityType<Anaconda>> ANACONDA = ENTITIES.register("anaconda",
            () -> EntityType.Builder.of(Anaconda::new, MobCategory.CREATURE).sized(1.0f, 0.5f).eyeHeight(0.35f)
                    .clientTrackingRange(10).build("anaconda"));

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(WILD_CAPYBARA.get(), WildCapybara.createAttributes().build());
        event.put(JAGUAR.get(), Jaguar.createAttributes().build());
        event.put(PUMA.get(), Puma.createAttributes().build());
        event.put(CAIMAN.get(), Caiman.createAttributes().build());
        event.put(ANACONDA.get(), Anaconda.createAttributes().build());
    }

    private ModEntities() {}
}
