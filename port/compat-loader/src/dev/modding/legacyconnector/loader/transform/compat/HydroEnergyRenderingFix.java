package dev.modding.legacyconnector.loader.transform.compat;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * MOD-SPECIFIC FIX (HydroEnergy), kept isolated so it is easy to remove. It draws the water of its dams with a geometry shader over its own vertex
 * arrays, which the layer's programs do not run, so the water was invisible. The mod can also draw it as ordinary blocks, and chooses that itself
 * when Angelica is installed; it is told to do so here after it has read its config.
 */
public final class HydroEnergyRenderingFix {
    private static final String CONFIG = "com/sinthoras/hydroenergy/config/HEConfig", LIMITED = "useLimitedRendering";

    private HydroEnergyRenderingFix() {}

    public static void apply(ClassNode node) {
        if (!node.name.equals(CONFIG) || node.fields.stream().noneMatch(f -> f.name.equals(LIMITED) && f.desc.equals("Z"))) return;
        for (MethodNode m : node.methods) {
            if (!m.name.equals("syncronizeConfiguration")) continue;
            for (AbstractInsnNode insn : m.instructions.toArray()) {
                if (insn.getOpcode() != Opcodes.RETURN) continue;
                InsnList code = new InsnList();
                code.add(new InsnNode(Opcodes.ICONST_1));
                code.add(new FieldInsnNode(Opcodes.PUTSTATIC, CONFIG, LIMITED, "Z"));
                m.instructions.insertBefore(insn, code);
                m.maxStack = Math.max(m.maxStack, 1);
            }
        }
    }
}
