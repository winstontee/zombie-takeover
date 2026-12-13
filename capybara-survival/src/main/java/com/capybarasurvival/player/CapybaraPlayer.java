package com.capybarasurvival.player;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.rules.Breath;
import com.capybarasurvival.world.Wetlands;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

/** Turns a player into a capybara body (size, breath, swimming, bite, adventure mode) and back. */
public final class CapybaraPlayer {
    public static final EntityDimensions SIZE = EntityDimensions.scalable(0.9f, 0.9f).withEyeHeight(0.7f);
    public static final ResourceLocation MODIFIER = CapybaraSurvival.id("capybara");

    /** Set on the client from the server's sync packet: is the world this client is in the Wetlands? */
    public static volatile boolean clientWetlands;

    private CapybaraPlayer() {}

    /** Whether this player has the capybara body, on either side. */
    public static boolean hasCapybaraBody(Player p) {
        // The size event fires inside Entity's constructor, before Player's fields exist; a client player there
        // can't even answer isCreative() (no connection yet). Size is refreshed once the player is built.
        if (p.level() == null || p.getAbilities() == null) return false;
        if (p instanceof ServerPlayer sp && sp.gameMode == null) return false;
        if (p.isCreative() || p.isSpectator()) return false;
        return p.level().isClientSide ? clientWetlands : Wetlands.isWetlands(p.level());
    }

    public static void apply(ServerPlayer p) {
        if (!Wetlands.isCapybara(p)) return;
        if (p.gameMode.getGameModeForPlayer() != GameType.ADVENTURE) p.setGameMode(GameType.ADVENTURE);
        set(p, Attributes.OXYGEN_BONUS, Breath.oxygenBonusFor(300));
        set(p, Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0);
        set(p, Attributes.ATTACK_DAMAGE, 1.0);
        p.refreshDimensions();
    }

    public static void strip(ServerPlayer p) {
        for (var a : java.util.List.of(Attributes.OXYGEN_BONUS, Attributes.WATER_MOVEMENT_EFFICIENCY, Attributes.ATTACK_DAMAGE)) {
            AttributeInstance inst = p.getAttribute(a);
            if (inst != null) inst.removeModifier(MODIFIER);
        }
        p.refreshDimensions();
    }

    public static boolean isGrabbed(ServerPlayer p) { return Grab.isGrabbed(p); }

    public static boolean isApplied(ServerPlayer p) {
        AttributeInstance inst = p.getAttribute(Attributes.OXYGEN_BONUS);
        return inst != null && inst.getModifier(MODIFIER) != null;
    }

    private static void set(ServerPlayer p, Holder<Attribute> attr, double add) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst != null) inst.addOrReplacePermanentModifier(new AttributeModifier(MODIFIER, add, AttributeModifier.Operation.ADD_VALUE));
    }
}
