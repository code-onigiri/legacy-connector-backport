package dev.modding.legacyconnector.loader.transform.compat;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * MOD-SPECIFIC FIX (Thaumcraft 4), kept isolated so it is easy to remove. Mods register aspects for blocks their config turned off, as stacks without
 * an item. Forge 1.7.10's {@code ItemStack.getItemDamage} failed on those, inside the catch of {@code registerObjectTag}, so nothing was registered.
 * Ours answers, and the entry without an item then failed Thaumcraft 4 Tweaks' cache, and with it MineTweaker's reload. The item is asked for here.
 */
public final class NullAspectItemFix {
    private static final String API = "thaumcraft/api/ThaumcraftApi";

    private NullAspectItemFix() {}

    public static void apply(ClassNode node) {
        if (!node.name.equals(API)) return;
        for (MethodNode m : node.methods) {
            // the form with a list of metadata never asked the stack for its damage
            if (!m.name.equals("registerObjectTag") || Type.getArgumentTypes(m.desc).length != 2 || m.tryCatchBlocks.isEmpty()) continue;
            for (AbstractInsnNode insn : m.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode mi) || !mi.desc.startsWith("()L") || !mi.desc.endsWith("/item/Item;")) continue;
                InsnList code = new InsnList();
                code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/util/Objects", "requireNonNull", "(Ljava/lang/Object;)Ljava/lang/Object;", false));
                code.add(new TypeInsnNode(Opcodes.CHECKCAST, Type.getReturnType(mi.desc).getInternalName()));
                m.instructions.insert(insn, code);
            }
        }
    }
}
