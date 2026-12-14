package com.zombietakeover.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

/** Server side: everything the flamethrower has lit, burning down by {@link FlameBurn}. Water puts it out. */
public final class FlameBurns {
    private record Lit(FlameBurn burn, java.lang.ref.WeakReference<LivingEntity> shooter) {}
    private static final Map<LivingEntity, Lit> LIT = new WeakHashMap<>();

    private FlameBurns() {}

    public static void light(LivingEntity target, LivingEntity shooter) {
        Lit lit = LIT.computeIfAbsent(target, t -> new Lit(new FlameBurn(), new java.lang.ref.WeakReference<>(shooter)));
        lit.burn().light();
        target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), FlameBurn.TICKS));
    }

    /** Once a server tick. */
    public static void tick() {
        for (Iterator<Map.Entry<LivingEntity, Lit>> it = LIT.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            LivingEntity target = e.getKey();
            FlameBurn burn = e.getValue().burn();
            if (!target.isAlive() || target.isRemoved() || target.isInWater() || !(target.level() instanceof ServerLevel level)) {
                it.remove();
                continue;
            }
            float damage = burn.tick();
            if (damage > 0) {
                target.invulnerableTime = 0;
                target.hurt(source(level, e.getValue().shooter().get()), damage);
            }
            if (!burn.burning()) it.remove();
        }
    }

    private static DamageSource source(ServerLevel level, LivingEntity shooter) {
        if (shooter == null || shooter.isRemoved()) return level.damageSources().onFire();
        return shooter instanceof Player p ? level.damageSources().playerAttack(p) : level.damageSources().mobAttack(shooter);
    }
}
