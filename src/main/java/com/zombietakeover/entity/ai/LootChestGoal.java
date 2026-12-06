package com.zombietakeover.entity.ai;

import com.zombietakeover.city.HousePlan;
import com.zombietakeover.city.Lot;
import com.zombietakeover.city.LotType;
import com.zombietakeover.entity.Civilian;
import com.zombietakeover.entity.Sides;
import com.zombietakeover.match.Furnisher;
import com.zombietakeover.match.MatchManager;
import com.zombietakeover.registry.ModItems;
import com.zombietakeover.world.CityBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * A fighting civilian with no zombie close by walks to a nearby chest it hasn't searched, opens it, and takes any
 * armour that beats what it wears and a weapon better than the one in hand (topping up bullets or arrows). It keeps
 * going until it has a weapon and full armour. Upstairs chests are reached via the foot of the stairs: vanilla path searches from far
 * outside a house give up before finding the staircase.
 */
public class LootChestGoal extends Goal {
    private static final double SEARCH_RADIUS = 32.0;
    private static final int GIVE_UP_TICKS = 300;
    private final Civilian mob;
    private @Nullable BlockPos chest;
    private @Nullable BlockPos waypoint;
    private int ticks;
    private boolean done;

    public LootChestGoal(Civilian mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean zombieWithin(double r) {
        return !mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(r), Sides::isZombie).isEmpty();
    }

    @Override
    public boolean canUse() {
        if (!mob.wantsGear() || mob.getRandom().nextInt(mob.lootChance()) != 0 || zombieWithin(Civilian.FIGHT_RANGE)) return false;
        MatchManager m = MatchManager.get(mob.level());
        if (m == null) return false;
        BlockPos best = null;
        double bestD = SEARCH_RADIUS * SEARCH_RADIUS;
        for (BlockPos p : m.containers()) {
            double d = mob.distanceToSqr(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            if (d < bestD && !mob.searched(p.asLong())) { bestD = d; best = p; }
        }
        if (best == null) return false;
        chest = best;
        waypoint = stairFootFor(m, best);
        return true;
    }

    /** The stair foot of the house, if the chest is upstairs and the civilian is downstairs. */
    private @Nullable BlockPos stairFootFor(MatchManager m, BlockPos target) {
        boolean upstairs = target.getY() >= CityBuilder.FLOOR_Y + 3;
        if (!upstairs || mob.getY() >= CityBuilder.FLOOR_Y + 3) return null;
        Lot lot = m.layout().lotAt(target.getX(), target.getZ());
        return lot != null && lot.type() == LotType.HOUSE ? Furnisher.at(lot, HousePlan.stairFoot()) : null;
    }

    @Override
    public boolean canContinueToUse() {
        return chest != null && !done && ticks < GIVE_UP_TICKS && mob.wantsGear() && !zombieWithin(8);
    }

    @Override
    public void start() {
        ticks = 0;
        done = false;
        walk();
    }

    private void walk() {
        BlockPos to = waypoint != null ? waypoint : chest;
        if (to != null) mob.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 1.0);
    }

    @Override
    public void tick() {
        ticks++;
        if (chest == null) return;
        if (waypoint != null && mob.distanceToSqr(waypoint.getX() + 0.5, waypoint.getY(), waypoint.getZ() + 0.5) < 2.0) {
            waypoint = null;
            walk();
        } else if (ticks % 20 == 0) {
            walk();
        }
        mob.getLookControl().setLookAt(chest.getX() + 0.5, chest.getY() + 0.5, chest.getZ() + 0.5);
        if (waypoint == null && mob.distanceToSqr(chest.getX() + 0.5, chest.getY() + 0.5, chest.getZ() + 0.5) < 2.4 * 2.4) {
            search(chest);
            done = true;
        }
    }

    @Override
    public void stop() {
        if (chest != null && (done || ticks >= GIVE_UP_TICKS)) mob.markSearched(chest.asLong());
        chest = null;
        waypoint = null;
        mob.getNavigation().stop();
    }

