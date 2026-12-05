package com.zombietakeover.client;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.entity.AntidoteTurret;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** A squat steel base and post with a swivelling gun housing; the barrel points where the turret looks. */
public class TurretModel extends HierarchicalModel<AntidoteTurret> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ZombieTakeover.id("antidote_turret"), "main");
    private final ModelPart root;
    private final ModelPart gun;

    public TurretModel(ModelPart root) {
        this.root = root;
        this.gun = root.getChild("gun");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0).addBox(-6, -4, -6, 12, 4, 12), PartPose.offset(0, 24, 0));
        root.addOrReplaceChild("post", CubeListBuilder.create().texOffs(0, 16).addBox(-2, -8, -2, 4, 8, 4), PartPose.offset(0, 20, 0));
        root.addOrReplaceChild("gun", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4, -5, -4, 8, 5, 8)        // housing
                .texOffs(0, 32).addBox(-1, -3.5f, -12, 2, 2, 8),    // barrel, pointing forward (-z)
                PartPose.offset(0, 12, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(AntidoteTurret turret, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        gun.yRot = netHeadYaw * ((float) Math.PI / 180f);
        gun.xRot = headPitch * ((float) Math.PI / 180f);
    }
}
