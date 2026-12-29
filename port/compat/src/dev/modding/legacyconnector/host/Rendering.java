package dev.modding.legacyconnector.host;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.resources.model.BakedModel;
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

    /** Turns a normal by the pose; its length is 1 afterwards. */
    public static org.joml.Vector3f normal(com.mojang.blaze3d.vertex.PoseStack.Pose pose, float x, float y, float z, org.joml.Vector3f to) {
        pose.normal().transform(x, y, z, to);
        return to.lengthSquared() > 0 ? to.normalize() : to;
    }

    /** The variant of 1.21.1 for a model registered by its name alone. 1.20.1 has the plain name for key. */
    private static final String STANDALONE = "standalone";

    public static ModelResourceLocation standalone(ResourceLocation id) {
        return new ModelResourceLocation(id, STANDALONE);
    }

    /**
     * The key 1.20.1 has for the model. Takes any object, so that a class that calls it links on a dedicated server: for a
     * {@link ResourceLocation} the verifier would load the model location, which only the client has.
     */
    public static ResourceLocation key(Object model) {
        return model instanceof ModelResourceLocation m && m.getVariant().equals(STANDALONE) ? modelId(m) : (ResourceLocation) model;
    }

    /** The baked models by the keys of 1.21.1; changes go through to {@code models}. */
    public static java.util.Map<ModelResourceLocation, BakedModel> models(java.util.Map<ResourceLocation, BakedModel> models) {
        Models last = LAST_MODELS.get();
        if (last == null || last.models != models) LAST_MODELS = new java.lang.ref.WeakReference<>(last = new Models(models));
        return last;
    }

    /** One view for one map: who keeps a registry of the models asks whether it still shows the same ones. */
    private static volatile java.lang.ref.WeakReference<Models> LAST_MODELS = new java.lang.ref.WeakReference<>(null);

    private static final class Models extends java.util.AbstractMap<ModelResourceLocation, BakedModel> {
        private final java.util.Map<ResourceLocation, BakedModel> models;

        Models(java.util.Map<ResourceLocation, BakedModel> models) {
            this.models = models;
        }

        private static ResourceLocation of(Object key) {
            return key instanceof ResourceLocation id ? key(id) : null;
        }

        @Override
        public int size() {
            return models.size();
        }

        @Override
        public BakedModel get(Object key) {
            return models.get(of(key));
        }

        @Override
        public boolean containsKey(Object key) {
            return models.containsKey(of(key));
        }

        @Override
        public BakedModel put(ModelResourceLocation key, BakedModel model) {
            return models.put(of(key), model);
        }

        @Override
        public BakedModel remove(Object key) {
            return models.remove(of(key));
        }

        @Override
        public java.util.Set<Entry<ModelResourceLocation, BakedModel>> entrySet() {
            return new java.util.AbstractSet<>() {
                @Override
                public int size() {
                    return models.size();
                }

                @Override
                public java.util.Iterator<Entry<ModelResourceLocation, BakedModel>> iterator() {
                    var each = models.entrySet().iterator();
                    return new java.util.Iterator<>() {
                        @Override
                        public boolean hasNext() {
                            return each.hasNext();
                        }

                        @Override
                        public Entry<ModelResourceLocation, BakedModel> next() {
                            var entry = each.next();
                            var key = entry.getKey() instanceof ModelResourceLocation m ? m : standalone(entry.getKey());
                            return new SimpleEntry<>(key, entry.getValue()) {
                                @Override
                                public BakedModel setValue(BakedModel model) {
                                    entry.setValue(model);
                                    return super.setValue(model);
                                }
                            };
                        }

                        @Override
                        public void remove() {
                            each.remove();
                        }
                    };
                }
            };
        }
    }

    /** The sprites for models baked by hand. Forge 1.20.1 hands none to the listeners. */
    public static java.util.function.Function<net.minecraft.client.resources.model.Material, net.minecraft.client.renderer.texture.TextureAtlasSprite> sprites() {
        return material -> net.minecraft.client.Minecraft.getInstance().getTextureAtlas(material.atlasLocation()).apply(material.texture());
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

    /** The name that errors show for a model which is baked outside of the game's own loading. */
    public static final ResourceLocation BAKED = new ResourceLocation("legacyconnector", "baked");

    public static net.minecraft.client.resources.metadata.animation.AnimationMetadataSection animation(net.minecraft.server.packs.resources.ResourceMetadata metadata) {
        try {
            return metadata.getSection(net.minecraft.client.resources.metadata.animation.AnimationMetadataSection.SERIALIZER)
                    .orElse(net.minecraft.client.resources.metadata.animation.AnimationMetadataSection.EMPTY);
        } catch (java.io.UncheckedIOException e) {
            return net.minecraft.client.resources.metadata.animation.AnimationMetadataSection.EMPTY;
        }
    }

    /** The metadata a sprite was loaded with, as far as 1.20.1 keeps it: the frames of its animation. */
    public static java.util.Optional<net.minecraft.client.resources.metadata.animation.AnimationMetadataSection> animation(net.minecraft.client.renderer.texture.SpriteContents contents) {
        var animated = contents.animatedTexture;
        if (animated == null || animated.frames.isEmpty()) return java.util.Optional.empty();
        var frames = new java.util.ArrayList<net.minecraft.client.resources.metadata.animation.AnimationFrame>();
        for (var f : animated.frames) frames.add(new net.minecraft.client.resources.metadata.animation.AnimationFrame(f.index, f.time));
        return java.util.Optional.of(new net.minecraft.client.resources.metadata.animation.AnimationMetadataSection(frames, contents.width(), contents.height(),
                Math.max(1, animated.frames.get(0).time), animated.interpolateFrames));
    }

    /** 1.20.1 initialises the mods before the game has made its texture manager, and mods bind textures while they load (Mantle's font). */
    public static void bind(int unit, ResourceLocation texture) {
        if (net.minecraft.client.Minecraft.getInstance().getTextureManager() != null) com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(unit, texture);
    }
}
