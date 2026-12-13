package com.capybarasurvival.client;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.entity.WildCapybara;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * A barrel-bodied capybara: blunt square head, tiny ears, short legs, no tail. Used for wild capybaras and for players.
 * Sits (rear down, front up) when a wild one rests or a player crouches.
 * UVs must match CAPYBARA in tools/gen_textures.py.
 */
public class CapybaraModel<T extends LivingEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(CapybaraSurvival.id("capybara"), "main");
    private final ModelPart root, body, head, frontLeft, frontRight, backLeft, backRight;

    public CapybaraModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.frontLeft = root.getChild("front_left");
        this.frontRight = root.getChild("front_right");
        this.backLeft = root.getChild("back_left");
        this.backRight = root.getChild("back_right");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -4, -8, 10, 8, 16), PartPose.offset(0, 16, 0));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-3.5f, -4, -9, 7, 7, 9)
                        .texOffs(32, 24).addBox(-3.5f, -5, -2, 2, 1, 1)
                        .texOffs(32, 24).mirror().addBox(1.5f, -5, -2, 2, 1, 1),
                PartPose.offset(0, 13, -6));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(40, 24).addBox(-1.5f, 0, -1.5f, 3, 4, 3);
        root.addOrReplaceChild("front_left", leg, PartPose.offset(3, 20, -5));
        root.addOrReplaceChild("front_right", leg, PartPose.offset(-3, 20, -5));
        root.addOrReplaceChild("back_left", leg, PartPose.offset(3, 20, 5));
        root.addOrReplaceChild("back_right", leg, PartPose.offset(-3, 20, 5));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() { return root; }

    static boolean sitting(LivingEntity e) {
        if (e instanceof WildCapybara c) return c.isSitting();
        return e instanceof Player p && p.isCrouching() && !p.isInWater();
    }

    @Override
    public void setupAnim(T e, float limbSwing, float amount, float age, float netHeadYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        if (sitting(e)) {
            // rear on the ground, chest up, back legs tucked forward under the body
            body.xRot = -0.35f;
            body.y += 2;
            head.y += 0.5f;
            backLeft.y += 2.5f;
            backRight.y += 2.5f;
            backLeft.xRot = backRight.xRot = -Mth.HALF_PI;
            return;
        }
        float swing = Mth.cos(limbSwing * 0.6662f) * 1.4f * amount;
        frontLeft.xRot = backRight.xRot = swing;
        frontRight.xRot = backLeft.xRot = -swing;
        if (e.isInWater()) {
            // paddling: legs stroke slowly even when barely moving, head held up
            float paddle = Mth.cos(age * 0.35f) * 0.6f;
            frontLeft.xRot = backRight.xRot = paddle;
            frontRight.xRot = backLeft.xRot = -paddle;
            head.xRot -= 0.15f;
        }
    }
}
