package com.zombietakeover.item;

import com.zombietakeover.net.GunShotPayload;
import com.zombietakeover.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** The look and sound of a shot: the gun's own sound, plus a packet so nearby clients show recoil and a muzzle flash. */
public final class GunFx {
    private static final ShotThrottle THROTTLE = new ShotThrottle();

    private GunFx() {}

    public static void shot(Level level, LivingEntity shooter, Gun gun) {
        if (!(level instanceof ServerLevel server)) return;
        if (!THROTTLE.allow(shooter.getId(), server.getGameTime(), gun.minIntervalTicks())) return;
        SoundSource src = shooter instanceof Player ? SoundSource.PLAYERS : SoundSource.NEUTRAL;
        float volume = shooter instanceof Player ? 1.0f : 0.7f;
        float pitch = 0.95f + server.random.nextFloat() * 0.1f;
        server.playSound(null, shooter.getX(), shooter.getEyeY(), shooter.getZ(), ModSounds.shot(gun), src, volume, pitch);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(shooter, new GunShotPayload(shooter.getId(), gun.ordinal()));
    }
}
