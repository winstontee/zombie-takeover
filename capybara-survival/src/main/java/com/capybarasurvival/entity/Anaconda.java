package com.capybarasurvival.entity;

import com.capybarasurvival.entity.ai.AmbushGoal;
import com.capybarasurvival.entity.ai.HuntTargetGoal;
import com.capybarasurvival.player.CapybaraPlayer;
import com.capybarasurvival.player.Grab;
import com.capybarasurvival.rules.PredatorKind;
import com.capybarasurvival.world.WaterProximity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;

/** Hides in swamp water and reeds and lunges within 4 blocks. A capybara player it catches is held and squeezed. */
public class Anaconda extends Predator {
    public static final double STRIKE_RANGE = 4, BANK_DISTANCE = 2;
    public static final int GIVE_UP_TICKS = 60;

    public Anaconda(EntityType<? extends Anaconda> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Predator.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 26.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.12)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    public PredatorKind kind() { return PredatorKind.ANACONDA; }

    /** Prey within 4 blocks that's in the water or at its edge. */
    public static boolean canStrike(Predator m, LivingEntity t) {
        if (m.distanceTo(t) > STRIKE_RANGE) return false;
        return t.isInWater() || WaterProximity.blocksFromWater(t.level(), t.blockPosition(), 3) <= BANK_DISTANCE;
    }

    public boolean isHolding() { return Grab.holder(this); }

    /** Client only: body yaw over the last {@link #TRAIL} ticks, newest first, so the drawn body follows the head. */
    public static final int TRAIL = 32;
    public final float[] yawTrail = new float[TRAIL];
    private boolean trailStarted;

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        if (!trailStarted) {
            java.util.Arrays.fill(yawTrail, yBodyRot);
            trailStarted = true;
        }
        System.arraycopy(yawTrail, 0, yawTrail, 1, TRAIL - 1);
        yawTrail[0] = yBodyRot;
    }

    /** What a lunge that connects does: grab a capybara player, bite anything else. */
    public void strike(LivingEntity t) {
        if (t instanceof ServerPlayer p && CapybaraPlayer.hasCapybaraBody(p)) Grab.start(p, this);
        else doHurtTarget(t);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new AmbushGoal(this, 0.8, this::strike) {
            @Override
            public boolean canUse() { return !isHolding(); }

            @Override
            public boolean canContinueToUse() { return !isHolding(); }
        });
        targetSelector.addGoal(1, new HuntTargetGoal(this, m -> STRIKE_RANGE, Anaconda::canStrike, GIVE_UP_TICKS, false));
    }

    @Override
    protected PathNavigation createNavigation(Level level) { return new AmphibiousPathNavigation(this, level); }

    @Override
    public boolean canDrownInFluidType(net.neoforged.neoforge.fluids.FluidType type) { return false; }

    @Override
    public boolean isPushedByFluid() { return false; }

    @Override
    protected SoundEvent getAmbientSound() { return null; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PARROT_IMITATE_SPIDER; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
}
