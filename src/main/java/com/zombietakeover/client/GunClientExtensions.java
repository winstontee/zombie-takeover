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

    private GunClientExtensions() {}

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
        pose.translate(side * 0.56f, -0.52f - equipProcess * 0.6f, -0.72f + kick * 0.10f);
        pose.mulPose(Axis.XP.rotationDegrees(kick * 7f));
        return true;
    }
}
