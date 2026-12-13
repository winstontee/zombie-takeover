package com.capybarasurvival.client;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a player in the Wetlands as a capybara (crouching sits). Name tags still show for other players. */
public class CapybaraPlayerRenderer extends LivingEntityRenderer<AbstractClientPlayer, CapybaraModel<AbstractClientPlayer>> {
    static final ResourceLocation TEXTURE = Renderers.texture("capybara_player");

    public CapybaraPlayerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new CapybaraModel<>(ctx.bakeLayer(CapybaraModel.LAYER)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractClientPlayer player) { return TEXTURE; }
}
