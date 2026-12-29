package dev.modding.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * NotEnoughItems ships three empty methods that its class transformer fills in with calls of members it adds to the game's
 * {@code GuiContainer}. That class is the layer's own here and is never transformed, so they are filled in with calls of its members.
 */
public final class NeiForwarders {
    private static final String GUI = "legacyconnector/v1_7_10/net/minecraft/client/gui/inventory/GuiContainer";
    private static final String MANAGER = "codechicken/nei/guihook/GuiContainerManager";
    private static final String SLOT_CLICKS = "codechicken/nei/guihook/DefaultSlotClickHandler";

    private NeiForwarders() {}

    /** Returns the number of methods filled in. */
    public static int apply(ClassNode node) {
        if (!node.name.equals(MANAGER) && !node.name.equals(SLOT_CLICKS)) return 0;
        int filled = 0;
        for (MethodNode method : node.methods) {
            if ((method.access & Opcodes.ACC_STATIC) == 0) continue;
            Type[] args = Type.getArgumentTypes(method.desc);
            if (args.length == 0 || !args[0].getInternalName().equals(GUI)) continue;
            InsnList body = new InsnList();
            if (node.name.equals(MANAGER) && method.name.equals("getManager")) {
                body.add(new VarInsnNode(Opcodes.ALOAD, 0));
                body.add(new LdcInsnNode(Type.getObjectType(MANAGER)));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, GUI, "mcc$neiManager", "(L" + GUI + ";Ljava/lang/Class;)Ljava/lang/Object;", false));
                body.add(new TypeInsnNode(Opcodes.CHECKCAST, MANAGER));
                body.add(new InsnNode(Opcodes.ARETURN));
            } else if (method.name.equals("callKeyTyped") || method.name.equals("callHandleMouseClick")) {
                int local = 0;
                for (Type arg : args) {
                    body.add(new VarInsnNode(arg.getOpcode(Opcodes.ILOAD), local));
                    local += arg.getSize();
                }
                String target = method.name.equals("callKeyTyped") ? "mcc$callKeyTyped" : "mcc$handleMouseClick";
                Type[] rest = java.util.Arrays.copyOfRange(args, 1, args.length);
                body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, GUI, target, Type.getMethodDescriptor(Type.VOID_TYPE, rest), false));
                body.add(new InsnNode(Opcodes.RETURN));
            } else {
                continue;
            }
            method.instructions = body;
            method.tryCatchBlocks = new java.util.ArrayList<>();
            method.localVariables = null;
            int slots = (Type.getArgumentsAndReturnSizes(method.desc) >> 2) - 1; // that count includes a receiver
            method.maxStack = Math.max(2, slots);
            method.maxLocals = slots;
            filled++;
        }
        return filled;
    }
}
