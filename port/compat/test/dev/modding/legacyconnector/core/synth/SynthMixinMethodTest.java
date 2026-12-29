package dev.modding.legacyconnector.core.synth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

class SynthMixinMethodTest {
    /** A shim class (they are found by their package) with a method of its own and one that a mod's mixin added; Mixin's annotation cannot be written in source. */
    private static Object shim() throws ReflectiveOperationException {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "legacyconnector/v1_7_10/synthtest/Shim", null, "java/lang/Object", null);
        var init = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();
        for (String name : new String[] {"own", "added"}) {
            var m = cw.visitMethod(Opcodes.ACC_PUBLIC, name, "()I", null, null);
            if (name.equals("added")) {
                var merged = m.visitAnnotation("Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;", true);
                merged.visit("mixin", "some.mod.ChunkMixin");
                merged.visit("priority", 900);
                merged.visitEnd();
            }
            m.visitCode();
            m.visitInsn(Opcodes.ICONST_5);
            m.visitInsn(Opcodes.IRETURN);
            m.visitMaxs(0, 0);
            m.visitEnd();
        }
        cw.visitEnd();
        byte[] bytes = cw.toByteArray();
        return new ClassLoader(SynthMixinMethodTest.class.getClassLoader()) {
            Class<?> define() {
                return defineClass("legacyconnector.v1_7_10.synthtest.Shim", bytes, 0, bytes.length);
            }
        }.define().getConstructor().newInstance();
    }

    @Test
    void callsWhatAMixinAddedToAShimClass() throws Throwable {
        assertEquals(5, Synth.dispatch(shim(), "added", "()I", new Object[0]));
    }

    @Test
    void leavesTheShimsOwnMethodsAlone() throws Throwable {
        assertSame(Synth.NONE, Synth.dispatch(shim(), "own", "()I", new Object[0]));
    }
}
