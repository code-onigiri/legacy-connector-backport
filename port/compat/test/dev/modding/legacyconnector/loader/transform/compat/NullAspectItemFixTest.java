package dev.modding.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

class NullAspectItemFixTest {
    private static final String API = "thaumcraft/api/ThaumcraftApi", STACK = "game/item/ItemStack", ITEM = "game/item/Item";

    private static ClassNode type(String name) {
        ClassNode node = new ClassNode();
        node.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        return node;
    }

    private static byte[] bytes(ClassNode node) {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        node.accept(writer);
        return writer.toByteArray();
    }

    @Test
    void aStackWithoutAnItemRegistersNothing() throws Exception {
        ClassNode stack = type(STACK);
        var item = stack.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "getItem", "()L" + ITEM + ";", null, null);
        item.visitInsn(Opcodes.ACONST_NULL);
        item.visitInsn(Opcodes.ARETURN);
        item.visitMaxs(1, 0);

        ClassNode api = type(API);
        api.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "registered", "I", null, null);
        // try { getItem(); registered = 1; } catch (Exception e) {}
        var register = api.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "registerObjectTag", "(Ljava/lang/Object;Ljava/lang/Object;)V", null, null);
        Label from = new Label(), to = new Label(), handler = new Label(), end = new Label();
        register.visitTryCatchBlock(from, to, handler, "java/lang/Exception");
        register.visitLabel(from);
        register.visitMethodInsn(Opcodes.INVOKESTATIC, STACK, "getItem", "()L" + ITEM + ";", false);
        register.visitInsn(Opcodes.POP);
        register.visitInsn(Opcodes.ICONST_1);
        register.visitFieldInsn(Opcodes.PUTSTATIC, API, "registered", "I");
        register.visitLabel(to);
        register.visitJumpInsn(Opcodes.GOTO, end);
        register.visitLabel(handler);
        register.visitInsn(Opcodes.POP);
        register.visitLabel(end);
        register.visitInsn(Opcodes.RETURN);
        register.visitMaxs(1, 2);

        NullAspectItemFix.apply(api);

        Map<String, byte[]> classes = Map.of(API.replace('/', '.'), bytes(api), STACK.replace('/', '.'), bytes(stack), ITEM.replace('/', '.'), bytes(type(ITEM)));
        ClassLoader loader = new ClassLoader(getClass().getClassLoader()) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                byte[] b = classes.get(name);
                if (b == null) throw new ClassNotFoundException(name);
                return defineClass(name, b, 0, b.length);
            }
        };
        Class<?> loaded = loader.loadClass(API.replace('/', '.'));
        loaded.getMethod("registerObjectTag", Object.class, Object.class).invoke(null, null, null);
        assertEquals(0, loaded.getField("registered").getInt(null));
    }
}
