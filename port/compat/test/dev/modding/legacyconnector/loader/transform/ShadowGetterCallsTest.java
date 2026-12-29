package dev.modding.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** Calls of an interface that a mixin class implements by returning shadow fields. */
class ShadowGetterCallsTest {
    private static final String TARGET = "net/minecraft/client/Example";

    private static byte[] api(boolean second) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE, "example/Api", null, "java/lang/Object", null);
        w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "count", "()I", null, null).visitEnd();
        w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "any", "()Z", null, null).visitEnd();
        if (second) w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "other", "()I", null, null).visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static byte[] mixin() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "example/MixinExample", null, "java/lang/Object", new String[] {"example/Api"});
        var a = w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false);
        var value = a.visitArray("value");
        value.visit(null, Type.getObjectType(TARGET));
        value.visitEnd();
        a.visitEnd();
        var f = w.visitField(Opcodes.ACC_PRIVATE, "field_1", "I", null, null);
        f.visitAnnotation("Lorg/spongepowered/asm/mixin/Shadow;", true).visitEnd();
        f.visitEnd();
        var count = w.visitMethod(Opcodes.ACC_PUBLIC, "count", "()I", null, null);
        count.visitCode();
        count.visitVarInsn(Opcodes.ALOAD, 0);
        count.visitFieldInsn(Opcodes.GETFIELD, "example/MixinExample", "field_1", "I");
        count.visitInsn(Opcodes.IRETURN);
        count.visitMaxs(0, 0);
        var any = w.visitMethod(Opcodes.ACC_PUBLIC, "any", "()Z", null, null);
        any.visitCode();
        Label no = new Label(), end = new Label();
        any.visitVarInsn(Opcodes.ALOAD, 0);
        any.visitFieldInsn(Opcodes.GETFIELD, "example/MixinExample", "field_1", "I");
        any.visitJumpInsn(Opcodes.IFLE, no);
        any.visitInsn(Opcodes.ICONST_1);
        any.visitJumpInsn(Opcodes.GOTO, end);
        any.visitLabel(no);
        any.visitInsn(Opcodes.ICONST_0);
        any.visitLabel(end);
        any.visitInsn(Opcodes.IRETURN);
        any.visitMaxs(0, 0);
        // not a plain getter
        var other = w.visitMethod(Opcodes.ACC_PUBLIC, "other", "()I", null, null);
        other.visitCode();
        other.visitInsn(Opcodes.ICONST_5);
        other.visitInsn(Opcodes.IRETURN);
        other.visitMaxs(0, 0);
        w.visitEnd();
        return w.toByteArray();
    }

    private static byte[] caller() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "example/Caller", null, "java/lang/Object", null);
        for (String[] m : new String[][] {{"count", "()I"}, {"any", "()Z"}}) {
            var v = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, m[0], "(Lnet/minecraft/client/Example;)" + m[1].substring(2), null, null);
            v.visitCode();
            v.visitVarInsn(Opcodes.ALOAD, 0);
            v.visitTypeInsn(Opcodes.CHECKCAST, "example/Api");
            v.visitMethodInsn(Opcodes.INVOKEINTERFACE, "example/Api", m[0], m[1], true);
            v.visitInsn(Opcodes.IRETURN);
            v.visitMaxs(0, 0);
        }
        w.visitEnd();
        return w.toByteArray();
    }

    private static Map<String, byte[]> rewritten(boolean second) {
        Map<String, byte[]> classes = new HashMap<>(Map.of("example/Api", api(second), "example/MixinExample", mixin(), "example/Caller", caller()));
        AccessorCalls.rewrite(classes, new HashMap<>());
        return classes;
    }

    private static boolean callsApi(byte[] caller) {
        ClassNode node = new ClassNode();
        new ClassReader(caller).accept(node, 0);
        return node.methods.stream().flatMap(m -> List.of(m.instructions.toArray()).stream())
                .anyMatch(i -> i instanceof MethodInsnNode m && m.owner.equals("example/Api"));
    }

    @Test
    void readsTheFieldOfTheTarget() throws Exception {
        byte[] caller = rewritten(false).get("example/Caller");
        assertFalse(callsApi(caller));
        ClassNode node = new ClassNode();
        new ClassReader(caller).accept(node, 0);
        assertEquals(2, node.methods.stream().flatMap(m -> List.of(m.instructions.toArray()).stream())
                .filter(i -> i instanceof FieldInsnNode f && f.owner.equals(TARGET) && f.name.equals("field_1")).count());

        // run it against a class with that field
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, TARGET, null, "java/lang/Object", null);
        w.visitField(Opcodes.ACC_PUBLIC, "field_1", "I", null, null).visitEnd();
        var init = w.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        w.visitEnd();
        Map<String, byte[]> made = Map.of("example.Caller", caller, TARGET.replace('/', '.'), w.toByteArray());
        ClassLoader loader = new ClassLoader(null) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                byte[] b = made.get(name);
                if (b == null) throw new ClassNotFoundException(name);
                return defineClass(name, b, 0, b.length);
            }
        };
        Class<?> target = loader.loadClass(TARGET.replace('/', '.')), calls = loader.loadClass("example.Caller");
        Object o = target.getConstructor().newInstance();
        for (int value : new int[] {-3, 0, 1, 7}) {
            target.getField("field_1").setInt(o, value);
            assertEquals(value, calls.getMethod("count", target).invoke(null, o));
            assertEquals(value > 0, calls.getMethod("any", target).invoke(null, o));
        }
    }

    @Test
    void leavesAnInterfaceWithOtherMethodsAlone() {
        assertTrue(callsApi(rewritten(true).get("example/Caller")));
    }
}
