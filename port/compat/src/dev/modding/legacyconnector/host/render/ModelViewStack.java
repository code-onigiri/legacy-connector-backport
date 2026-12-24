package dev.modding.legacyconnector.host.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

/**
 * RenderSystem's model view stack as the matrix stack it is in 1.21.1. 1.20.1 has a pose stack there, which other code uses too: this one starts from
 * its top whenever that was changed by someone else, and writes to it when the model view matrix is applied.
 */
public final class ModelViewStack extends Matrix4fStack {
    private static ModelViewStack instance;

    private final Matrix4f applied = new Matrix4f();
    private int depth;

    private ModelViewStack() {
        super(64);
    }

    public static Matrix4fStack get() {
        if (instance == null) instance = new ModelViewStack();
        ModelViewStack s = instance;
        Matrix4f top = RenderSystem.getModelViewStack().last().pose();
        if (s.depth == 0 && !s.applied.equals(top)) {
            s.set(top);
            s.applied.set(top);
        }
        return s;
    }

    /** 1.21.1's {@code RenderSystem.applyModelViewMatrix}. */
    public static void apply() {
        if (instance != null) {
            PoseStack.Pose top = RenderSystem.getModelViewStack().last();
            // changes by 1.20.1 code alone stay as they are
            if (instance.depth > 0 || instance.applied.equals(top.pose())) {
                top.pose().set(instance);
                instance.applied.set(instance);
            }
        }
        RenderSystem.applyModelViewMatrix();
    }

    @Override
    public Matrix4fStack pushMatrix() {
        depth++;
        return super.pushMatrix();
    }

    @Override
    public Matrix4fStack popMatrix() {
        depth--;
        return super.popMatrix();
    }
}
