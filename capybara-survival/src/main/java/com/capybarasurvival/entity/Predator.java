package com.capybarasurvival.entity;

import com.capybarasurvival.player.CapybaraPlayer;
import com.capybarasurvival.rules.PredatorKind;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A jaguar, puma, caiman or anaconda. */
public abstract class Predator extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> STALKING = SynchedEntityData.defineId(Predator.class, EntityDataSerializers.BOOLEAN);
    private final Map<UUID, Long> ignoreUntil = new HashMap<>();
    private long stunnedUntil;

    protected Predator(EntityType<? extends Predator> type, Level level) { super(type, level); }

    public abstract PredatorKind kind();

    /** Prey: wild capybaras and capybara players. */
    public static boolean isPrey(LivingEntity e) {
        return e.isAlive() && (e instanceof WildCapybara || (e instanceof Player p && CapybaraPlayer.hasCapybaraBody(p)));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STALKING, false);
    }

    /** Crouched and creeping up: the renderer draws it low. */
    public boolean isStalking() { return entityData.get(STALKING); }

    public void setStalking(boolean stalking) { if (isStalking() != stalking) entityData.set(STALKING, stalking); }

    /** Leave this prey alone for a while (spotted, out-swum, or tired out). */
    public void ignore(LivingEntity prey, int ticks) {
        ignoreUntil.put(prey.getUUID(), level().getGameTime() + ticks);
        if (getTarget() == prey) setTarget(null);
        setStalking(false);
    }

    public boolean isIgnoring(LivingEntity prey) { return level().getGameTime() < ignoreUntil.getOrDefault(prey.getUUID(), 0L); }

    public void stun(int ticks) {
        stunnedUntil = level().getGameTime() + ticks;
        setTarget(null);
        getNavigation().stop();
    }

    public boolean isStunned() { return level().getGameTime() < stunnedUntil; }

    /** A stunned predator's AI doesn't run at all. */
    @Override
    protected boolean isImmobile() { return super.isImmobile() || isStunned(); }

    @Override
    public boolean removeWhenFarAway(double distanceSq) { return distanceSq > 128 * 128; }

    @Override
    public boolean shouldDespawnInPeaceful() { return true; }
}
