package com.zombietakeover.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Draws a player with the zombie-leader skin while a match is running. */
public class ZombiePlayerRenderer extends PlayerRenderer {
    static final ResourceLocation SKIN = HumanRenderer.skin("zombie_player");

    public ZombiePlayerRenderer(EntityRendererProvider.Context ctx, boolean slim) {
        super(ctx, slim);
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractClientPlayer player) { return SKIN; }

    /** First-person arm. Vanilla's renderHand reads the account skin directly, so draw it here instead. */
    public void renderZombieArm(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, boolean right) {
        PlayerModel<AbstractClientPlayer> model = getModel();
        model.attackTime = 0.0f;
        model.crouching = false;
        model.swimAmount = 0.0f;
        model.setupAnim(player, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f);
        ModelPart arm = right ? model.rightArm : model.leftArm;
        arm.visible = true;
        arm.xRot = 0.0f;
        arm.render(pose, buffers.getBuffer(RenderType.entitySolid(SKIN)), light, OverlayTexture.NO_OVERLAY);
    }
}
