package com.zombietakeover.item;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.net.ReloadStartedPayload;
import com.zombietakeover.registry.ModItems;
import com.zombietakeover.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server side of every player's gun: the trigger and aim buttons the client reports, the magazine and the reload.
 * Ticked once per player tick. Switching item, dying or leaving drops everything (reload, aim, trigger).
 */
public final class GunController {
    public static final ResourceLocation AIM_SLOW = ZombieTakeover.id("aiming");

    private static final class State {
        final Trigger trigger = new Trigger();
        boolean triggerDown, aiming, reloadRequested;
        long reloadEnd = -1;
        int slot = -1;
        ItemStack held = ItemStack.EMPTY;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private GunController() {}

    private static State state(Player p) { return STATES.computeIfAbsent(p.getUUID(), u -> new State()); }

    public static void setTrigger(ServerPlayer p, boolean down) { state(p).triggerDown = down; }

    public static void setAim(ServerPlayer p, boolean aiming) { state(p).aiming = aiming; }

    public static void requestReload(ServerPlayer p) { state(p).reloadRequested = true; }

    public static boolean reloading(Player p) { State s = STATES.get(p.getUUID()); return s != null && s.reloadEnd >= 0; }

    /** Drop the reload, aim and trigger (item switched, died, changed dimension). */
    public static void clear(ServerPlayer p) {
        State s = state(p);
        if (s.reloadEnd >= 0) PacketDistributor.sendToPlayer(p, new ReloadStartedPayload(0));
        s.reloadEnd = -1;
        s.reloadRequested = false;
        s.triggerDown = false;
        s.aiming = false;
        s.trigger.reset();
        s.slot = -1;
        s.held = ItemStack.EMPTY;
        slow(p, false);
    }

    public static void forget(ServerPlayer p) {
        clear(p);
        STATES.remove(p.getUUID());
    }

    public static void tick(ServerPlayer p, long now) {
        State s = state(p);
        if (p.isSpectator()) {
            if (s.slot != -1) clear(p);
            return;
        }
        ItemStack main = p.getMainHandItem();
        int slot = p.getInventory().selected;
        if (s.slot != -1 && (slot != s.slot || main != s.held)) clear(p);
        if (!(main.getItem() instanceof GunItem gun)) return;
        if (s.slot == -1) {
            s.slot = slot;
            s.held = main;
            s.trigger.reset();
        }
        ServerLevel level = p.serverLevel();
        GunStats st = GunStats.of(gun.gun());
        boolean creative = p.getAbilities().instabuild;

        if (s.reloadRequested) {
            s.reloadRequested = false;
            startReload(p, s, st, main, now);
        }
        if (s.reloadEnd >= 0) {
            if (now < s.reloadEnd) {
                s.trigger.reset();
                slow(p, false);
                return;
            }
            finishReload(p, s, st, main);
        }
        slow(p, s.aiming);

        Trigger.Action a = s.trigger.step(st, s.triggerDown, now);
        if (s.triggerDown) gun.onHeld(level, p, s.trigger.heldTicks());
        if (a == Trigger.Action.CHARGED) gun.onCharged(level, p);
        if (a != Trigger.Action.FIRE) return;
        int mag = MagazineItemData.get(main, st);
        if (mag <= 0 && !creative) {
            Beam.dryFire(p);
            startReload(p, s, st, main, now);
            return;
        }
        gun.fire(level, p, main, s.aiming);
        if (!creative) MagazineItemData.set(main, mag - 1);
    }

    private static void startReload(ServerPlayer p, State s, GunStats st, ItemStack gun, long now) {
        int mag = MagazineItemData.get(gun, st);
        if (mag >= st.mag()) return;
        if (p.getAbilities().instabuild) {
            MagazineItemData.set(gun, st.mag());
            return;
        }
        if (Magazine.reserveShots(st, countAmmo(p, st.ammo())) <= 0) return;
        s.reloadEnd = now + st.reloadTicks();
        s.trigger.reset();
        p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.reload(), SoundSource.PLAYERS, 0.8f, 1.0f);
        PacketDistributor.sendToPlayer(p, new ReloadStartedPayload(st.reloadTicks()));
    }

    private static void finishReload(ServerPlayer p, State s, GunStats st, ItemStack gun) {
        s.reloadEnd = -1;
        int mag = MagazineItemData.get(gun, st);
        Magazine.Fill f = Magazine.fill(st, mag, countAmmo(p, st.ammo()));
        takeAmmo(p, st.ammo(), f.ammoTaken());
        MagazineItemData.set(gun, mag + f.shotsAdded());
        PacketDistributor.sendToPlayer(p, new ReloadStartedPayload(0));
    }

    private static Item ammoItem(GunStats.AmmoType type) {
        return type == GunStats.AmmoType.BULLETS ? ModItems.BULLET.get() : ModItems.ENERGY_CELL.get();
    }

    public static int countAmmo(Player p, GunStats.AmmoType type) {
        return p.getInventory().countItem(ammoItem(type));
    }

    private static void takeAmmo(Player p, GunStats.AmmoType type, int n) {
        if (n <= 0) return;
        Item item = ammoItem(type);
        p.getInventory().clearOrCountMatchingItems(st -> st.is(item), n, p.inventoryMenu.getCraftSlots());
    }

    private static void slow(Player p, boolean on) {
        AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        boolean has = speed.getModifier(AIM_SLOW) != null;
        if (on && !has) {
            speed.addTransientModifier(new AttributeModifier(AIM_SLOW, Ads.WALK_PENALTY, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (!on && has) {
            speed.removeModifier(AIM_SLOW);
        }
    }
}
