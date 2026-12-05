package com.zombietakeover.entity;

import com.zombietakeover.match.Team;
import com.zombietakeover.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A furious cat let out of a sack. Attacks the nearest enemy of whoever released it, then bolts after 30 s. */
public class FeralCat extends PathfinderMob {
    public static final int LIFETIME = 600;
    private static final EntityDataAccessor<Integer> SIDE = SynchedEntityData.defineId(FeralCat.class, EntityDataSerializers.INT);

    public FeralCat(EntityType<? extends FeralCat> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.35)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    /** Lets a cat out at {@code at}, fighting for the thrower's side (humans unless the thrower is a zombie). */
    public static FeralCat release(ServerLevel level, LivingEntity thrower, Vec3 at) {
        FeralCat cat = ModEntities.FERAL_CAT.get().create(level);
        if (cat == null) throw new IllegalStateException("could not create feral cat");
        cat.setSide(Sides.isZombie(thrower) ? Team.ZOMBIE : Team.HUMAN);
        cat.moveTo(at.x, at.y, at.z, thrower.getYRot(), 0);
        level.addFreshEntity(cat);
        cat.playSound(SoundEvents.CAT_HISS, 1.0f, 1.0f);
        return cat;
    }

    public Team side() { return Team.values()[entityData.get(SIDE)]; }

    public void setSide(Team team) { entityData.set(SIDE, team.ordinal()); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SIDE, Team.HUMAN.ordinal());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.3f));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.4, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 2, false, false,
                e -> side() == Team.HUMAN ? Sides.isZombie(e) : Sides.isHuman(e)));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > LIFETIME) {
            ((ServerLevel) level()).sendParticles(ParticleTypes.POOF, getX(), getY() + 0.3, getZ(), 8, 0.3, 0.2, 0.3, 0.02);
            discard();
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.CAT_HISS; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.CAT_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.CAT_DEATH; }

    @Override
    public boolean canBeLeashed() { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Side", entityData.get(SIDE));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Side")) entityData.set(SIDE, tag.getInt("Side"));
    }

    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity other) {
        return other instanceof LivingEntity l && (side() == Team.HUMAN ? Sides.isHuman(l) : Sides.isZombie(l));
    }

}
