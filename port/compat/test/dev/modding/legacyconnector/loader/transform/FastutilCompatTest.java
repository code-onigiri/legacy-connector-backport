package dev.modding.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.objectweb.asm.Opcodes.*;

import dev.modding.legacyconnector.loader.LegacyVersion;
import dev.modding.legacyconnector.loader.mapping.McpMappings;
import dev.modding.legacyconnector.loader.shim.ClassInfo;
import dev.modding.legacyconnector.loader.shim.ShimIndex;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.lang.invoke.MethodHandles;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.tree.ClassNode;

class FastutilCompatTest {
    @Test
    void linksPrimitiveLambdaAndInheritedForEachAgainstHostFastutil() throws Exception {
        String owner = Type.getInternalName(FastutilCompatTest.class) + "$LegacyMap";
        String parent = Type.getInternalName(Int2ObjectOpenHashMap.class);
        String consumer = "Lit/unimi/dsi/fastutil/ints/IntObjectBiConsumer;";
        String callback = "(ILjava/lang/Object;)V";
        String collector = "(Ljava/util/Map;ILjava/lang/Object;)V";
        Handle metafactory = new Handle(H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;"
                        + "Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);
        ClassWriter original = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        original.visit(V17, ACC_PUBLIC | ACC_SUPER, owner, null, parent, null);
        var init = original.visitMethod(ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(ALOAD, 0);
        init.visitMethodInsn(INVOKESPECIAL, parent, "<init>", "()V", false);
        init.visitInsn(RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();

        var register = original.visitMethod(ACC_PUBLIC, "register", "(Ljava/util/Map;)V", null, null);
        register.visitCode();
        register.visitVarInsn(ALOAD, 0);
        register.visitVarInsn(ALOAD, 1);
        register.visitInvokeDynamicInsn("accept", "(Ljava/util/Map;)" + consumer, metafactory, Type.getMethodType(callback),
                new Handle(H_INVOKESTATIC, Type.getInternalName(FastutilCompatTest.class), "record", collector, false), Type.getMethodType(callback));
        register.visitMethodInsn(INVOKEVIRTUAL, owner, "forEach", "(" + consumer + ")V", false);
        register.visitInsn(RETURN);
        register.visitMaxs(0, 0);
        register.visitEnd();
        original.visitEnd();

        ClassNode translated = new ClassNode();
        var remapper = new LegacyRemapper(LegacyVersion.V1_7_10, new McpMappings(Map.of(), Map.of()), null, null);
        new ClassReader(original.toByteArray()).accept(new ClassRemapper(translated, remapper), 0);
        var hierarchy = new Hierarchy(ShimIndex.empty(), getClass().getClassLoader());
        hierarchy.addLocal(ClassInfo.of(translated));
        assertEquals(1, FastutilForEach.apply(translated, hierarchy));
        ClassWriter output = new ClassWriter(0);
        translated.accept(output);
        Class<?> loaded = MethodHandles.lookup().defineClass(output.toByteArray());
        @SuppressWarnings("unchecked")
        var map = (Int2ObjectOpenHashMap<String>) loaded.getConstructor().newInstance();
        map.put(0, "zero");
        map.put(-1000, "negative");
        var visited = new HashMap<Integer, Object>();
        loaded.getMethod("register", Map.class).invoke(map, visited);
        assertEquals(Map.of(0, "zero", -1000, "negative"), visited);
    }

    static void record(Map<Integer, Object> visited, int key, Object value) {
        visited.put(key, value);
    }
}
