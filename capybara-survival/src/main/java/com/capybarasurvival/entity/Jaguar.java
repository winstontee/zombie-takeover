package com.capybarasurvival.entity;

import com.capybarasurvival.entity.ai.HuntTargetGoal;
import com.capybarasurvival.entity.ai.StalkAndPounceGoal;
import com.capybarasurvival.rules.HuntRules;
import com.capybarasurvival.rules.PredatorKind;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;

/** The main threat: hunts on land and in the water, mostly at dusk and night. */
public class Jaguar extends Predator {
    public static final int GIVE_UP_TICKS = 400;

    public Jaguar(EntityType<? extends Jaguar> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0f);
        getNavigation().setCanFloat(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Predator.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    public PredatorKind kind() { return PredatorKind.JAGUAR; }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new StalkAndPounceGoal(this, 0.6, 1.15, 200, 100, SoundEvents.RAVAGER_ROAR));
        goalSelector.addGoal(6, new RandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HuntTargetGoal(this,
                m -> HuntRules.jaguarRange(HuntRules.isDaytime(m.level().getDayTime())), (m, t) -> true, GIVE_UP_TICKS));
    }

    @Override
    protected SoundEvent getAmbientSound() { return isStalking() || random.nextInt(4) != 0 ? null : SoundEvents.OCELOT_AMBIENT; }

    @Override
    public float getVoicePitch() { return 0.5f; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.OCELOT_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.OCELOT_DEATH; }
}
