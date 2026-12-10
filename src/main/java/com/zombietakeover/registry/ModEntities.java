package com.zombietakeover.registry;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.entity.Bullet;
import com.zombietakeover.entity.Civilian;
import com.zombietakeover.entity.Guard;
import com.zombietakeover.entity.ZombieFollower;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = ZombieTakeover.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ZombieTakeover.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Civilian>> CIVILIAN = ENTITIES.register("civilian",
            () -> EntityType.Builder.of(Civilian::new, MobCategory.CREATURE).sized(0.6f, 1.8f).clientTrackingRange(10).build("civilian"));
    public static final DeferredHolder<EntityType<?>, EntityType<Guard>> GUARD = ENTITIES.register("guard",
            () -> EntityType.Builder.of(Guard::new, MobCategory.CREATURE).sized(0.6f, 1.8f).clientTrackingRange(10).build("guard"));
    public static final DeferredHolder<EntityType<?>, EntityType<ZombieFollower>> ZOMBIE_FOLLOWER = ENTITIES.register("zombie_follower",
            () -> EntityType.Builder.of(ZombieFollower::new, MobCategory.CREATURE).sized(0.6f, 1.8f).clientTrackingRange(10).build("zombie_follower"));
    public static final DeferredHolder<EntityType<?>, EntityType<Bullet>> BULLET = ENTITIES.register("bullet",
            () -> EntityType.Builder.<Bullet>of(Bullet::new, MobCategory.MISC).sized(0.15f, 0.15f).clientTrackingRange(6).updateInterval(1).build("bullet"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.zombietakeover.entity.ThrownPineapple>> PINEAPPLE = ENTITIES.register("pineapple",
            () -> EntityType.Builder.<com.zombietakeover.entity.ThrownPineapple>of(com.zombietakeover.entity.ThrownPineapple::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f).clientTrackingRange(6).updateInterval(5).build("pineapple"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.zombietakeover.entity.Rocket>> ROCKET = ENTITIES.register("rocket",
            () -> EntityType.Builder.<com.zombietakeover.entity.Rocket>of(com.zombietakeover.entity.Rocket::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f).clientTrackingRange(8).updateInterval(1).build("rocket"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.zombietakeover.entity.FeralCat>> FERAL_CAT = ENTITIES.register("feral_cat",
            () -> EntityType.Builder.of(com.zombietakeover.entity.FeralCat::new, MobCategory.CREATURE).sized(0.6f, 0.7f).clientTrackingRange(8).build("feral_cat"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.zombietakeover.entity.AntidoteTurret>> ANTIDOTE_TURRET = ENTITIES.register("antidote_turret",
            () -> EntityType.Builder.of(com.zombietakeover.entity.AntidoteTurret::new, MobCategory.MISC).sized(1.0f, 1.2f).eyeHeight(1.0f)
                    .fireImmune().clientTrackingRange(10).build("antidote_turret"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.zombietakeover.entity.AntidoteDart>> ANTIDOTE_DART = ENTITIES.register("antidote_dart",
            () -> EntityType.Builder.<com.zombietakeover.entity.AntidoteDart>of(com.zombietakeover.entity.AntidoteDart::new, MobCategory.MISC)
                    .sized(0.2f, 0.2f).clientTrackingRange(6).updateInterval(1).build("antidote_dart"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.zombietakeover.entity.ThrownJunk>> THROWN_JUNK = ENTITIES.register("thrown_junk",
            () -> EntityType.Builder.<com.zombietakeover.entity.ThrownJunk>of(com.zombietakeover.entity.ThrownJunk::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).clientTrackingRange(6).updateInterval(5).build("thrown_junk"));

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(CIVILIAN.get(), Civilian.createAttributes().build());
        event.put(GUARD.get(), Guard.createAttributes().build());
        event.put(ZOMBIE_FOLLOWER.get(), ZombieFollower.createAttributes().build());
        event.put(FERAL_CAT.get(), com.zombietakeover.entity.FeralCat.createAttributes().build());
        event.put(ANTIDOTE_TURRET.get(), com.zombietakeover.entity.AntidoteTurret.createAttributes().build());
    }

    private ModEntities() {}
}
