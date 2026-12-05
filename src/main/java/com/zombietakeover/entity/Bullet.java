package com.zombietakeover.entity;

import com.zombietakeover.registry.ModEntities;
import com.zombietakeover.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Rifle round fired by guards. Passes through humans, hurts zombies, vanishes on blocks. */
public class Bullet extends ThrowableItemProjectile {
    private float damage = 3.0f;

    public Bullet(EntityType<? extends Bullet> type, Level level) {
        super(type, level);
    }

    public Bullet(Level level, LivingEntity shooter, float damage) {
        super(ModEntities.BULLET.get(), shooter, level);
        this.damage = damage;
    }

    @Override
    protected Item getDefaultItem() { return ModItems.BULLET.get(); }

    @Override
    protected double getDefaultGravity() { return 0.005; }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (target instanceof Guard || target instanceof Civilian) return false;
        if (target instanceof LivingEntity l && Sides.isHuman(l)) return false; // human players
        return super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        hit.getEntity().hurt(damageSources().mobProjectile(this, getOwner() instanceof LivingEntity l ? l : null), damage);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide) discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > 60) discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", damage);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = tag.getFloat("Damage");
    }
}
