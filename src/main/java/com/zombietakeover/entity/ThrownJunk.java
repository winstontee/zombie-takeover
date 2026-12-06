package com.zombietakeover.entity;

import com.zombietakeover.item.JunkItem;
import com.zombietakeover.registry.ModEntities;
import com.zombietakeover.registry.ModItems;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** A thrown baseball, rock or piece of fruit. */
public class ThrownJunk extends ThrowableItemProjectile {
    public ThrownJunk(EntityType<? extends ThrownJunk> type, Level level) { super(type, level); }

    public ThrownJunk(Level level, LivingEntity thrower) { super(ModEntities.THROWN_JUNK.get(), thrower, level); }

    @Override
    protected Item getDefaultItem() { return ModItems.ROCK.get(); }

    private JunkItem junk() {
        return getItem().getItem() instanceof JunkItem j ? j : ModItems.ROCK.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        JunkItem j = junk();
        if (hit.getEntity() instanceof LivingEntity target && target != getOwner()
                && target.hurt(damageSources().thrown(this, getOwner()), j.damage) && j.knockback > 0) {
            target.knockback(j.knockback, getX() - target.getX(), getZ() - target.getZ());
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel sl)) return;
        var at = hit.getLocation();
        if (junk().splats) {
            sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getItem()), at.x, at.y, at.z, 12, 0.2, 0.2, 0.2, 0.1);
            sl.playSound(null, at.x, at.y, at.z, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.7f, 1.2f);
        } else {
            // Drops back out of the hit, so it can be picked up and thrown again.
            ItemEntity dropped = new ItemEntity(sl, at.x - getDeltaMovement().x * 0.5, at.y, at.z - getDeltaMovement().z * 0.5, getItem().copyWithCount(1));
            dropped.setDeltaMovement(0, 0.1, 0);
            sl.addFreshEntity(dropped);
            sl.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 0.6f, 1.4f);
        }
        discard();
    }
}
