package dev.modding.legacyconnector.loader.transform;

import java.util.Map;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

final class FastutilForEach {
    static final String ORIGINAL_CONSUMER = "it/unimi/dsi/fastutil/ints/IntObjectBiConsumer";
    static final String COMPAT_CONSUMER = "dev/modding/legacyconnector/compat/jdk/IntObjectBiConsumer";
    private static final String COMPAT = "dev/modding/legacyconnector/compat/jdk/";
    /** Descriptor of a map's unboxed {@code forEach} (after relocation) -> the map interface that declares it. */
    private static final Map<String, String> MAPS = Map.of(
            "(L" + COMPAT_CONSUMER + ";)V", "it/unimi/dsi/fastutil/ints/Int2ObjectMap",
            "(L" + COMPAT + "LongObjectBiConsumer;)V", "it/unimi/dsi/fastutil/longs/Long2ObjectMap",
            "(L" + COMPAT + "ObjectLongBiConsumer;)V", "it/unimi/dsi/fastutil/objects/Object2LongMap",
            "(L" + COMPAT + "ObjectBooleanBiConsumer;)V", "it/unimi/dsi/fastutil/objects/Object2BooleanMap");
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
        return name.equals("forEach") && MAPS.containsKey(desc)
                && hierarchy.isSubclassOf(owner, MAPS.get(desc))
                && hierarchy.resolveMethod(owner, name, desc) != Hierarchy.Lookup.FOUND;
    }
}
