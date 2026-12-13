package com.capybarasurvival.entity.ai;

import com.capybarasurvival.entity.Predator;
import com.capybarasurvival.world.WaterProximity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.function.Consumer;

/**
 * The water predators' hunt: lie still in the water (bubbles give it away), and when prey comes within reach, lunge
 * and bite. Out of the water with nothing to hunt, head back in. {@code onContact} is what a hit does.
 */
public class AmbushGoal extends Goal {
    public static final int STRIKE_COOLDOWN = 60, BUBBLE_EVERY = 40;
    private final Predator mob;
    private final double lungeSpeed;
    private final Consumer<LivingEntity> onContact;
    private int cooldown, bubbles, repath;

    public AmbushGoal(Predator mob, double lungeSpeed, Consumer<LivingEntity> onContact) {
        this.mob = mob;
        this.lungeSpeed = lungeSpeed;
        this.onContact = onContact;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() { return true; }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void tick() {
        cooldown--;
        LivingEntity t = mob.getTarget();
        if (t == null) {
            lieInWait();
            return;
        }
        mob.getLookControl().setLookAt(t, 30f, 30f);
        if (cooldown > 0) return;
        if (mob.isWithinMeleeAttackRange(t)) {
            mob.swing(InteractionHand.MAIN_HAND);
            onContact.accept(t);
            cooldown = STRIKE_COOLDOWN;
            return;
        }
        // Lunge: a burst of speed straight at the prey, in or out of the water.
        Vec3 d = t.position().add(0, t.getBbHeight() * 0.3, 0).subtract(mob.position());
        Vec3 v = d.normalize().scale(lungeSpeed);
        mob.setDeltaMovement(v.x, Math.max(v.y, mob.isInWater() ? v.y : 0.25), v.z);
        mob.getNavigation().moveTo(t, 1.5);
    }

    private void lieInWait() {
        if (mob.isInWater()) {
            mob.getNavigation().stop();
            if (++bubbles >= BUBBLE_EVERY && mob.level() instanceof ServerLevel sl) {
                bubbles = 0;
                sl.sendParticles(ParticleTypes.BUBBLE, mob.getX(), mob.getY() + 0.5, mob.getZ(), 4, 0.3, 0.1, 0.3, 0.02);
            }
            return;
        }
        if (--repath > 0) return;
        repath = 40;
        BlockPos w = WaterProximity.nearestWater(mob.level(), mob.blockPosition(), 8, 1);
        if (w != null) mob.getNavigation().moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, 1.0);
    }
}
