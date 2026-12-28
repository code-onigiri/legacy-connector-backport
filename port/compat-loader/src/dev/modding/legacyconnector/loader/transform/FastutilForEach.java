package dev.modding.legacyconnector.loader.transform;

import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

final class FastutilForEach {
    static final String ORIGINAL_CONSUMER = "it/unimi/dsi/fastutil/ints/IntObjectBiConsumer";
    static final String COMPAT_CONSUMER = "dev/modding/legacyconnector/compat/jdk/IntObjectBiConsumer";
    private static final String INT_MAP = "it/unimi/dsi/fastutil/ints/Int2ObjectMap";
    private static final String SPECIALIZED = "(L" + COMPAT_CONSUMER + ";)V";
    private static final String BOXED = "(Ljava/util/function/BiConsumer;)V";

    private FastutilForEach() {}

    static int apply(ClassNode node, Hierarchy hierarchy) {
        int count = 0;
        for (var method : node.methods) {
            for (var insn : method.instructions) {
                if (insn instanceof MethodInsnNode call && call.getOpcode() != Opcodes.INVOKESTATIC
                        && needsBoxedOverload(call.owner, call.name, call.desc, hierarchy)) {
                    call.desc = BOXED;
                    count++;
                } else if (insn instanceof InvokeDynamicInsnNode indy) {
                    for (int i = 0; i < indy.bsmArgs.length; i++) {
                        if (indy.bsmArgs[i] instanceof Handle handle && handle.getTag() != Opcodes.H_INVOKESTATIC
                                && needsBoxedOverload(handle.getOwner(), handle.getName(), handle.getDesc(), hierarchy)) {
                            indy.bsmArgs[i] = new Handle(handle.getTag(), handle.getOwner(), handle.getName(), BOXED, handle.isInterface());
                            count++;
                        }
                    }
                }
            }
        }
        return count;
    }

    private static boolean needsBoxedOverload(String owner, String name, String desc, Hierarchy hierarchy) {
        return name.equals("forEach") && desc.equals(SPECIALIZED)
                && hierarchy.isSubclassOf(owner, INT_MAP)
                && hierarchy.resolveMethod(owner, name, desc) != Hierarchy.Lookup.FOUND;
    }
}
