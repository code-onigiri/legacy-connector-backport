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

    /** In 1.20.1 the model location is itself a ResourceLocation with the variant added; this is the one without it. */
    public static ResourceLocation modelId(ModelResourceLocation model) {
        return new ResourceLocation(model.getNamespace(), model.getPath());
    }
}
