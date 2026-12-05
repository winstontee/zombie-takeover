package com.zombietakeover.entity;

import com.zombietakeover.registry.ModEntities;
import com.zombietakeover.registry.ModItems;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A thrown pineapple: bursts on impact, hurting and knocking back everything nearby except the thrower's side. */
public class ThrownPineapple extends ThrowableItemProjectile {
    public static final double RADIUS = 3.0;

    public ThrownPineapple(EntityType<? extends ThrownPineapple> type, Level level) {
        super(type, level);
    }

    public ThrownPineapple(Level level, LivingEntity thrower) {
        super(ModEntities.PINEAPPLE.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() { return ModItems.PINEAPPLE.get(); }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel sl) {
            burst(sl, this, getOwner() instanceof LivingEntity l ? l : null, hit.getLocation());
            discard();
        }
    }

    /**
     * Damage falls off from 10 at the centre to 2 at the edge. Blocks and dropped items are untouched; the thrower
     * is never hurt, and the match's friendly-fire rule spares the thrower's teammates.
     */
    public static void burst(ServerLevel level, @Nullable Entity projectile, @Nullable LivingEntity owner, Vec3 at) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(RADIUS))) {
            if (e == owner || !e.isAlive()) continue;
            double d = e.position().distanceTo(at);
            if (d > RADIUS) continue;
            float damage = (float) (8 * (1 - d / RADIUS) + 2);
            if (e.hurt(level.damageSources().explosion(projectile, owner), damage)) {
                e.knockback(0.8, at.x - e.getX(), at.z - e.getZ());
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(ModItems.PINEAPPLE.get())), at.x, at.y + 0.3, at.z, 24, 0.6, 0.4, 0.6, 0.15);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8f, 1.4f);
    }
}
