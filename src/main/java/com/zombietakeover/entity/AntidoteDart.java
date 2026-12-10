package com.zombietakeover.entity;

import com.zombietakeover.match.MatchManager;
import com.zombietakeover.registry.ModEntities;
import com.zombietakeover.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Fired by the antidote turret. A zombie mob it hits turns back into a civilian, and a zombie player it hits is cured
 * back to the human side (just like drinking an antidote). Flies straight and passes through people and the turret.
 */
public class AntidoteDart extends ThrowableItemProjectile {
    public static final float PLAYER_DAMAGE = 4f;
    public static final int SLOW_TICKS = 60;

    public AntidoteDart(EntityType<? extends AntidoteDart> type, Level level) {
        super(type, level);
    }

    public AntidoteDart(Level level, LivingEntity shooter) {
        super(ModEntities.ANTIDOTE_DART.get(), shooter, level);
    }

    @Override
    protected Item getDefaultItem() { return ModItems.ANTIDOTE_DART.get(); }

    @Override
    protected double getDefaultGravity() { return 0.0; }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > 40) discard();
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        if (e instanceof AntidoteTurret) return false;
        if (e instanceof LivingEntity l && Sides.isHuman(l)) return false;
        return super.canHitEntity(e);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel sl) hitZombie(sl, this, hit.getEntity());
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide) discard();
    }

    /** What a dart does to what it hits. Public so the selftest can apply a hit directly. */
    public static void hitZombie(ServerLevel level, Entity dart, Entity hit) {
        if (hit instanceof ZombieFollower z && z.isAlive()) {
            Civilian c = z.convertTo(ModEntities.CIVILIAN.get(), false);
            if (c != null) {
                c.setVariant(level.getRandom().nextInt(Civilian.VARIANTS));
                MatchManager m = MatchManager.get(level);
                if (m != null) m.onDartCure();
            }
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, hit.getX(), hit.getY() + 1, hit.getZ(), 12, 0.3, 0.5, 0.3, 0.05);
            level.playSound(null, hit.getX(), hit.getY(), hit.getZ(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.HOSTILE, 0.7f, 1.2f);
        } else if (hit instanceof net.minecraft.server.level.ServerPlayer sp && Sides.isZombie(sp)
                && MatchManager.get(level) instanceof MatchManager m && m.cure(sp)) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, sp.getX(), sp.getY() + 1, sp.getZ(), 12, 0.3, 0.5, 0.3, 0.05);
            level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.PLAYERS, 0.7f, 1.2f);
        } else if (hit instanceof Player p && Sides.isZombie(p)) {
            // Outside a running match: just a sting.
            Entity owner = dart instanceof ThrowableItemProjectile t ? t.getOwner() : null;
            p.hurt(level.damageSources().thrown(dart, owner), PLAYER_DAMAGE);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, 1));
        }
    }
}
