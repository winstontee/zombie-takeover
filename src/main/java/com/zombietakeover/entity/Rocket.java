package com.zombietakeover.entity;

import com.zombietakeover.item.GunMath;
import com.zombietakeover.registry.ModEntities;
import com.zombietakeover.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A rocket: flies almost straight, passes people, bursts on a zombie or a wall. Hurts zombies only, breaks nothing. */
public class Rocket extends ThrowableItemProjectile {
    private static final int MAX_AGE = 100;

    public Rocket(EntityType<? extends Rocket> type, Level level) {
        super(type, level);
    }

    public Rocket(Level level, LivingEntity shooter) {
        super(ModEntities.ROCKET.get(), shooter, level);
    }

    @Override
    protected Item getDefaultItem() { return ModItems.ROCKET.get(); }

    @Override
    protected double getDefaultGravity() { return 0.005; }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && e instanceof LivingEntity l && Sides.isZombie(l);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 2, 0.05, 0.05, 0.05, 0.01);
            if (tickCount > MAX_AGE) {
                explode(sl, this, getOwner() instanceof LivingEntity l ? l : null, position());
                discard();
            }
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel sl && !isRemoved()) {
            explode(sl, this, getOwner() instanceof LivingEntity l ? l : null, hit.getLocation());
            discard();
        }
    }

    /** The blast: zombies within the radius take 16 at the centre down to 4 at the edge. Returns how many were hit. */
    public static int explode(ServerLevel level, @Nullable Entity rocket, @Nullable LivingEntity owner, Vec3 at) {
        int hit = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(GunMath.ROCKET_RADIUS + 1))) {
            if (e == owner || !e.isAlive() || !Sides.isZombie(e)) continue;
            float damage = GunMath.rocketDamage(e.getBoundingBox().getCenter().distanceTo(at) - e.getBbWidth() / 2);
            if (damage <= 0) continue;
            var src = owner == null ? level.damageSources().explosion(rocket, null) : level.damageSources().explosion(rocket, owner);
            if (e.hurt(src, damage)) {
                e.knockback(0.6, at.x - e.getX(), at.z - e.getZ());
                hit++;
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2f, 0.9f);
        return hit;
    }
}
