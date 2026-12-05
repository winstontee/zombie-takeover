package com.zombietakeover.registry;

import com.zombietakeover.ZombieTakeover;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = ZombieTakeover.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ZombieTakeover.MODID);

    public static final DeferredItem<com.zombietakeover.item.RifleItem> RIFLE = ITEMS.register("rifle", () -> new com.zombietakeover.item.RifleItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> BULLET = ITEMS.register("bullet", () -> new Item(new Item.Properties()));
    public static final DeferredItem<BlockItem> FOOD_CRATE = ITEMS.registerSimpleBlockItem(ModBlocks.FOOD_CRATE);
    public static final DeferredItem<BlockItem> AMMO_CRATE = ITEMS.registerSimpleBlockItem(ModBlocks.AMMO_CRATE);

    public static final DeferredItem<DeferredSpawnEggItem> CIVILIAN_EGG = ITEMS.register("civilian_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.CIVILIAN, 0x3a6ea5, 0xe0b48c, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> GUARD_EGG = ITEMS.register("guard_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.GUARD, 0x1d2b44, 0x4b5d2a, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> ZOMBIE_EGG = ITEMS.register("zombie_follower_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.ZOMBIE_FOLLOWER, 0x5d8a3a, 0x2f3f6b, new Item.Properties()));

    @SubscribeEvent
    public static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(CIVILIAN_EGG.get());
            event.accept(GUARD_EGG.get());
            event.accept(ZOMBIE_EGG.get());
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(FOOD_CRATE.get());
            event.accept(AMMO_CRATE.get());
        } else if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(RIFLE.get());
            event.accept(BULLET.get());
        }
    }

    private ModItems() {}
}
