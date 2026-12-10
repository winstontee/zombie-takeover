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
    public static final DeferredItem<com.zombietakeover.item.PineappleItem> PINEAPPLE = ITEMS.register("pineapple",
            () -> new com.zombietakeover.item.PineappleItem(new Item.Properties().stacksTo(4)));
    public static final DeferredItem<com.zombietakeover.item.FeralCatItem> FERAL_CAT = ITEMS.register("feral_cat",
            () -> new com.zombietakeover.item.FeralCatItem(new Item.Properties().stacksTo(4)));
    public static final DeferredItem<com.zombietakeover.item.FryingPanItem> FRYING_PAN = ITEMS.register("frying_pan",
            () -> new com.zombietakeover.item.FryingPanItem(net.minecraft.world.item.Tiers.STONE, new Item.Properties().attributes(
                    net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.STONE, 2, -2.6f).withModifierAdded(
                            net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_KNOCKBACK,
                            new net.minecraft.world.entity.ai.attributes.AttributeModifier(ZombieTakeover.id("frying_pan_knockback"), 1.5,
                                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),
                            net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND))));
    public static final DeferredItem<com.zombietakeover.item.AntidoteItem> ANTIDOTE = ITEMS.register("antidote",
            () -> new com.zombietakeover.item.AntidoteItem(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<Item> ANTIDOTE_DART = ITEMS.register("antidote_dart", () -> new Item(new Item.Properties()));
    public static final DeferredItem<com.zombietakeover.item.LaserGunItem> LASER_GUN = ITEMS.register("laser_gun",
            () -> new com.zombietakeover.item.LaserGunItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredItem<com.zombietakeover.item.PulseSmgItem> PULSE_SMG = ITEMS.register("pulse_smg",
            () -> new com.zombietakeover.item.PulseSmgItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredItem<Item> ENERGY_CELL = ITEMS.register("energy_cell", () -> new Item(new Item.Properties()));
    public static final DeferredItem<com.zombietakeover.item.PlasmaShotgunItem> PLASMA_SHOTGUN = ITEMS.register("plasma_shotgun",
            () -> new com.zombietakeover.item.PlasmaShotgunItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredItem<com.zombietakeover.item.RailgunItem> RAILGUN = ITEMS.register("railgun",
            () -> new com.zombietakeover.item.RailgunItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final DeferredItem<com.zombietakeover.item.FlamethrowerItem> FLAMETHROWER = ITEMS.register("flamethrower",
            () -> new com.zombietakeover.item.FlamethrowerItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredItem<com.zombietakeover.item.FreezeRayItem> FREEZE_RAY = ITEMS.register("freeze_ray",
            () -> new com.zombietakeover.item.FreezeRayItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    // Level 2 guns, from the warehouse.
    public static final DeferredItem<com.zombietakeover.item.MinigunItem> MINIGUN = ITEMS.register("minigun",
            () -> new com.zombietakeover.item.MinigunItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final DeferredItem<com.zombietakeover.item.RocketLauncherItem> ROCKET_LAUNCHER = ITEMS.register("rocket_launcher",
            () -> new com.zombietakeover.item.RocketLauncherItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final DeferredItem<Item> ROCKET = ITEMS.register("rocket", () -> new Item(new Item.Properties()));
    public static final DeferredItem<com.zombietakeover.item.TeslaGunItem> TESLA_GUN = ITEMS.register("tesla_gun",
            () -> new com.zombietakeover.item.TeslaGunItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final DeferredItem<com.zombietakeover.item.AutoShotgunItem> AUTO_SHOTGUN = ITEMS.register("auto_shotgun",
            () -> new com.zombietakeover.item.AutoShotgunItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    // Junk: weak, but better than bare hands.
    public static final DeferredItem<com.zombietakeover.item.JunkItem> BASEBALL = ITEMS.register("baseball",
            () -> new com.zombietakeover.item.JunkItem(new Item.Properties().stacksTo(16), 3f, 0.6, 1.6f, false, 8));
    public static final DeferredItem<com.zombietakeover.item.JunkItem> ROCK = ITEMS.register("rock",
            () -> new com.zombietakeover.item.JunkItem(new Item.Properties().stacksTo(16), 2f, 0.3, 1.3f, false, 8));
    public static final DeferredItem<com.zombietakeover.item.JunkItem> TOMATO = ITEMS.register("tomato",
            () -> new com.zombietakeover.item.JunkItem(new Item.Properties().stacksTo(16), 1f, 0.1, 1.2f, true, 6));
    public static final DeferredItem<com.zombietakeover.item.JunkItem> COCONUT = ITEMS.register("coconut",
            () -> new com.zombietakeover.item.JunkItem(new Item.Properties().stacksTo(8), 4f, 0.5, 1.0f, true, 16));
    public static final DeferredItem<net.minecraft.world.item.SwordItem> BROOM = ITEMS.register("broom",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.WOOD, new Item.Properties().attributes(
                    net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.WOOD, 0, -2.2f).withModifierAdded(
                            net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_KNOCKBACK,
                            new net.minecraft.world.entity.ai.attributes.AttributeModifier(ZombieTakeover.id("broom_knockback"), 2.5,
                                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),
                            net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND))));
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
            event.accept(PINEAPPLE.get());
            event.accept(FERAL_CAT.get());
            event.accept(FRYING_PAN.get());
            event.accept(ANTIDOTE.get());
            event.accept(LASER_GUN.get());
            event.accept(PULSE_SMG.get());
            event.accept(ENERGY_CELL.get());
            event.accept(PLASMA_SHOTGUN.get());
            event.accept(RAILGUN.get());
            event.accept(FLAMETHROWER.get());
            event.accept(FREEZE_RAY.get());
            event.accept(MINIGUN.get());
            event.accept(ROCKET_LAUNCHER.get());
            event.accept(TESLA_GUN.get());
            event.accept(AUTO_SHOTGUN.get());
            event.accept(BASEBALL.get());
            event.accept(ROCK.get());
            event.accept(TOMATO.get());
            event.accept(COCONUT.get());
            event.accept(BROOM.get());
        }
    }

    private ModItems() {}
}
