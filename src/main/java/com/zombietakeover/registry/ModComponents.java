package com.zombietakeover.registry;

import com.mojang.serialization.Codec;
import com.zombietakeover.ZombieTakeover;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ZombieTakeover.MODID);

    /** Shots left in a gun's magazine. Missing means full. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> MAG =
            COMPONENTS.registerComponentType("mag", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    private ModComponents() {}
}
