package com.capybarasurvival.entity.ai;

import com.capybarasurvival.entity.Predator;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * The big cats' hunt: creep up crouched until 10 blocks out, then sprint, pounce and bite. A sprint lasts at most
 * {@code maxSprintTicks}; after that the cat is spent and leaves this prey alone for {@code restTicks}.
 */
public class StalkAndPounceGoal extends Goal {
    public static final double POUNCE_DISTANCE = 10;
    private final Predator mob;
    private final double stalkSpeed, sprintSpeed;
    private final int maxSprintTicks, restTicks;
    private final SoundEvent growl;
    private int sprintTicks, attackCooldown, leapCooldown, repath;
    private boolean sprinting;

    public StalkAndPounceGoal(Predator mob, double stalkSpeed, double sprintSpeed, int maxSprintTicks, int restTicks, SoundEvent growl) {
        this.mob = mob;
        this.stalkSpeed = stalkSpeed;
        this.sprintSpeed = sprintSpeed;
        this.maxSprintTicks = maxSprintTicks;
        this.restTicks = restTicks;
        this.growl = growl;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() { return mob.getTarget() != null && mob.getTarget().isAlive(); }

    @Override
    public void start() {
        sprinting = false;
        sprintTicks = 0;
        repath = 0;
    }

    @Override
    public void stop() {
        mob.setStalking(false);
        mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void tick() {
        LivingEntity t = mob.getTarget();
        if (t == null) return;
        mob.getLookControl().setLookAt(t, 30f, 30f);
        double dist = mob.distanceTo(t);
        if (!sprinting && dist <= POUNCE_DISTANCE) {
            sprinting = true;
            mob.playSound(growl, 1.5f, 0.6f);
        }
        mob.setStalking(!sprinting);
        if (sprinting && ++sprintTicks > maxSprintTicks) {
            mob.ignore(t, restTicks);
            return;
        }
        if (--repath <= 0) {
            repath = sprinting ? 4 : 10;
            mob.getNavigation().moveTo(t, sprinting ? sprintSpeed : stalkSpeed);
        }
        if (sprinting && --leapCooldown <= 0 && dist < 4 && dist > 1.5 && mob.onGround()) {
            leapCooldown = 40;
            Vec3 d = t.position().subtract(mob.position()).normalize();
            mob.setDeltaMovement(d.x * 0.8, 0.4, d.z * 0.8);
        }
        if (--attackCooldown <= 0 && mob.isWithinMeleeAttackRange(t)) {
            attackCooldown = 20;
            mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            mob.doHurtTarget(t);
        }
    }

    /** Whether a player looking along their view is looking straight at the cat. */
    public static boolean spottedBy(Predator mob, LivingEntity t) {
        if (!(t instanceof Player)) return false;
        Vec3 look = t.getViewVector(1f), to = mob.getEyePosition().subtract(t.getEyePosition());
        return com.capybarasurvival.rules.HuntRules.isSpotted(new double[]{look.x, look.y, look.z}, new double[]{to.x, to.y, to.z});
    }
}
