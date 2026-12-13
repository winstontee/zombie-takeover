package com.zombietakeover.entity;

import com.zombietakeover.Config;
import com.zombietakeover.entity.ai.LootChestGoal;
import com.zombietakeover.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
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
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Set;

/**
 * An ordinary city dweller. Unarmed, they run from zombies and sometimes go looking through chests for a weapon.
 * Armed, they stand and fight until badly hurt.
 */
public class Civilian extends PathfinderMob implements RangedAttackMob {
    public static final int VARIANTS = 3;
    public static final double FIGHT_RANGE = 12.0;

    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(Civilian.class, EntityDataSerializers.INT);

    public enum Weapon { NONE, MELEE, RIFLE, BOW, PINEAPPLE, LASER, SMG, SHOTGUN, RAILGUN, FLAME, FREEZE, JUNK, MINIGUN, ROCKET, TESLA, AUTO_SHOTGUN }

    private int ammo;
    private final com.zombietakeover.item.NpcMagazine magazine = new com.zombietakeover.item.NpcMagazine();
    private int lootChance = -1;
    private final Set<Long> searched = new HashSet<>();

    public Civilian(EntityType<? extends Civilian> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setDropChance(EquipmentSlot.MAINHAND, 2.0f); // > 1: always dropped, undamaged
        setDropChance(EquipmentSlot.OFFHAND, 2.0f);
        for (EquipmentSlot slot : ARMOUR) setDropChance(slot, 2.0f);
        // Fighters are tougher. A civilian loaded from a save gets its saved health back afterwards.
        if (!level.isClientSide && fighter()) {
            var health = getAttribute(Attributes.MAX_HEALTH);
            float max = Config.FIGHTER_HEALTH.get().floatValue();
            if (health != null) health.setBaseValue(max);
            setHealth(max);
        }
    }

