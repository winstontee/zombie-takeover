package com.capybarasurvival.entity;

import com.capybarasurvival.entity.ai.HerdFleeGoal;
import com.capybarasurvival.entity.ai.RestInWaterGoal;
import com.capybarasurvival.entity.ai.StayWithHerdGoal;
import com.capybarasurvival.net.AlarmEvents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;

/** A wild capybara: grazes, rests in water, sticks with its herd, barks at predators and flees. */
public class WildCapybara extends Animal {
    public static final double ALARM_RANGE = 24, HERD_ALERT_RANGE = 16;
    public static final int BARK_COOLDOWN = 200;
    private static final EntityDataAccessor<Boolean> SITTING = SynchedEntityData.defineId(WildCapybara.class, EntityDataSerializers.BOOLEAN);

    private HerdFleeGoal flee; // built in registerGoals, which the Mob constructor calls before field initializers run
    private long barkReadyAt;

    public WildCapybara(EntityType<? extends WildCapybara> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        flee = new HerdFleeGoal(this);
        goalSelector.addGoal(1, flee);
        goalSelector.addGoal(4, new RestInWaterGoal(this));
        goalSelector.addGoal(5, new StayWithHerdGoal(this));
        goalSelector.addGoal(6, new RandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SITTING, false);
    }

    public boolean isSitting() { return entityData.get(SITTING); }

    public void setSitting(boolean sitting) { entityData.set(SITTING, sitting); }

    /** Run from {@code predator}: into water from a land predator, away from water from a water predator. */
    public void alarm(Predator predator) {
        setSitting(false);
        flee.fleeFrom(predator);
    }

    public boolean isFleeing() { return flee.isFleeing(); }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 20 != 0 || level().getGameTime() < barkReadyAt) return;
        AABB box = getBoundingBox().inflate(ALARM_RANGE);
        level().getEntitiesOfClass(Predator.class, box, p -> p.isAlive() && hasLineOfSight(p))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr))
                .ifPresent(this::bark);
    }

    /** Barks at {@code predator}: warns nearby players, and the herd around scatters. */
    public void bark(Predator predator) {
        long now = level().getGameTime();
        playSound(SoundEvents.FOX_SCREECH, 1.5f, 1.4f);
        for (WildCapybara mate : level().getEntitiesOfClass(WildCapybara.class, getBoundingBox().inflate(HERD_ALERT_RANGE))) {
            mate.barkReadyAt = now + BARK_COOLDOWN;
            mate.alarm(predator);
        }
        if (level() instanceof ServerLevel sl) AlarmEvents.warnPlayers(sl, this, predator);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof Predator p) alarm(p);
        return hurt;
    }

    @Override
    public boolean removeWhenFarAway(double distanceSq) { return distanceSq > 128 * 128; }

    @Override
    public boolean isFood(ItemStack stack) { return false; }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) { return null; }

    @Override
    protected SoundEvent getAmbientSound() { return random.nextInt(3) == 0 ? SoundEvents.PIG_AMBIENT : null; }

    @Override
    public float getVoicePitch() { return 0.6f; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PIG_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.PIG_DEATH; }
}
