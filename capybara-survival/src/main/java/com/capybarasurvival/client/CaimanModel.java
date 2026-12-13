package com.capybarasurvival.client;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.entity.Caiman;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A flat, armoured caiman: long snout with a hinged jaw, raised eyes, splayed legs, a two-piece tail that sways.
 * UVs must match CAIMAN in tools/gen_textures.py.
 */
public class CaimanModel extends HierarchicalModel<Caiman> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(CapybaraSurvival.id("caiman"), "main");
    private final ModelPart root, head, jaw, tail, tailTip, frontLeft, frontRight, backLeft, backRight;

    public CaimanModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.jaw = head.getChild("jaw");
        this.tail = root.getChild("tail");
        this.tailTip = tail.getChild("tail_tip");
        this.frontLeft = root.getChild("front_left");
        this.frontRight = root.getChild("front_right");
        this.backLeft = root.getChild("back_left");
        this.backRight = root.getChild("back_right");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -2, -9, 10, 4, 18), PartPose.offset(0, 20, 0));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-3, -2, -10, 6, 3, 10)
                        .texOffs(0, 35).addBox(-2.5f, -3, -3, 2, 1, 2)
                        .texOffs(0, 35).mirror().addBox(0.5f, -3, -3, 2, 1, 2),
                PartPose.offset(0, 20, -9));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(32, 22).addBox(-2.5f, 0, -9, 5, 1, 9), PartPose.offset(0, 1, 0));
        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 38).addBox(-3, -1.5f, 0, 6, 3, 10),
                PartPose.offset(0, 20, 9));
        tail.addOrReplaceChild("tail_tip", CubeListBuilder.create().texOffs(32, 38).addBox(-1.5f, -1, 0, 3, 2, 10), PartPose.offset(0, 0.5f, 10));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 51).addBox(-1.5f, 0, -1.5f, 3, 2, 3);
        root.addOrReplaceChild("front_left", leg, PartPose.offset(5.5f, 22, -6));
        root.addOrReplaceChild("front_right", leg, PartPose.offset(-5.5f, 22, -6));
        root.addOrReplaceChild("back_left", leg, PartPose.offset(5.5f, 22, 6));
        root.addOrReplaceChild("back_right", leg, PartPose.offset(-5.5f, 22, 6));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(Caiman c, float limbSwing, float amount, float age, float netHeadYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5f;
        float sway = Mth.sin(age * 0.12f + limbSwing * 0.5f) * (0.15f + amount * 0.4f);
        tail.yRot = sway;
        tailTip.yRot = sway * 1.4f;
        // legs paddle sideways rather than swinging under the body
        float swing = Mth.cos(limbSwing * 0.8f) * 0.8f * amount;
        frontLeft.yRot = backRight.yRot = swing;
        frontRight.yRot = backLeft.yRot = -swing;
        // the jaw snaps during the attack swing and gapes while it lies in wait
        jaw.xRot = attackTime > 0 ? Mth.sin(attackTime * Mth.PI) * 0.7f : (c.isStalking() ? 0.25f : 0);
    }
}
