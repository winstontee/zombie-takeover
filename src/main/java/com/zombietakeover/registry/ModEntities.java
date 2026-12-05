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

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(CIVILIAN.get(), Civilian.createAttributes().build());
        event.put(GUARD.get(), Guard.createAttributes().build());
        event.put(ZOMBIE_FOLLOWER.get(), ZombieFollower.createAttributes().build());
    }

    private ModEntities() {}
}
