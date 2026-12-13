package com.capybarasurvival.client;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.entity.Anaconda;
import com.capybarasurvival.entity.Caiman;
import com.capybarasurvival.entity.Predator;
import com.capybarasurvival.entity.WildCapybara;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** The mob renderers: each draws one model with one generated texture. */
public final class Renderers {
    private Renderers() {}

    static ResourceLocation texture(String name) { return CapybaraSurvival.id("textures/entity/" + name + ".png"); }

    public static class Capybara extends MobRenderer<WildCapybara, CapybaraModel<WildCapybara>> {
        private static final ResourceLocation TEXTURE = texture("capybara");

        public Capybara(EntityRendererProvider.Context ctx) {
            super(ctx, new CapybaraModel<>(ctx.bakeLayer(CapybaraModel.LAYER)), 0.5f);
        }

        @Override
        public ResourceLocation getTextureLocation(WildCapybara e) { return TEXTURE; }

        @Override
        protected void scale(WildCapybara e, PoseStack pose, float partialTick) {
            if (e.isBaby()) pose.scale(0.5f, 0.5f, 0.5f);
        }
    }

    /** Jaguar and puma: same body, different coat and size. */
    public static class BigCat<T extends Predator> extends MobRenderer<T, BigCatModel<T>> {
        private final ResourceLocation tex;
        private final float size;

        public BigCat(EntityRendererProvider.Context ctx, String texture, float size) {
            super(ctx, new BigCatModel<>(ctx.bakeLayer(BigCatModel.LAYER)), 0.6f * size);
            this.tex = texture(texture);
            this.size = size;
        }

        @Override
        public ResourceLocation getTextureLocation(T e) { return tex; }

        @Override
        protected void scale(T e, PoseStack pose, float partialTick) { pose.scale(size, size, size); }
    }

    public static class CaimanRenderer extends MobRenderer<Caiman, CaimanModel> {
        private static final ResourceLocation TEXTURE = texture("caiman");

        public CaimanRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new CaimanModel(ctx.bakeLayer(CaimanModel.LAYER)), 0.7f);
        }

        @Override
        public ResourceLocation getTextureLocation(Caiman e) { return TEXTURE; }
    }

    public static class AnacondaRenderer extends MobRenderer<Anaconda, AnacondaModel> {
        private static final ResourceLocation TEXTURE = texture("anaconda");

        public AnacondaRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new AnacondaModel(ctx.bakeLayer(AnacondaModel.LAYER)), 0.5f);
        }

        @Override
        public ResourceLocation getTextureLocation(Anaconda e) { return TEXTURE; }
    }
}
