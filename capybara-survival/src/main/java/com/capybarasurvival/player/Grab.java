package com.capybarasurvival.player;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.entity.Anaconda;
import com.capybarasurvival.rules.BreakFree;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * An anaconda's hold on a capybara player: they can't move or jump, take 2 damage a second, and break free by
 * mashing jump. The hold also ends if either of them dies or leaves, or they end up more than 4 blocks apart.
 */
@EventBusSubscriber(modid = CapybaraSurvival.MODID)
public final class Grab {
    public static final ResourceLocation MODIFIER = CapybaraSurvival.id("grabbed");
    public static final int SQUEEZE_EVERY = 20, STUN_TICKS = 100;
    public static final float SQUEEZE_DAMAGE = 2f;
    public static final double MAX_APART = 4;
    private static final List<Holder<Attribute>> LOCKED = List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH);

    private static final class Hold {
        final ServerPlayer player;
        final Anaconda snake;
        final Vec3 at;
        final BreakFree breakFree = new BreakFree();
        long nextSqueeze;

        Hold(ServerPlayer player, Anaconda snake) {
            this.player = player;
            this.snake = snake;
            this.at = player.position();
        }
    }

    private static final Map<UUID, Hold> HOLDS = new HashMap<>();

    private Grab() {}

    public static void start(ServerPlayer p, Anaconda snake) {
        if (HOLDS.containsKey(p.getUUID()) || holder(snake)) return;
        Hold h = new Hold(p, snake);
        h.nextSqueeze = p.level().getGameTime() + SQUEEZE_EVERY;
        HOLDS.put(p.getUUID(), h);
        for (Holder<Attribute> a : LOCKED) {
            AttributeInstance inst = p.getAttribute(a);
            if (inst != null) inst.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        snake.getNavigation().stop();
        snake.playSound(SoundEvents.PHANTOM_BITE, 1.0f, 0.5f);
    }

    public static boolean isGrabbed(ServerPlayer p) { return HOLDS.containsKey(p.getUUID()); }

    /** Whether this anaconda is holding someone. */
    public static boolean holder(Anaconda snake) { return HOLDS.values().stream().anyMatch(h -> h.snake == snake); }

    /** The break-free meter, 0..1, or null if not held. */
    public static float @Nullable [] state(ServerPlayer p) {
        Hold h = HOLDS.get(p.getUUID());
        return h == null ? null : new float[]{h.breakFree.progress()};
    }

    /** One jump press from the held player. */
    public static void press(ServerPlayer p) {
        Hold h = HOLDS.get(p.getUUID());
        if (h == null) return;
        h.breakFree.press(p.level().getGameTime());
        if (h.breakFree.freed()) {
            release(p);
            h.snake.stun(STUN_TICKS);
            p.playNotifySound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1f);
        }
    }

    public static void release(ServerPlayer p) {
        HOLDS.remove(p.getUUID());
        for (Holder<Attribute> a : LOCKED) {
            AttributeInstance inst = p.getAttribute(a);
            if (inst != null) inst.removeModifier(MODIFIER);
        }
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (HOLDS.isEmpty()) return;
        for (Hold h : List.copyOf(HOLDS.values())) {
            ServerPlayer p = h.player;
            if (!p.isAlive() || p.isRemoved() || !h.snake.isAlive() || h.snake.isRemoved() || p.level() != h.snake.level()
                    || p.distanceTo(h.snake) > MAX_APART) {
                release(p);
                continue;
            }
            // Hold them where they were caught (the client moves the player, so pull them back if they drift).
            if (p.position().distanceToSqr(h.at) > 0.5 * 0.5) p.teleportTo(h.at.x, h.at.y, h.at.z);
            h.snake.getNavigation().stop();
            long now = p.level().getGameTime();
            if (now >= h.nextSqueeze) {
                h.nextSqueeze = now + SQUEEZE_EVERY;
                p.hurt(p.damageSources().mobAttack(h.snake), SQUEEZE_DAMAGE);
            }
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) release(p);
    }
}
