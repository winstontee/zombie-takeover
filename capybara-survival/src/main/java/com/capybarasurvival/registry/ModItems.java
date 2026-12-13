package com.capybarasurvival.registry;

import com.capybarasurvival.CapybaraSurvival;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Spawn eggs, for creative-mode testing and screenshots. */
@EventBusSubscriber(modid = CapybaraSurvival.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CapybaraSurvival.MODID);

    public static final DeferredItem<DeferredSpawnEggItem> CAPYBARA_EGG = ITEMS.register("capybara_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.WILD_CAPYBARA, 0x8B5A2B, 0x5C3A1E, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> JAGUAR_EGG = ITEMS.register("jaguar_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.JAGUAR, 0xD9A441, 0x1E1A14, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> PUMA_EGG = ITEMS.register("puma_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.PUMA, 0xC19A6B, 0xEDE0C8, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> CAIMAN_EGG = ITEMS.register("caiman_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.CAIMAN, 0x4F5A2E, 0x2B2F1A, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> ANACONDA_EGG = ITEMS.register("anaconda_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.ANACONDA, 0x4B6B2A, 0x101208, new Item.Properties()));

    @SubscribeEvent
    public static void tabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            ITEMS.getEntries().forEach(e -> event.accept(e.get()));
        }
    }

    private ModItems() {}
}
