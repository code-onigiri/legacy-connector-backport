package dev.modding.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

class HydroEnergyRenderingFixTest {
    @Test
    void theConfigAsksForOrdinaryBlocks() throws Exception {
        String config = "com/sinthoras/hydroenergy/config/HEConfig";
        ClassNode node = new ClassNode();
        node.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, config, null, "java/lang/Object", null);
        node.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "useLimitedRendering", "Z", null, null);
        var read = node.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "syncronizeConfiguration", "()V", null, null);
        read.visitInsn(Opcodes.RETURN);
        read.visitMaxs(0, 0);

        HydroEnergyRenderingFix.apply(node);

        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        byte[] bytes = writer.toByteArray();
        Class<?> loaded = new ClassLoader(getClass().getClassLoader()) {
            Class<?> define() {
                return defineClass(config.replace('/', '.'), bytes, 0, bytes.length);
            }
        }.define();
        loaded.getMethod("syncronizeConfiguration").invoke(null);
        assertTrue(loaded.getField("useLimitedRendering").getBoolean(null));
    }
}
