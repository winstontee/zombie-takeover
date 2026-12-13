package com.capybarasurvival.entity;

import com.capybarasurvival.entity.ai.HuntTargetGoal;
import com.capybarasurvival.entity.ai.StalkAndPounceGoal;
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
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;

/** Hunts capybaras grazing far from water; never goes into water itself; gives up when spotted or tired. */
public class Puma extends Predator {
    public static final int GIVE_UP_TICKS = 100, SPOTTED_IGNORE = 600, SHORE_PACE_TICKS = 100;
    private int shoreTicks;

    public Puma(EntityType<? extends Puma> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, -1.0f);
        setPathfindingMalus(PathType.WATER_BORDER, 8.0f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Predator.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    public PredatorKind kind() { return PredatorKind.PUMA; }

    /** How far away this puma notices {@code t}: nothing within 12 blocks of water, sooner the further inland. */
    static boolean notices(Predator m, LivingEntity t) {
        double fromWater = WaterProximity.blocksFromWater(t.level(), t.blockPosition(), 32);
        return m.distanceTo(t) <= HuntRules.pumaNoticeRange(fromWater);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new StalkAndPounceGoal(this, 0.6, 1.2, 120, 200, SoundEvents.CAT_HISS));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HuntTargetGoal(this, m -> HuntRules.PUMA_MAX_RANGE, Puma::notices, GIVE_UP_TICKS));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity t = getTarget();
        if (t == null) {
            shoreTicks = 0;
            return;
        }
        // Spotted while creeping up: give up on this one.
        if (isStalking() && distanceTo(t) < 16 && StalkAndPounceGoal.spottedBy(this, t)) {
            ignore(t, SPOTTED_IGNORE);
            return;
        }
        // Prey in the water: pace the shore a few seconds, then leave.
        if (t.isInWater()) {
            if (++shoreTicks > SHORE_PACE_TICKS) ignore(t, SPOTTED_IGNORE);
        } else {
            shoreTicks = 0;
        }
    }

    @Override
    protected SoundEvent getAmbientSound() { return isStalking() || random.nextInt(4) != 0 ? null : SoundEvents.CAT_STRAY_AMBIENT; }

    @Override
    public float getVoicePitch() { return 0.6f; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.CAT_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.CAT_DEATH; }
}
