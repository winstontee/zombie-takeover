package com.zombietakeover.entity;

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
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

/** An infected person. Roams the streets on its own and hunts anyone human. */
public class ZombieFollower extends PathfinderMob {
    static final double SEARCH_RADIUS = 64.0;

    public ZombieFollower(EntityType<? extends ZombieFollower> type, Level level) {
        super(type, level);
        setPersistenceRequired();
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
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, false));
        goalSelector.addGoal(4, new SearchGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9, 0.05f));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new HurtByTargetGoal(this, ZombieFollower.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 5, true, false, Sides::isHuman));
    }

    /** Every few seconds with nobody in sight, shamble toward someone further away. */
    private class SearchGoal extends Goal {
        private @Nullable LivingEntity quarry;
        private int ticks;

        SearchGoal() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override
        public boolean canUse() {
            if (getTarget() != null || random.nextInt(80) != 0) return false;
            List<LivingEntity> people = level().getEntitiesOfClass(LivingEntity.class,
                    new AABB(blockPosition()).inflate(SEARCH_RADIUS), Sides::isHuman);
            if (people.isEmpty()) return false;
            quarry = people.get(random.nextInt(people.size()));
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return quarry != null && quarry.isAlive() && getTarget() == null && ticks < 300 && distanceToSqr(quarry) > 100;
        }

        @Override
        public void start() {
            ticks = 0;
            if (quarry != null) getNavigation().moveTo(quarry, 1.0);
        }

        @Override
        public void tick() {
            if (++ticks % 40 == 0 && quarry != null) getNavigation().moveTo(quarry, 1.0);
        }

        @Override
        public void stop() {
            quarry = null;
            getNavigation().stop();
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
