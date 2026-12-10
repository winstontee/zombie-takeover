package com.zombietakeover.item;

import com.zombietakeover.entity.AntidoteTurret;
import com.zombietakeover.entity.Sides;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * An instant energy beam for the futuristic guns: travels {@code range} blocks or to the first wall, passes through
 * the shooter's own side and the antidote turret, and hits the first enemy in its way. Draws a coloured line.
 */
public final class Beam {
    private Beam() {}

    /** Fires along {@code dir} from {@code from}; returns the enemy hit, if any. */
    public static @Nullable LivingEntity fire(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 dir, double range,
                                              float damage, int rgb) {
        List<LivingEntity> hits = trace(level, shooter, from, dir, range, rgb, false);
        if (hits.isEmpty()) return null;
        hurt(level, shooter, hits.get(0), damage);
        return hits.get(0);
    }

    /**
     * Traces a beam without hurting anyone: the enemies on the line, nearest first, stopping at walls. Without
     * {@code pierce} only the nearest enemy is returned and the beam is drawn up to it.
     */
    public static List<LivingEntity> trace(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 dir, double range,
                                           int rgb, boolean pierce) {
        Vec3 unit = dir.normalize();
        Vec3 to = from.add(unit.scale(range));
        var wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();
        boolean zombieSide = Sides.isZombie(shooter);
        List<Map.Entry<Double, LivingEntity>> found = new ArrayList<>();
        for (Entity e : level.getEntities(shooter, new AABB(from, to).inflate(1.0))) {
            if (!(e instanceof LivingEntity l) || !l.isAlive() || l instanceof AntidoteTurret) continue;
            boolean enemy = zombieSide ? Sides.isHuman(l) : Sides.isZombie(l);
            if (!enemy) continue;
            Optional<Vec3> at = l.getBoundingBox().inflate(0.3).clip(from, to);
            at.ifPresent(v -> found.add(Map.entry(from.distanceTo(v), l)));
        }
        found.sort(Map.Entry.comparingByKey());
        if (!pierce && found.size() > 1) found.subList(1, found.size()).clear();
        Vec3 end = !pierce && !found.isEmpty() ? from.add(unit.scale(found.get(0).getKey())) : to;
        draw(level, from, end, rgb);
        List<LivingEntity> hits = new ArrayList<>();
        for (var f : found) hits.add(f.getValue());
        return hits;
    }

    /** Hurts {@code target} as an attack by {@code shooter}. */
    public static boolean hurt(ServerLevel level, LivingEntity shooter, LivingEntity target, float damage) {
        DamageSource src = shooter instanceof Player p ? level.damageSources().playerAttack(p) : level.damageSources().mobAttack(shooter);
        return target.hurt(src, damage);
    }

    /**
     * Spends {@code n} energy cells from a player's inventory: true if they had enough (creative players always
     * do, for free); nothing is taken otherwise.
     */
    public static boolean spendCells(Player player, int n) {
        if (player.getAbilities().instabuild) return true;
        var cell = com.zombietakeover.registry.ModItems.ENERGY_CELL.get();
        if (player.getInventory().countItem(cell) < n) return false;
        player.getInventory().clearOrCountMatchingItems(s -> s.is(cell), n, player.inventoryMenu.getCraftSlots());
        return true;
    }

    /** The out-of-cells click. */
    public static void dryFire(Player player) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), net.minecraft.sounds.SoundEvents.DISPENSER_FAIL,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.8f);
    }

    /** Draws a coloured particle line, as a beam or an arc of lightning. */
    public static void drawLine(ServerLevel level, Vec3 from, Vec3 to, int rgb) { draw(level, from, to, rgb); }

    private static void draw(ServerLevel level, Vec3 from, Vec3 to, int rgb) {
        var dust = new DustParticleOptions(new Vector3f(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f), 0.8f);
        Vec3 step = to.subtract(from);
        int n = (int) Math.max(1, step.length() * 2);
        for (int i = 1; i <= n; i++) {
            Vec3 p = from.add(step.scale(i / (double) n));
            level.sendParticles(dust, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    /** The first stack of energy cells in a player's inventory, or empty. */
    public static net.minecraft.world.item.ItemStack findCells(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var s = player.getInventory().getItem(i);
            if (s.is(com.zombietakeover.registry.ModItems.ENERGY_CELL.get())) return s;
        }
        return net.minecraft.world.item.ItemStack.EMPTY;
    }
}
