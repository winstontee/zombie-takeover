package com.zombietakeover.client;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a player with the zombie-leader skin while a match is running. */
public class ZombiePlayerRenderer extends PlayerRenderer {
    static final ResourceLocation SKIN = HumanRenderer.skin("zombie_player");

    public ZombiePlayerRenderer(EntityRendererProvider.Context ctx, boolean slim) {
        super(ctx, slim);
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractClientPlayer player) { return SKIN; }
}
