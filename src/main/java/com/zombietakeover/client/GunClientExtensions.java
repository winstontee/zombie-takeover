package com.zombietakeover.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** How every gun is held and drawn: two-handed at the shoulder instead of like a sword, and kicking back when fired. */
public final class GunClientExtensions implements IClientItemExtensions {
    public static final GunClientExtensions INSTANCE = new GunClientExtensions();

    // Where the gun sits at the hip, and aimed down the sights (first person, before the model's own transform).
    static float HIP_X = 0.56f, HIP_Y = -0.52f, HIP_Z = -0.72f;
    static float SIGHT_X = 0.0f, SIGHT_Y = -0.48f, SIGHT_Z = -0.62f;
    /** Heavy guns are held lower and off to the side when aimed, so they don't fill the screen. */
    static float HEAVY_DROP = 0.12f, HEAVY_SIDE = 0.22f;

    private GunClientExtensions() {}

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return HumanoidModel.ArmPose.CROSSBOW_HOLD;
    }

    /** Held steady in front of you (no sword swing or bob), pushed back and tipped up for a moment on each shot. */
    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partialTick, float equipProcess, float swingProcess) {
        float side = arm == HumanoidArm.RIGHT ? 1f : -1f;
        float kick = ClientGunFx.myRecoil(partialTick);
        float ads = ClientGun.ads(partialTick);
        float smooth = ads * ads * (3f - 2f * ads);
        boolean heavy = stack.getItem() instanceof com.zombietakeover.item.GunItem g
                && (g.gun() == com.zombietakeover.item.Gun.MINIGUN || g.gun() == com.zombietakeover.item.Gun.ROCKET_LAUNCHER);
        float x = lerp(side * HIP_X, side * (SIGHT_X + (heavy ? HEAVY_SIDE : 0f)), smooth);
        float y = lerp(HIP_Y, SIGHT_Y - (heavy ? HEAVY_DROP : 0f), smooth);
        float z = lerp(HIP_Z, SIGHT_Z, smooth);
        // Aimed, the kick is smaller: the gun is braced against the shoulder.
        float kickScale = lerp(1f, 0.5f, smooth);
        pose.translate(x, y - equipProcess * 0.6f, z + kick * 0.10f * kickScale);
        pose.mulPose(Axis.XP.rotationDegrees(kick * 7f * kickScale));
        float r = ClientGun.reload(partialTick);
        if (r >= 0f) {
            float dip = (float) Math.sin(Math.PI * r);
            pose.translate(0f, -0.25f * dip, 0f);
            pose.mulPose(Axis.XP.rotationDegrees(-35f * dip));
            pose.mulPose(Axis.ZP.rotationDegrees(side * 20f * dip));
        }
        return true;
    }
}
