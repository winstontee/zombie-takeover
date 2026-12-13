package com.capybarasurvival.client;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.entity.Anaconda;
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
 * A head and a chain of {@link #SEGMENTS} tapering body segments. Each segment bends by how much the body's yaw changed
 * between the ticks the segments in front of it passed that spot, so the body follows the head's path; a slither wave
 * rides on top. UVs must match ANACONDA in tools/gen_textures.py.
 */
public class AnacondaModel extends HierarchicalModel<Anaconda> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(CapybaraSurvival.id("anaconda"), "main");
    public static final int SEGMENTS = 9;
    /** Ticks of yaw history between neighbouring segments (one segment is 6 px; the snake moves ~2 px a tick). */
    static final int LAG = 3;
    private final ModelPart root, head;
    private final ModelPart[] segments = new ModelPart[SEGMENTS];

    public AnacondaModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        ModelPart parent = head;
        for (int i = 0; i < SEGMENTS; i++) {
            segments[i] = parent.getChild("seg" + i);
            parent = segments[i];
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // the head sits in front of the hitbox centre; the body trails back from it
        PartDefinition parent = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5f, -2, -5, 5, 4, 5),
                PartPose.offset(0, 22, -8));
        for (int i = 0; i < SEGMENTS; i++) {
            CubeListBuilder seg = i < 5 ? CubeListBuilder.create().texOffs(0, 10).addBox(-2, -2, 0, 4, 4, 6)
                    : i < 8 ? CubeListBuilder.create().texOffs(20, 10).addBox(-1.5f, -1.5f, 0, 3, 3, 6)
                    : CubeListBuilder.create().texOffs(38, 10).addBox(-1, -1, 0, 2, 2, 6);
            float dy = i == 5 ? 0.5f : i == 8 ? 0.5f : 0;
            parent = parent.addOrReplaceChild("seg" + i, seg, PartPose.offset(0, dy, i == 0 ? 0 : 6));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(Anaconda a, float limbSwing, float amount, float age, float netHeadYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.3f;
        float[] trail = a.yawTrail;
        float wave = 0.12f + Math.min(amount, 1f) * 0.25f;
        for (int i = 0; i < SEGMENTS; i++) {
            int front = Math.min(i * LAG, Anaconda.TRAIL - 1), back = Math.min((i + 1) * LAG, Anaconda.TRAIL - 1);
            // positive yRot turns a child towards +x; a yaw that grew since then means the front turned left of this segment
            float follow = Mth.wrapDegrees(trail[back] - trail[front]) * Mth.DEG_TO_RAD;
            float slither = Mth.sin(age * 0.25f - i * 0.9f) * wave;
            segments[i].yRot = Mth.clamp(follow, -0.6f, 0.6f) + slither;
        }
    }
}
