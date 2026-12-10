package com.zombietakeover.entity;

import com.zombietakeover.entity.ai.HerdGoal;
import com.zombietakeover.match.MatchManager;
import com.zombietakeover.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;


/** An infected person. Drifts with the herd, and hunts anyone human it sees. */
public class ZombieFollower extends PathfinderMob {
    static final double ALERT_RADIUS = 16.0;
    static final double TURRET_SMASH_RANGE = 12.0;

    /** Wreckers go for market and depot crates first and only fight people who get right up close. */
    public boolean isWrecker() {
        return Fighters.picked(getUUID(), com.zombietakeover.Config.ZOMBIE_WRECKER_PERCENT.get(), Fighters.WRECKER_SALT);
    }
    private boolean alerted;

    public ZombieFollower(EntityType<? extends ZombieFollower> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        // Attributes are registered before configs load, so the configured speed is applied per zombie.
        if (!level.isClientSide) {
            var speed = getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.setBaseValue(com.zombietakeover.Config.ZOMBIE_SPEED.get());
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new com.zombietakeover.entity.ai.SmashCrateGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, false));
        goalSelector.addGoal(4, new HerdGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9, 0.05f));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new HurtByTargetGoal(this, ZombieFollower.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 5, true, false, Sides::isHuman));
        // While the antidote turret is firing, zombies close to it go smash it.
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AntidoteTurret.class, 10, true, false,
                t -> MatchManager.turretOnline(level()) && distanceTo(t) <= TURRET_SMASH_RANGE));
    }

    /**
     * Let go of a target that is gone, dead or no longer human (infected, cured to the other side), or of the
     * turret once it stops firing. Targets handed
     * over by a herd alert have no target goal to clear them, so without this the zombie would stand still for good.
     */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity t = getTarget();
        if (t == null) return;
        boolean keep = t instanceof AntidoteTurret ? MatchManager.turretOnline(level()) : Sides.isHuman(t);
        if (t.isRemoved() || !keep) setTarget(null);
    }

    /** When this zombie spots a person, idle herd-mates within 16 blocks go for them too (one hop, no chain). */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        boolean fresh = getTarget() == null && target != null;
        super.setTarget(target);
        if (!fresh || alerted || level().isClientSide || !Sides.isHuman(target)) return;
        for (ZombieFollower mate : level().getEntitiesOfClass(ZombieFollower.class, getBoundingBox().inflate(ALERT_RADIUS),
                z -> z != this && z.isAlive() && z.getTarget() == null)) {
            mate.alerted = true;
            mate.setTarget(target);
            mate.alerted = false;
        }
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.ZOMBIE_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ZOMBIE_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.ZOMBIE_DEATH; }

    @Override
    public int getAmbientSoundInterval() { return 240; }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    /** Spawns a freshly risen zombie where a person fell. */
    public static ZombieFollower rise(ServerLevel level, LivingEntity victim) {
        ZombieFollower z = ModEntities.ZOMBIE_FOLLOWER.get().create(level);
        if (z == null) throw new IllegalStateException("could not create zombie");
        z.moveTo(victim.getX(), victim.getY(), victim.getZ(), victim.getYRot(), 0);
        z.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4));
        level.addFreshEntity(z);
        return z;
    }
}
