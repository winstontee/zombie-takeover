package com.zombietakeover.entity;

import com.zombietakeover.match.MatchManager;
import com.zombietakeover.match.Momentum;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * The antidote machine gun in the middle of the plaza. It never moves. While the match says it's online it fires an
 * antidote dart at the nearest zombie it can see (within the configured range) every half second. Only zombies can damage it; once destroyed it's
 * gone for the match.
 */
public class AntidoteTurret extends Mob {
    public static final int FIRE_INTERVAL = 10;

    public AntidoteTurret(EntityType<? extends AntidoteTurret> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setPersistenceRequired();
        setCustomNameVisible(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 150.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    /** Sets health from config: attributes are registered before configs load. */
    public void setUp(double maxHealth) {
        var attr = getAttribute(Attributes.MAX_HEALTH);
        if (attr != null) attr.setBaseValue(maxHealth);
        setHealth((float) maxHealth);
        showHealth();
    }

    private void showHealth() {
        setCustomName(Component.translatable("entity.zombietakeover.antidote_turret.health",
                (int) Math.ceil(getHealth()), (int) getMaxHealth()));
    }

    /** Only zombies (players and mobs) can damage it; /kill and the void still work. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean byZombie = source.getEntity() instanceof LivingEntity l && Sides.isZombie(l);
        if (!byZombie && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide) {
            showHealth();
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.5f, 1.6f);
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel sl) {
            MatchManager m = MatchManager.get(sl);
            if (m != null) m.onTurretDestroyed();
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.0f, 0.8f);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel sl) || tickCount % FIRE_INTERVAL != 0) return;
        MatchManager m = MatchManager.get(sl);
        if (m == null || m.turretPhase() != Momentum.Phase.ONLINE) return;
        LivingEntity target = nearestZombie();
        if (target != null) fireAt(target);
    }

    private @Nullable LivingEntity nearestZombie() {
        double range = com.zombietakeover.Config.TURRET_RANGE.get();
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range),
                        e -> Sides.isZombie(e) && distanceTo(e) <= range && hasLineOfSight(e))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    public void fireAt(LivingEntity target) {
        lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
        yHeadRot = getYRot();
        yBodyRot = getYRot();
        AntidoteDart dart = new AntidoteDart(level(), this);
        dart.setPos(getX(), getEyeY() - 0.1, getZ());
        Vec3 to = target.getBoundingBox().getCenter().subtract(dart.position());
        dart.shoot(to.x, to.y, to.z, 2.5f, 1.0f);
        level().addFreshEntity(dart);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.HOSTILE, 0.6f, 1.6f);
    }

    // Bolted to the ground.
    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity entity) { }

    @Override
    public boolean canBeLeashed() { return false; }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    protected boolean shouldDropLoot() { return false; }
}
