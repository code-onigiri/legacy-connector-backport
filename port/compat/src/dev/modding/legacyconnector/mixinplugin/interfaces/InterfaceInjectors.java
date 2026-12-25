package dev.modding.legacyconnector.mixinplugin.interfaces;

import dev.modding.legacyconnector.core.util.SrgReflect;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.transformer.ClassInfo;

/** Calls the handlers of a mixin on an interface that have {@link Inject}, once Mixin has merged them into the interface. */
public final class InterfaceInjectors {
    private static final String INJECT = Type.getDescriptor(Inject.class);
    private static final String INFO = Type.getInternalName(CallbackInfo.class), RETURNABLE = Type.getInternalName(CallbackInfoReturnable.class);

    private InterfaceInjectors() {}

    /** Forge 1.20.1 has no MixinExtras of its own: the loader adds the library ({@code BundledLibraries}), and nobody else starts it. */
    public static void startMixinExtras() {
        try {
            com.llamalad7.mixinextras.MixinExtrasBootstrap.init();
        } catch (LinkageError | RuntimeException e) {
            System.err.println("[LegacyConnector] MixinExtras did not start, the mixins that use it will not work: " + e);
        }
    }

    /** What is left to do when Mixin has applied a mixin to a class. */
    public static void finish(ClassNode target, ClassNode mixin) {
        apply(target, mixin);
        repairSuperCalls(target, mixin);
    }

    public static void apply(ClassNode target, ClassNode mixin) {
        if ((target.access & Opcodes.ACC_INTERFACE) == 0) return;
        for (MethodNode handler : mixin.methods) {
            if (handler.invisibleAnnotations == null) continue;
            for (AnnotationNode a : handler.invisibleAnnotations) {
                if (a.desc.equals(INJECT)) apply(target, mixin, handler, values(a));
            }
        }
    }

