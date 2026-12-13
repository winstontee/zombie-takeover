package com.capybarasurvival.entity;

import com.capybarasurvival.rules.PredatorKind;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;

/** A jaguar, puma, caiman or anaconda. */
public abstract class Predator extends PathfinderMob {
    protected Predator(EntityType<? extends Predator> type, Level level) { super(type, level); }

    public abstract PredatorKind kind();

    @Override
    public boolean removeWhenFarAway(double distanceSq) { return distanceSq > 128 * 128; }

    @Override
    public boolean shouldDespawnInPeaceful() { return true; }
}
