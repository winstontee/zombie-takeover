package com.capybarasurvival.client;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.entity.Predator;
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
 * A long, low big cat: jaguar (drawn at 1.1×, stockier texture) and puma share it.
 * Stalking drops the body and head low; sprinting stretches the stride.
 * UVs must match BIG_CAT in tools/gen_textures.py.
 */
public class BigCatModel<T extends Predator> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(CapybaraSurvival.id("big_cat"), "main");
    private final ModelPart root, body, head, tail, frontLeft, frontRight, backLeft, backRight;

    public BigCatModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.tail = root.getChild("tail");
        this.frontLeft = root.getChild("front_left");
        this.frontRight = root.getChild("front_right");
        this.backLeft = root.getChild("back_left");
        this.backRight = root.getChild("back_right");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -4, -9, 8, 8, 18), PartPose.offset(0, 13, 0));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-3.5f, -3.5f, -6, 7, 7, 6)
                        .texOffs(26, 26).addBox(-2, -0.5f, -8, 4, 3, 2)
                        .texOffs(38, 26).addBox(-3, -5, -3, 2, 2, 1)
                        .texOffs(38, 26).mirror().addBox(1, -5, -3, 2, 2, 1),
                PartPose.offset(0, 11, -8));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(12, 40).addBox(-1, -1, 0, 2, 2, 12),
                PartPose.offsetAndRotation(0, 10, 8.5f, -0.9f, 0, 0));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 40).addBox(-1.5f, 0, -1.5f, 3, 7, 3);
        root.addOrReplaceChild("front_left", leg, PartPose.offset(2.5f, 17, -6));
        root.addOrReplaceChild("front_right", leg, PartPose.offset(-2.5f, 17, -6));
        root.addOrReplaceChild("back_left", leg, PartPose.offset(2.5f, 17, 6.5f));
        root.addOrReplaceChild("back_right", leg, PartPose.offset(-2.5f, 17, 6.5f));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(T cat, float limbSwing, float amount, float age, float netHeadYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        float swing = Mth.cos(limbSwing * 0.6662f) * 1.4f * amount;
        frontLeft.xRot = backRight.xRot = swing;
        frontRight.xRot = backLeft.xRot = -swing;
        tail.yRot = Mth.sin(age * 0.08f) * 0.25f;
        tail.xRot = -0.9f + amount * 0.5f;
        if (cat.isStalking()) {
            // belly low, head level with the shoulders, legs bent
            body.y += 3;
            head.y += 4;
            head.xRot = 0.1f;
            tail.y += 3;
            tail.xRot = -0.2f;
            for (ModelPart leg : new ModelPart[]{frontLeft, frontRight, backLeft, backRight}) {
                leg.y += 3;
                leg.xRot *= 0.4f;
                leg.zRot = (leg.x > 0 ? -1 : 1) * 0.35f;
            }
        }
    }
}
