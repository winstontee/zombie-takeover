package com.zombietakeover.entity;

import com.zombietakeover.Config;
import com.zombietakeover.match.MatchManager;
import com.zombietakeover.registry.ModItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Armed city guard: shoots zombies while the city has ammo, falls back to weak melee when it doesn't. */
public class Guard extends PathfinderMob implements RangedAttackMob {

    public Guard(EntityType<? extends Guard> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.RIFLE.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.0f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    private final com.zombietakeover.item.NpcMagazine magazine = new com.zombietakeover.item.NpcMagazine();

    private double ammo() {
        MatchManager m = MatchManager.get(level());
        return m == null ? 1.0 : m.state().ammoFraction();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, 30, 16.0f) {
            @Override public boolean canUse() { return ammo() > 0 && super.canUse(); }
            @Override public boolean canContinueToUse() { return ammo() > 0 && super.canContinueToUse(); }
        });
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true) {
            @Override public boolean canUse() { return ammo() <= 0 && super.canUse(); }
            @Override public boolean canContinueToUse() { return ammo() <= 0 && super.canContinueToUse(); }
        });
        goalSelector.addGoal(4, new com.zombietakeover.entity.ai.FollowLeaderGoal(this, 1.1));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new HurtByTargetGoal(this, Guard.class, Civilian.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, ZombieFollower.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true, e -> Sides.isZombie(e) && !MatchManager.shielded((Player) e)));
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (target instanceof Player p && MatchManager.shielded(p)) return;
        var r = magazine.attempt(com.zombietakeover.item.Gun.RIFLE, tickCount);
        if (r == com.zombietakeover.item.NpcMagazine.Result.STARTED_RELOAD) {
            level().playSound(null, getX(), getY(), getZ(), com.zombietakeover.registry.ModSounds.reload(), SoundSource.HOSTILE, 0.7f, 1.0f);
        }
        if (r != com.zombietakeover.item.NpcMagazine.Result.FIRE) return;
        magazine.spent();
        // Fewer depots standing means more jammed and empty magazines.
        if (random.nextDouble() > ammo()) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.HOSTILE, 0.6f, 1.4f);
            return;
        }
        Bullet bullet = new Bullet(level(), this, Config.GUARD_DAMAGE.get().floatValue());
        double dx = target.getX() - getX();
        double dy = target.getY(0.5) - bullet.getY();
        double dz = target.getZ() - getZ();
        bullet.shoot(dx, dy, dz, 2.6f, 4.0f);
        level().addFreshEntity(bullet);
        com.zombietakeover.item.GunFx.shot(level(), this, com.zombietakeover.item.Gun.RIFLE);
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    protected void populateDefaultEquipmentSlots(net.minecraft.util.RandomSource random, DifficultyInstance difficulty) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.RIFLE.get()));
    }

    /** Guards side with civilians and human players. */
    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity other) {
        return (other instanceof LivingEntity l && Sides.isHuman(l)) || super.isAlliedTo(other);
    }
}
