package com.zombietakeover.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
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

import java.util.EnumSet;
import java.util.UUID;

/** An infected human. Follows its zombie player's orders and attacks people. */
public class ZombieFollower extends PathfinderMob {
    public enum Order { FOLLOW, HOLD, CHARGE }

    private @Nullable UUID owner;
    private Order order = Order.FOLLOW;
    private @Nullable BlockPos orderPos;

    public ZombieFollower(EntityType<? extends ZombieFollower> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    public @Nullable UUID getOwner() { return owner; }

    public void setOwner(@Nullable UUID owner) { this.owner = owner; }

    public Order getOrder() { return order; }

    public @Nullable BlockPos getOrderPos() { return orderPos; }

    public void setOrder(Order order, @Nullable BlockPos pos) {
        this.order = order;
        this.orderPos = pos;
        if (order == Order.CHARGE) setTarget(null);
        getNavigation().stop();
    }

    @Nullable Player ownerPlayer() {
        return owner == null ? null : level().getPlayerByUUID(owner);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, false));
        goalSelector.addGoal(3, new OrderGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new HurtByTargetGoal(this, ZombieFollower.class) {
            @Override public boolean canUse() { return !(getLastHurtByMob() instanceof Player) && super.canUse(); }
        });
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, Sides::isHuman) {
            @Override public boolean canUse() { return order != Order.CHARGE && super.canUse(); }
        });
    }

    /** Walks to the owner (FOLLOW), back to the held spot (HOLD), or to the charge target (CHARGE). */
    private class OrderGoal extends Goal {
        OrderGoal() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override
        public boolean canUse() {
            if (getTarget() != null && order != Order.CHARGE) return false;
            return switch (order) {
                case FOLLOW -> { Player p = ownerPlayer(); yield p != null && distanceToSqr(p) > 25; }
                case HOLD, CHARGE -> orderPos != null && orderPos.distToCenterSqr(position()) > 9;
            };
        }

        @Override
        public boolean canContinueToUse() { return canUse() && !getNavigation().isDone(); }

        @Override
        public void start() { moveOn(); }

        @Override
        public void tick() { if (tickCount % 10 == 0) moveOn(); }

        private void moveOn() {
            double speed = order == Order.CHARGE ? 1.35 : 1.15;
            if (order == Order.FOLLOW) {
                Player p = ownerPlayer();
                if (p != null) getNavigation().moveTo(p, speed);
            } else if (orderPos != null) {
                getNavigation().moveTo(orderPos.getX() + 0.5, orderPos.getY(), orderPos.getZ() + 0.5, speed);
            }
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // A charge ends where it lands: hold that ground.
        if (!level().isClientSide && order == Order.CHARGE && orderPos != null && orderPos.distToCenterSqr(position()) <= 9) {
            order = Order.HOLD;
        }
    }

    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity other) {
        return other instanceof ZombieFollower || (other instanceof Player p && Sides.isZombie(p)) || super.isAlliedTo(other);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player p && Sides.isZombie(p)) return false; // no friendly fire from the leader
        return super.hurt(source, amount);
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
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putString("Order", order.name());
        if (orderPos != null) tag.put("OrderPos", NbtUtils.writeBlockPos(orderPos));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        try { order = Order.valueOf(tag.getString("Order")); } catch (IllegalArgumentException e) { order = Order.FOLLOW; }
        orderPos = NbtUtils.readBlockPos(tag, "OrderPos").orElse(null);
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    /** Spawns a freshly risen zombie where a person fell. */
    public static ZombieFollower rise(ServerLevel level, LivingEntity victim, @Nullable UUID owner) {
        ZombieFollower z = com.zombietakeover.registry.ModEntities.ZOMBIE_FOLLOWER.get().create(level);
        if (z == null) throw new IllegalStateException("could not create zombie follower");
        z.moveTo(victim.getX(), victim.getY(), victim.getZ(), victim.getYRot(), 0);
        z.setOwner(owner);
        z.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 4));
        level.addFreshEntity(z);
        return z;
    }
}
