package com.zombietakeover.client;

import com.zombietakeover.item.Gun;
import com.zombietakeover.item.Recoil;
import com.zombietakeover.net.GunShotPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Client side of a shot: a muzzle flash at the barrel, and the recoil clock for your own first-person gun. */
public final class ClientGunFx {
    private static long myLastShot = Long.MIN_VALUE / 2;

    private ClientGunFx() {}

    static void onShot(GunShotPayload p) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || p.gun() < 0 || p.gun() >= Gun.values().length) return;
        Entity e = level.getEntity(p.entityId());
        if (!(e instanceof LivingEntity shooter)) return;
        Gun gun = Gun.values()[p.gun()];
        boolean mine = shooter == mc.player;
        if (mine) myLastShot = level.getGameTime();
        flash(level, shooter, gun, mine && mc.options.getCameraType().isFirstPerson());
    }

    /** How far your own gun is kicked back right now, 0..1. */
    public static float myRecoil(float partialTick) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return 0f;
        return Recoil.kick(level.getGameTime() - myLastShot + partialTick);
    }

    private static void flash(ClientLevel level, LivingEntity shooter, Gun gun, boolean firstPerson) {
        Vec3 look = shooter.getViewVector(1f);
        Vec3 right = new Vec3(-look.z, 0, look.x).normalize();
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        boolean leftHanded = shooter instanceof Player pl && pl.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT;
        float ads = firstPerson ? ClientGun.ads(1f) : 0f;
        double side = (firstPerson ? 0.48 * (1 - ads) : 0.32) * (leftHanded ? -1 : 1);
        double down = firstPerson ? 0.30 - 0.12 * ads : 0.18;
        double ahead = firstPerson ? 1.5 : 1.2;
        Vec3 at = shooter.getEyePosition().add(look.scale(ahead)).add(right.scale(side)).add(0, -down, 0);
        int rgb = gun.flashRgb();
        DustParticleOptions dust = new DustParticleOptions(new Vector3f(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f), 0.6f);
        var rnd = level.random;
        for (int i = 0; i < 3; i++) {
            level.addParticle(dust, at.x + rnd.nextGaussian() * 0.025, at.y + rnd.nextGaussian() * 0.025, at.z + rnd.nextGaussian() * 0.025,
                    look.x * 0.05, look.y * 0.05, look.z * 0.05);
        }
        if (gun.firesFlame()) {
            level.addParticle(ParticleTypes.FLAME, at.x, at.y, at.z, look.x * 0.08, look.y * 0.08, look.z * 0.08);
        }
        level.addParticle(ParticleTypes.SMOKE, at.x, at.y + 0.03, at.z, look.x * 0.02, 0.02, look.z * 0.02);
    }
}