    private void search(BlockPos pos) {
        mob.markSearched(pos.asLong());
        if (!(mob.level().getBlockEntity(pos) instanceof RandomizableContainerBlockEntity box)) return;
        var state = mob.level().getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock) mob.level().blockEvent(pos, state.getBlock(), 1, 1); // lid opens
        mob.level().playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.NEUTRAL, 0.5f, 1.0f);
        box.unpackLootTable(null);
        takeArmour(box);
        takeBestWeapon(box);
        if (state.getBlock() instanceof ChestBlock) mob.level().blockEvent(pos, state.getBlock(), 1, 0);
        box.setChanged();
    }

    private static int score(ItemStack s, RandomizableContainerBlockEntity box) {
        boolean ammo = switch (Civilian.kindOf(s)) {
            case RIFLE -> box.countItem(ModItems.BULLET.get()) > 0;
            case BOW -> box.countItem(Items.ARROW) > 0;
            case LASER, SMG -> box.countItem(ModItems.ENERGY_CELL.get()) > 0;
            default -> true;
        };
        return Civilian.scoreOf(s, ammo);
    }

    private void takeArmour(RandomizableContainerBlockEntity box) {
        for (int i = 0; i < box.getContainerSize(); i++) {
            ItemStack s = box.getItem(i);
            if (!s.isEmpty() && mob.tryWear(s.copyWithCount(1))) box.removeItem(i, 1);
        }
    }

    private void takeBestWeapon(RandomizableContainerBlockEntity box) {
        // Same gun or bow as in hand: just take the ammo.
        if (mob.weapon() == Civilian.Weapon.RIFLE) mob.addAmmo(takeAll(box, ModItems.BULLET.get()));
        if (mob.weapon() == Civilian.Weapon.BOW) mob.addAmmo(takeAll(box, Items.ARROW));
        if (mob.weapon() == Civilian.Weapon.LASER || mob.weapon() == Civilian.Weapon.SMG) mob.addAmmo(takeAll(box, ModItems.ENERGY_CELL.get()));
        int bestSlot = -1, bestScore = 0, meleeSlot = -1;
        for (int i = 0; i < box.getContainerSize(); i++) {
            ItemStack s = box.getItem(i);
            int sc = score(s, box);
            if (sc > bestScore) { bestScore = sc; bestSlot = i; }
            if (Civilian.kindOf(s) == Civilian.Weapon.MELEE && (meleeSlot < 0 || score(s, box) > score(box.getItem(meleeSlot), box))) meleeSlot = i;
        }
        if (bestSlot < 0 || bestScore <= mob.weaponScore()) return;
        ItemStack weapon = box.getItem(bestSlot);
        Civilian.Weapon kind = Civilian.kindOf(weapon);
        int ammo = 0;
        if (kind == Civilian.Weapon.RIFLE) ammo = takeAll(box, ModItems.BULLET.get());
        if (kind == Civilian.Weapon.BOW) ammo = takeAll(box, Items.ARROW);
        if (kind == Civilian.Weapon.LASER || kind == Civilian.Weapon.SMG) ammo = takeAll(box, ModItems.ENERGY_CELL.get());
        ItemStack taken = kind == Civilian.Weapon.PINEAPPLE ? box.removeItemNoUpdate(bestSlot) : box.removeItem(bestSlot, 1);
        mob.arm(taken, ammo);
        if ((Civilian.usesAmmo(kind) || kind == Civilian.Weapon.PINEAPPLE) && meleeSlot >= 0
                && mob.getOffhandItem().isEmpty()) {
            mob.armBackup(box.removeItem(meleeSlot, 1));
        }
    }

    private static int takeAll(RandomizableContainerBlockEntity box, net.minecraft.world.item.Item item) {
        int n = 0;
        for (int i = 0; i < box.getContainerSize(); i++) {
            if (box.getItem(i).is(item)) n += box.removeItemNoUpdate(i).getCount();
        }
        return n;
    }

}
