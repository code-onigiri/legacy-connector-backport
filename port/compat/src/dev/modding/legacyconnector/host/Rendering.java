package dev.modding.legacyconnector.host;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;

public final class Rendering {
    private Rendering() {
    }

    /** The byte offset of the element, or -1 when the format lacks it. */
    public static int offset(VertexFormat format, VertexFormatElement element) {
        int i = format.getElements().indexOf(element);
        return i < 0 ? -1 : format.getOffset(i);
    }

    /** {@code TextureAtlas.getSprite} of 1.21.1, which refuses until the atlas is stitched; 1.20.1 answers null then. */
    public static net.minecraft.client.renderer.texture.TextureAtlasSprite sprite(net.minecraft.client.renderer.texture.TextureAtlas atlas, ResourceLocation id) {
        var sprite = atlas.getSprite(id);
        if (sprite == null) throw new IllegalStateException("Tried to lookup sprite, but atlas is not initialized");
        return sprite;
    }

    /** In 1.20.1 the model location is itself a ResourceLocation with the variant added; this is the one without it. */
    public static ResourceLocation modelId(ModelResourceLocation model) {
        return new ResourceLocation(model.getNamespace(), model.getPath());
    }

    public static void compile(net.minecraft.client.model.geom.ModelPart.Cube cube, com.mojang.blaze3d.vertex.PoseStack.Pose pose,
            com.mojang.blaze3d.vertex.VertexConsumer buffer, int light, int overlay, int color) {
        cube.compile(pose, buffer, light, overlay, (color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, (color >>> 24) / 255.0F);
    }

    /** {@code SpawnerRenderer.renderEntityInSpawner} of 1.21.1; in 1.20.1 it is part of the renderer's own method. */
    public static void entityInSpawner(float partialTick, com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
            net.minecraft.world.entity.Entity entity, net.minecraft.client.renderer.entity.EntityRenderDispatcher dispatcher, double oldSpin, double spin) {
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        float scale = 0.53125F, size = Math.max(entity.getBbWidth(), entity.getBbHeight());
        if (size > 1.0F) scale /= size;
        pose.translate(0.0F, 0.4F, 0.0F);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float) net.minecraft.util.Mth.lerp(partialTick, oldSpin, spin) * 10.0F));
        pose.translate(0.0F, -0.2F, 0.0F);
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-30.0F));
        pose.scale(scale, scale, scale);
        dispatcher.render(entity, 0.0, 0.0, 0.0, 0.0F, partialTick, pose, buffers, light);
        pose.popPose();
    }

    /** {@code ItemEntityRenderer.getSeedForItemStack}: a stack's pile always looks the same. */
    public static int pileSeed(net.minecraft.world.item.ItemStack stack) {
        return stack.isEmpty() ? 187 : net.minecraft.world.item.Item.getId(stack.getItem()) + stack.getDamageValue();
    }

    /** {@code ItemEntityRenderer.renderMultipleFromCount} of 1.21.1: the models of a dropped stack, more of them the more items it holds. */
    public static void pile(net.minecraft.client.renderer.entity.ItemRenderer renderer, com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers,
            int light, net.minecraft.world.item.ItemStack stack, net.minecraft.client.resources.model.BakedModel model, boolean gui3d, net.minecraft.util.RandomSource random) {
        int count = stack.getCount(), models = count > 48 ? 5 : count > 32 ? 4 : count > 16 ? 3 : count > 1 ? 2 : 1;
        float depth = 0.09375F * model.getTransforms().ground.scale.z();
        if (!gui3d) pose.translate(0.0F, 0.0F, -depth * (models - 1) * 0.5F);
        for (int i = 0; i < models; i++) {
            pose.pushPose();
            if (i > 0) {
                float x = (random.nextFloat() * 2.0F - 1.0F) * 0.15F, y = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                if (gui3d) pose.translate(x, y, (random.nextFloat() * 2.0F - 1.0F) * 0.15F);
                else pose.translate(x * 0.5F, y * 0.5F, 0.0F);
            }
            renderer.render(stack, net.minecraft.world.item.ItemDisplayContext.GROUND, false, pose, buffers, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, model);
            pose.popPose();
            if (!gui3d) pose.translate(0.0F, 0.0F, depth);
        }
    }
}
