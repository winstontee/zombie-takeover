package com.capybarasurvival.entity;

import com.capybarasurvival.entity.ai.AmbushGoal;
import com.capybarasurvival.entity.ai.HuntTargetGoal;
import com.capybarasurvival.rules.HuntRules;
import com.capybarasurvival.rules.PredatorKind;
import com.capybarasurvival.world.WaterProximity;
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

/** Lies still in rivers and swamps and lunges at anything in the water within 6 blocks, or at the bank within 3. */
public class Caiman extends Predator {
    public static final int GIVE_UP_TICKS = 80;

    public Caiman(EntityType<? extends Caiman> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Predator.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.12)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0)
                .add(Attributes.ARMOR, 4.0);
    }

    @Override
    public PredatorKind kind() { return PredatorKind.CAIMAN; }

    static boolean canStrike(Predator m, LivingEntity t) {
        double fromWater = t.isInWater() ? 0 : WaterProximity.blocksFromWater(t.level(), t.blockPosition(), 4);
        return HuntRules.caimanCanStrike(t.isInWater(), m.distanceTo(t), fromWater);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new AmbushGoal(this, 0.9, this::doHurtTarget));
        targetSelector.addGoal(1, new HuntTargetGoal(this, m -> HuntRules.CAIMAN_WATER_STRIKE, Caiman::canStrike, GIVE_UP_TICKS, false) {
            @Override
            public boolean canContinueToUse() { return super.canContinueToUse() && canStrike(Caiman.this, Caiman.this.getTarget()); }
        });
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
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.TURTLE_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.TURTLE_DEATH; }

    @Override
    public float getVoicePitch() { return 0.5f; }
}
