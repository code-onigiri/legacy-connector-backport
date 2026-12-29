package dev.modding.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

class HydroEnergyWaterFixTest {
    private static final String QUEUE = "com/sinthoras/hydroenergy/server/HEQueueChunk", PACKET = "com/sinthoras/hydroenergy/network/packet/HEPacketChunkUpdate";

    /** {@code if (changed) new HEPacketChunkUpdate(); return changed;}: the packet class does not exist here, so making it would throw. */
    @Test
    void thePacketIsNotMadeAndTheResultStays() throws Exception {
        ClassNode node = new ClassNode();
        node.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, QUEUE, null, "java/lang/Object", null);
        var m = node.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "resolve", "(Z)Z", null, null);
        Label end = new Label();
        m.visitVarInsn(Opcodes.ILOAD, 0);
        m.visitJumpInsn(Opcodes.IFEQ, end);
        m.visitTypeInsn(Opcodes.NEW, PACKET);
        m.visitInsn(Opcodes.POP);
        m.visitLabel(end);
        m.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
        m.visitVarInsn(Opcodes.ILOAD, 0);
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(1, 1);

        HydroEnergyWaterFix.apply(node);

        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        byte[] bytes = writer.toByteArray();
        Class<?> loaded = new ClassLoader(getClass().getClassLoader()) {
            Class<?> define() {
                return defineClass(QUEUE.replace('/', '.'), bytes, 0, bytes.length);
            }
        }.define();
        assertEquals(true, loaded.getMethod("resolve", boolean.class).invoke(null, true));
        assertEquals(false, loaded.getMethod("resolve", boolean.class).invoke(null, false));
    }
}
