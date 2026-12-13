package com.zombietakeover.client;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.entity.Civilian;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

import java.util.function.Function;

/** Player-shaped mob with its own skin. */
public class HumanRenderer<T extends Mob> extends HumanoidMobRenderer<T, PlayerModel<T>> {
    private final Function<T, ResourceLocation> texture;

    public HumanRenderer(EntityRendererProvider.Context ctx, Function<T, ResourceLocation> texture) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        this.texture = texture;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) { return texture.apply(entity); }

    /** Civilians and guards hold guns two-handed at the shoulder, aimed where they look. */
    @Override
    public void render(T entity, float yaw, float partialTicks, com.mojang.blaze3d.vertex.PoseStack pose,
                       net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        boolean gun = isGun(entity.getMainHandItem());
        getModel().rightArmPose = gun ? net.minecraft.client.model.HumanoidModel.ArmPose.CROSSBOW_HOLD
                : entity.getMainHandItem().isEmpty() ? net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY
                : net.minecraft.client.model.HumanoidModel.ArmPose.ITEM;
        getModel().leftArmPose = gun || entity.getOffhandItem().isEmpty() ? net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY
                : net.minecraft.client.model.HumanoidModel.ArmPose.ITEM;
        super.render(entity, yaw, partialTicks, pose, buffers, light);
    }

    static boolean isGun(net.minecraft.world.item.ItemStack stack) {
        return !stack.isEmpty() && com.zombietakeover.item.GunPose.isGun(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    static ResourceLocation skin(String name) {
        return ZombieTakeover.id("textures/entity/" + name + ".png");
    }

    private static final ResourceLocation[] CIVILIANS = { skin("civilian_0"), skin("civilian_1"), skin("civilian_2") };

    static ResourceLocation civilianSkin(Civilian c) {
        return CIVILIANS[Math.floorMod(c.getVariant(), CIVILIANS.length)];
    }
}