    @Override
    public void tick() {
        super.tick();
        int every = Config.CIVILIAN_RECOVER_SECONDS.get() * 20;
        if (level().isClientSide || every <= 0 || !isAlive() || tickCount % every != 0 || getHealth() >= getMaxHealth()) return;
        boolean safe = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FIGHT_RANGE), Sides::isZombie).isEmpty();
        if (safe) heal(1f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ATTACK_DAMAGE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 32.0); // path budget is 16 nodes per block of range: enough to find the stairs
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, 0);
    }

    public int getVariant() { return entityData.get(VARIANT); }

    public void setVariant(int v) { entityData.set(VARIANT, Math.floorMod(v, VARIANTS)); }

    // ------------------------------------------------------------------ weapons

    public static Weapon kindOf(ItemStack stack) {
        if (stack.is(ModItems.MINIGUN.get())) return Weapon.MINIGUN;
        if (stack.is(ModItems.ROCKET_LAUNCHER.get())) return Weapon.ROCKET;
        if (stack.is(ModItems.TESLA_GUN.get())) return Weapon.TESLA;
        if (stack.is(ModItems.AUTO_SHOTGUN.get())) return Weapon.AUTO_SHOTGUN;
        if (stack.is(ModItems.LASER_GUN.get())) return Weapon.LASER;
        if (stack.is(ModItems.PULSE_SMG.get())) return Weapon.SMG;
        if (stack.is(ModItems.PLASMA_SHOTGUN.get())) return Weapon.SHOTGUN;
        if (stack.is(ModItems.RAILGUN.get())) return Weapon.RAILGUN;
        if (stack.is(ModItems.FLAMETHROWER.get())) return Weapon.FLAME;
        if (stack.is(ModItems.FREEZE_RAY.get())) return Weapon.FREEZE;
        if (stack.getItem() instanceof com.zombietakeover.item.JunkItem) return Weapon.JUNK;
        if (stack.is(ModItems.RIFLE.get())) return Weapon.RIFLE;
        if (stack.is(Items.BOW)) return Weapon.BOW;
        if (stack.is(ModItems.PINEAPPLE.get())) return Weapon.PINEAPPLE;
        if (stack.getItem() instanceof SwordItem || stack.getItem() instanceof AxeItem) return Weapon.MELEE;
        return Weapon.NONE;
    }

    public Weapon weapon() {
        Weapon w = kindOf(getMainHandItem());
        return usesAmmo(w) && ammo <= 0 ? Weapon.NONE : w;
    }

    public boolean armed() { return weapon() != Weapon.NONE; }

    /** Guns and bows need ammo: bullets, arrows or energy cells. */
    public static boolean usesAmmo(Weapon w) {
        return w == Weapon.RIFLE || w == Weapon.BOW || usesCells(w);
    }

    /** The futuristic guns all run on energy cells. */
    public static boolean usesCells(Weapon w) {
        return w == Weapon.LASER || w == Weapon.SMG || w == Weapon.SHOTGUN || w == Weapon.RAILGUN || w == Weapon.FLAME || w == Weapon.FREEZE
                || w == Weapon.MINIGUN || w == Weapon.ROCKET || w == Weapon.TESLA || w == Weapon.AUTO_SHOTGUN;
    }

    /** Thrown from the stack in hand, so the stack is the ammo. */
    public static boolean thrown(Weapon w) {
        return w == Weapon.PINEAPPLE || w == Weapon.JUNK;
    }

    static final EquipmentSlot[] ARMOUR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** A fighter keeps searching chests until it has a weapon and all four pieces of armour. */
    public boolean wantsGear() {
        if (!fighter()) return false;
        if (!armed()) return true;
        for (EquipmentSlot slot : ARMOUR) if (getItemBySlot(slot).isEmpty()) return true;
        return false;
    }

    private static float armourValue(ItemStack s) {
        return s.getItem() instanceof net.minecraft.world.item.ArmorItem a ? a.getDefense() + a.getToughness() / 10f : 0f;
    }

    /** Wears {@code piece} if it is armour that beats what this civilian has on in that slot; returns true if worn. */
    public boolean tryWear(ItemStack piece) {
        if (!(piece.getItem() instanceof net.minecraft.world.item.ArmorItem a)) return false;
        EquipmentSlot slot = a.getEquipmentSlot();
        ItemStack worn = getItemBySlot(slot);
        if (armourValue(piece) <= armourValue(worn)) return false;
        if (!worn.isEmpty()) spawnAtLocation(worn);
        setItemSlot(slot, piece);
        return true;
    }

    /**
     * How good a weapon is: a gun beats a bow beats any melee weapon beats a pineapple; among melee weapons the
     * better material wins and the frying pan comes last. A gun or bow with no ammo is worth nothing.
     */
    public static int scoreOf(ItemStack s, boolean hasAmmo) {
        return switch (kindOf(s)) {
            case MINIGUN -> hasAmmo ? 72 : 0;
            case ROCKET -> hasAmmo ? 70 : 0;
            case TESLA -> hasAmmo ? 68 : 0;
            case AUTO_SHOTGUN -> hasAmmo ? 66 : 0;
            case RAILGUN -> hasAmmo ? 65 : 0;
            case LASER -> hasAmmo ? 60 : 0;
            case SHOTGUN -> hasAmmo ? 58 : 0;
            case FLAME -> hasAmmo ? 52 : 0;
            case FREEZE -> hasAmmo ? 45 : 0;
            case SMG -> hasAmmo ? 55 : 0;
            case RIFLE -> hasAmmo ? 50 : 0;
            case BOW -> hasAmmo ? 40 : 0;
            case MELEE -> s.is(ModItems.BROOM.get()) ? 12 : s.is(ModItems.FRYING_PAN.get()) ? 20
                    : s.getItem() instanceof net.minecraft.world.item.TieredItem t ? 21 + Math.round(t.getTier().getAttackDamageBonus() * 2) : 21;
            case PINEAPPLE -> 10;
            case JUNK -> 5;
            case NONE -> 0;
        };
    }

    /** How good the weapon in hand is, on the same scale the chest search uses. */
    public int weaponScore() { return weapon() == Weapon.NONE ? 0 : scoreOf(getMainHandItem(), true); }

    public void addAmmo(int n) { ammo += n; }

    /** Hand a weapon over; {@code ammo} counts bullets or arrows for a rifle or bow. */
    public void arm(ItemStack weapon, int ammo) {
        // An upgrade: a melee weapon in hand becomes the backup for a gun or bow; anything else is dropped.
        ItemStack old = getMainHandItem();
        if (!old.isEmpty()) {
            boolean ranged = usesAmmo(kindOf(weapon));
            if (ranged && kindOf(old) == Weapon.MELEE && getOffhandItem().isEmpty()) setItemSlot(EquipmentSlot.OFFHAND, old);
            else spawnAtLocation(old);
        }
        setItemSlot(EquipmentSlot.MAINHAND, weapon);
        this.ammo = ammo;
    }

    /** A melee weapon kept in the off hand for when the gun runs dry. */
    public void armBackup(ItemStack melee) { setItemSlot(EquipmentSlot.OFFHAND, melee); }

    /** Lower is keener: one in {@code n} chance per tick to go looking through a chest. */
    public int lootChance() { return lootChance > 0 ? lootChance : Config.CIVILIAN_LOOT_CHANCE.get(); }

    /**
     * Fighters look for weapons and fight; the rest only ever run. A civilian given its own loot chance (the
     * selftest's looter) always fights.
     */
    public boolean fighter() {
        return lootChance > 0 || Fighters.isFighter(getUUID(), Config.CIVILIAN_FIGHTER_PERCENT.get()) || com.zombietakeover.match.MatchManager.isLevel2(level());
    }

    /** For the selftest: make this civilian go looting at once. */
    public void setLootChance(int n) { lootChance = n; }

    public boolean searched(long pos) { return searched.contains(pos); }

    public void markSearched(long pos) { searched.add(pos); }

    private boolean scared() { return !armed() || getHealth() < getMaxHealth() / 3; }

    private static com.zombietakeover.item.Gun gunFor(Weapon w) {
        return switch (w) {
            case RIFLE -> com.zombietakeover.item.Gun.RIFLE;
            case LASER -> com.zombietakeover.item.Gun.LASER;
            case SMG -> com.zombietakeover.item.Gun.SMG;
            case SHOTGUN -> com.zombietakeover.item.Gun.PLASMA_SHOTGUN;
            case RAILGUN -> com.zombietakeover.item.Gun.RAILGUN;
            case FLAME -> com.zombietakeover.item.Gun.FLAMETHROWER;
            case FREEZE -> com.zombietakeover.item.Gun.FREEZE_RAY;
            case MINIGUN -> com.zombietakeover.item.Gun.MINIGUN;
            case ROCKET -> com.zombietakeover.item.Gun.ROCKET_LAUNCHER;
            case TESLA -> com.zombietakeover.item.Gun.TESLA;
            case AUTO_SHOTGUN -> com.zombietakeover.item.Gun.AUTO_SHOTGUN;
            default -> null;
        };
    }

    /** False while this person is reloading; plays the reload sound when they start. */
    private boolean magazineReady(com.zombietakeover.item.Gun gun) {
        var r = magazine.attempt(gun, tickCount);
        if (r == com.zombietakeover.item.NpcMagazine.Result.STARTED_RELOAD) {
            level().playSound(null, getX(), getY(), getZ(), com.zombietakeover.registry.ModSounds.reload(), SoundSource.NEUTRAL, 0.7f, 1.0f);
        }
        return r == com.zombietakeover.item.NpcMagazine.Result.FIRE;
    }

    private void outOfAmmo() {
        ItemStack backup = getOffhandItem();
        setItemSlot(EquipmentSlot.MAINHAND, kindOf(backup) == Weapon.MELEE ? backup : ItemStack.EMPTY);
        if (kindOf(backup) == Weapon.MELEE) setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, LivingEntity.class, 12.0f, 1.2, 1.45, Sides::isZombie) {
            @Override public boolean canUse() { return scared() && super.canUse(); }
        });
        goalSelector.addGoal(2, new PanicGoal(this, 1.45) {
            @Override public boolean canUse() { return scared() && super.canUse(); }
        });
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true) {
            @Override public boolean canUse() { return weapon() == Weapon.MELEE && super.canUse(); }
            @Override public boolean canContinueToUse() { return weapon() == Weapon.MELEE && !scared() && super.canContinueToUse(); }
        });
        goalSelector.addGoal(3, new RangedAttackGoal(this, 1.0, 40, 14.0f) {
            private boolean ranged() { Weapon w = weapon(); return (usesAmmo(w) || thrown(w)) && w != Weapon.FLAME; }
            @Override public boolean canUse() { return ranged() && super.canUse(); }
            @Override public boolean canContinueToUse() { return ranged() && !scared() && super.canContinueToUse(); }
        });
        // The flamethrower only reaches a few blocks: close in and spray.
        goalSelector.addGoal(3, new RangedAttackGoal(this, 1.1, 15, (float) com.zombietakeover.item.FlamethrowerItem.RANGE - 1.5f) {
            private boolean ranged() { return weapon() == Weapon.FLAME; }
            @Override public boolean canUse() { return ranged() && super.canUse(); }
            @Override public boolean canContinueToUse() { return ranged() && !scared() && super.canContinueToUse(); }
        });
        goalSelector.addGoal(4, new com.zombietakeover.entity.ai.FollowLeaderGoal(this, 1.15));
        goalSelector.addGoal(4, new LootChestGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override public boolean canUse() { return armed() && super.canUse(); }
        });
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 5, true, false, Sides::isZombie) {
            @Override public boolean canUse() { return armed() && super.canUse(); }
            @Override protected double getFollowDistance() { return FIGHT_RANGE; }
        });
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        Weapon w = weapon();
        com.zombietakeover.item.Gun gun = gunFor(w);
        if (gun != null && !magazineReady(gun)) return;
        double dx = target.getX() - getX(), dz = target.getZ() - getZ();
        switch (w) {
            case RIFLE -> {
                Bullet bullet = new Bullet(level(), this, Config.GUARD_DAMAGE.get().floatValue());
                bullet.shoot(dx, target.getY(0.5) - bullet.getY(), dz, 2.6f, 6.0f);
                level().addFreshEntity(bullet);
                com.zombietakeover.item.GunFx.shot(level(), this, com.zombietakeover.item.Gun.RIFLE);
                if (--ammo <= 0) outOfAmmo();
            }
            case BOW -> {
                Arrow arrow = new Arrow(level(), this, new ItemStack(Items.ARROW), getMainHandItem());
                arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
                double dy = target.getY(0.33) - arrow.getY();
                arrow.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 1.6f, 8.0f);
                level().addFreshEntity(arrow);
                playSound(SoundEvents.SKELETON_SHOOT, 1.0f, 1.0f);
                if (--ammo <= 0) outOfAmmo();
            }
            case LASER -> {
                com.zombietakeover.item.Beam.fire((net.minecraft.server.level.ServerLevel) level(), this, getEyePosition(),
                        target.getBoundingBox().getCenter().subtract(getEyePosition()), com.zombietakeover.item.LaserGunItem.RANGE,
                        Config.LASER_DAMAGE.get().floatValue(), com.zombietakeover.item.LaserGunItem.COLOR);
                com.zombietakeover.item.GunFx.shot(level(), this, com.zombietakeover.item.Gun.LASER);
                if (--ammo <= 0) outOfAmmo();
            }
            case SMG -> {
                // A short burst of three pulses.
                for (int i = 0; i < 3 && ammo > 0; i++, ammo--) {
                    var dir = target.getBoundingBox().getCenter().subtract(getEyePosition())
                            .add(random.triangle(0, 0.4), random.triangle(0, 0.4), random.triangle(0, 0.4));
                    com.zombietakeover.item.Beam.fire((net.minecraft.server.level.ServerLevel) level(), this, getEyePosition(), dir,
                            com.zombietakeover.item.PulseSmgItem.RANGE, Config.PULSE_DAMAGE.get().floatValue(), com.zombietakeover.item.PulseSmgItem.COLOR);
                }
                com.zombietakeover.item.GunFx.shot(level(), this, com.zombietakeover.item.Gun.SMG);
                if (ammo <= 0) outOfAmmo();
            }
            case MINIGUN -> {
                // A burst of four bullets for one cell.
                var aim = target.getBoundingBox().getCenter().subtract(getEyePosition());
                for (int i = 0; i < 4; i++) com.zombietakeover.item.MinigunItem.shoot((net.minecraft.server.level.ServerLevel) level(), this, getEyePosition(), aim);
                if (--ammo <= 0) outOfAmmo();
            }
            case ROCKET -> {
                com.zombietakeover.item.RocketLauncherItem.launch((net.minecraft.server.level.ServerLevel) level(), this,
                        target.getBoundingBox().getCenter().subtract(getEyePosition()));
                ammo -= com.zombietakeover.item.GunMath.ROCKET_CELLS;
                if (ammo <= 0) outOfAmmo();
            }
            case TESLA -> {
                com.zombietakeover.item.TeslaGunItem.zap((net.minecraft.server.level.ServerLevel) level(), this, getEyePosition(),
                        target.getBoundingBox().getCenter().subtract(getEyePosition()));
                ammo -= com.zombietakeover.item.GunMath.TESLA_CELLS;
                if (ammo <= 0) outOfAmmo();
            }
            case AUTO_SHOTGUN -> {
                com.zombietakeover.item.PlasmaShotgunItem.blast((net.minecraft.server.level.ServerLevel) level(), this, getEyePosition(),
                        target.getBoundingBox().getCenter().subtract(getEyePosition()), com.zombietakeover.item.Gun.AUTO_SHOTGUN);
                if (--ammo <= 0) outOfAmmo();
            }
            case SHOTGUN -> {
                com.zombietakeover.item.PlasmaShotgunItem.blast((net.minecraft.server.level.ServerLevel) level(), this, getEyePosition(),
                        target.getBoundingBox().getCenter().subtract(getEyePosition()));
                ammo -= com.zombietakeover.item.PlasmaShotgunItem.CELLS;
                if (ammo <= 0) outOfAmmo();
            }
            case RAILGUN -> {
                com.zombietakeover.item.RailgunItem.pierce((net.minecraft.server.level.ServerLevel) level(), this, getEyePosition(),
                        target.getBoundingBox().getCenter().subtract(getEyePosition()));
                ammo -= com.zombietakeover.item.RailgunItem.CELLS;
                if (ammo <= 0) outOfAmmo();
            }
            case FLAME -> {
                com.zombietakeover.item.FlamethrowerItem.spray((net.minecraft.server.level.ServerLevel) level(), this, getEyePosition(),
                        target.getBoundingBox().getCenter().subtract(getEyePosition()));
                if (--ammo <= 0) outOfAmmo();
            }
            case FREEZE -> {
                com.zombietakeover.item.FreezeRayItem.zap((net.minecraft.server.level.ServerLevel) level(), this, getEyePosition(),
                        target.getBoundingBox().getCenter().subtract(getEyePosition()));
                if (--ammo <= 0) outOfAmmo();
            }
            case JUNK -> {
                ThrownJunk j = new ThrownJunk(level(), this);
                j.setItem(getMainHandItem().copyWithCount(1));
                float v = getMainHandItem().getItem() instanceof com.zombietakeover.item.JunkItem ji ? ji.velocity : 1.2f;
                double dy = target.getY(0.5) - j.getY();
                j.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.12 / v, dz, v, 4.0f);
                level().addFreshEntity(j);
                swing(InteractionHand.MAIN_HAND);
                getMainHandItem().shrink(1);
                if (getMainHandItem().isEmpty()) outOfAmmo();
            }
            case PINEAPPLE -> {
                ThrownPineapple p = new ThrownPineapple(level(), this);
                p.setItem(getMainHandItem().copyWithCount(1));
                double dy = target.getY(0.3) - p.getY();
                p.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.25, dz, 1.0f, 4.0f);
                level().addFreshEntity(p);
                swing(InteractionHand.MAIN_HAND);
                getMainHandItem().shrink(1);
                if (getMainHandItem().isEmpty()) outOfAmmo();
            }
            default -> { }
        }
        if (gun != null) magazine.spent();
    }

    // ------------------------------------------------------------------ saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", getVariant());
        tag.putInt("Ammo", ammo);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(tag.getInt("Variant"));
        ammo = tag.getInt("Ammo");
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity other) {
        return (other instanceof LivingEntity l && Sides.isHuman(l)) || super.isAlliedTo(other);
    }

}
