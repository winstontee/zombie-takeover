package com.zombietakeover.client;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.entity.FeralCat;
import net.minecraft.client.model.OcelotModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** The vanilla cat body shape with our own scruffy, wild-eyed fur. */
public class FeralCatRenderer extends MobRenderer<FeralCat, OcelotModel<FeralCat>> {
    private static final ResourceLocation TEXTURE = ZombieTakeover.id("textures/entity/feral_cat.png");

    public FeralCatRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new OcelotModel<>(ctx.bakeLayer(ModelLayers.OCELOT)), 0.4f);
    }

    @Override
    public ResourceLocation getTextureLocation(FeralCat cat) { return TEXTURE; }
}