    /**
     * A mixin with {@code implements I} can call {@code I.super.method()}. When the target has the interface from a super class, this Mixin turns the call
     * into one of that class and leaves the mark of an interface call on it; an interface has to be declared by the class itself for such a call.
     */
    public static void repairSuperCalls(ClassNode target, ClassNode mixin) {
        if (mixin.interfaces.isEmpty()) return;
        for (MethodNode method : target.methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (insn.getOpcode() != Opcodes.INVOKESPECIAL || !(insn instanceof MethodInsnNode call) || !call.itf || call.owner.equals(target.name)
                        || target.interfaces.contains(call.owner)) continue;
                ClassInfo owner = ClassInfo.forName(call.owner);
                if (owner == null || owner.isInterface()) target.interfaces.add(call.owner); else call.itf = false;
            }
        }
    }

    private static void apply(ClassNode target, ClassNode mixin, MethodNode handler, Map<String, Object> inject) {
        String at = String.valueOf(values((AnnotationNode) ((List<?>) inject.get("at")).get(0)).get("value"));
        if (!at.equals("HEAD") && !at.equals("RETURN")) throw new IllegalStateException(mixin.name + "." + handler.name + ": no injection at " + at + " in an interface");
        int found = 0;
        for (Object selector : (List<?>) inject.get("method")) {
            String text = String.valueOf(selector);
            int descriptor = text.indexOf('(');
            String name = descriptor < 0 ? text : text.substring(0, descriptor);
            Set<String> srg = SrgReflect.methodNames(target.name.replace('/', '.'), name);
            for (MethodNode method : new ArrayList<>(target.methods)) {
                if (!method.name.equals(name) && !srg.contains(method.name)) continue;
                if (descriptor >= 0 ? !method.desc.equals(text.substring(descriptor)) : !takes(handler, method)) continue;
                if ((method.access & Opcodes.ACC_ABSTRACT) != 0) continue;
                inject(target, method, name, handler, at.equals("HEAD"), Boolean.TRUE.equals(inject.get("cancellable")));
                found++;
                break;
            }
        }
        if (found >= (inject.get("require") instanceof Integer i ? i : 1)) return;
        throw new IllegalStateException(mixin.name + "." + handler.name + ": " + target.name + " has no method " + inject.get("method"));
    }

    /** True when the handler's parameters before the callback are the ones of the method, or when it has the callback alone. */
    private static boolean takes(MethodNode handler, MethodNode method) {
        Type[] own = Type.getArgumentTypes(handler.desc), others = Type.getArgumentTypes(method.desc);
        return own.length == 1 || own.length == others.length + 1 && List.of(own).subList(0, others.length).equals(List.of(others));
    }

    private static void inject(ClassNode target, MethodNode method, String name, MethodNode handler, boolean head, boolean cancellable) {
        if (head) {
            method.instructions.insert(call(target, method, name, handler, true, cancellable));
            return;
        }
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (insn.getOpcode() >= Opcodes.IRETURN && insn.getOpcode() <= Opcodes.RETURN) {
                method.instructions.insertBefore(insn, call(target, method, name, handler, false, cancellable));
            }
        }
    }

    private static InsnList call(ClassNode target, MethodNode method, String name, MethodNode handler, boolean head, boolean cancellable) {
        Type returned = Type.getReturnType(method.desc);
        boolean isVoid = returned.getSort() == Type.VOID, isStatic = (method.access & Opcodes.ACC_STATIC) != 0;
        String info = isVoid ? INFO : RETURNABLE;
        int value = method.maxLocals, callback = value + (isVoid ? 0 : returned.getSize());
        method.maxLocals = callback + 1;
        InsnList out = new InsnList();
        // the value stays on the stack for the return instruction, the callback gets a copy
        if (!head && !isVoid) {
            out.add(new InsnNode(returned.getSize() == 2 ? Opcodes.DUP2 : Opcodes.DUP));
            out.add(new VarInsnNode(returned.getOpcode(Opcodes.ISTORE), value));
        }
        out.add(new TypeInsnNode(Opcodes.NEW, info));
        out.add(new InsnNode(Opcodes.DUP));
        out.add(new LdcInsnNode(name));
        out.add(new InsnNode(cancellable ? Opcodes.ICONST_1 : Opcodes.ICONST_0));
        boolean object = returned.getSort() >= Type.ARRAY;
        if (!head && !isVoid) out.add(new VarInsnNode(returned.getOpcode(Opcodes.ILOAD), value));
        out.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, info, "<init>",
                head || isVoid ? "(Ljava/lang/String;Z)V" : "(Ljava/lang/String;Z" + (object ? "Ljava/lang/Object;" : returned.getDescriptor()) + ")V"));
        out.add(new VarInsnNode(Opcodes.ASTORE, callback));
        boolean handlerStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        if (!handlerStatic) out.add(new VarInsnNode(Opcodes.ALOAD, 0));
        if (Type.getArgumentTypes(handler.desc).length > 1) {
            int local = isStatic ? 0 : 1;
            for (Type t : Type.getArgumentTypes(method.desc)) {
                out.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), local));
                local += t.getSize();
            }
        }
        out.add(new VarInsnNode(Opcodes.ALOAD, callback));
        out.add(new MethodInsnNode(handlerStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, target.name, merged(target, handler), handler.desc, true));
        if (!cancellable) return out;
        LabelNode on = new LabelNode();
        out.add(new VarInsnNode(Opcodes.ALOAD, callback));
        out.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, info, "isCancelled", "()Z"));
        out.add(new JumpInsnNode(Opcodes.IFEQ, on));
        if (!isVoid) {
            out.add(new VarInsnNode(Opcodes.ALOAD, callback));
            out.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, info, object ? "getReturnValue" : "getReturnValue" + returned.getDescriptor(),
                    "()" + (object ? "Ljava/lang/Object;" : returned.getDescriptor())));
            if (object) out.add(new TypeInsnNode(Opcodes.CHECKCAST, returned.getInternalName()));
        }
        out.add(new InsnNode(returned.getOpcode(Opcodes.IRETURN)));
        out.add(on);
        return out;
    }

    /** The name the handler has in the target: Mixin gives the synthetic methods it merges a name of their own ({@code md<session>$name$<number>}). */
    private static String merged(ClassNode target, MethodNode handler) {
        for (MethodNode m : target.methods) {
            if (m.desc.equals(handler.desc) && (m.name.equals(handler.name) || m.name.startsWith("md") && m.name.contains("$" + handler.name + "$"))) return m.name;
        }
        throw new IllegalStateException(target.name + " did not get the method " + handler.name + handler.desc);
    }

    private static Map<String, Object> values(AnnotationNode a) {
        Map<String, Object> out = new HashMap<>();
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) out.put((String) a.values.get(i), a.values.get(i + 1));
        return out;
    }
}
