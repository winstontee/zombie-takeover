package com.zombietakeover.client;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.entity.AntidoteTurret;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws the antidote gun; its health shows in the name tag above it. */
public class TurretRenderer extends MobRenderer<AntidoteTurret, TurretModel> {
    private static final ResourceLocation TEXTURE = ZombieTakeover.id("textures/entity/antidote_turret.png");

    public TurretRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new TurretModel(ctx.bakeLayer(TurretModel.LAYER)), 0.7f);
    }

    @Override
    public ResourceLocation getTextureLocation(AntidoteTurret turret) { return TEXTURE; }
}
