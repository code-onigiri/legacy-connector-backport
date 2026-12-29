package dev.modding.legacyconnector.loader.transform.compat;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * MOD-SPECIFIC FIX (HydroEnergy), kept isolated so it is easy to remove. The water of a dam is written straight into the chunk storage and then sent in
 * a packet of the mod's own, which reads the storage through EndlessIDs when that is installed; its mixins do not apply to the layer's storage, so the
 * packet threw and the water stopped after one step. The layer sends such writes to the clients itself, so the packet is left out.
 * <p>
 * The client learnt from that packet (and a mixin on the chunk data) which chunks to draw again when the water level changes; the layer finds them now.
 */
public final class HydroEnergyWaterFix {
    private static final String MOD = "com/sinthoras/hydroenergy/", QUEUE = MOD + "server/HEQueueChunk", PACKET = MOD + "network/packet/HEPacketChunkUpdate",
            LIGHT = MOD + "client/light/HELightManager", BLOCKS = "[L" + MOD + "blocks/HEWaterStill;";
    private static final String WATER = "dev/modding/legacyconnector/v1_7_10/client/HydroEnergyWater";

    private HydroEnergyWaterFix() {}

    public static void apply(ClassNode node) {
        if (node.name.equals(QUEUE)) {
            for (MethodNode m : node.methods) if (m.name.equals("resolve")) skipPacket(m);
        } else if (node.name.equals(LIGHT)) {
            for (MethodNode m : node.methods) if (m.name.equals("triggerLightingUpdate") && m.desc.equals("(IFF)V")) redraw(m);
        }
    }

    /** {@code if (changed) { ...; packet and its sending }}: leaves the block before the packet, to where the {@code if} goes when nothing changed. */
    private static void skipPacket(MethodNode m) {
        LabelNode end = null;
        for (AbstractInsnNode insn : m.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.IFEQ) {
                end = ((JumpInsnNode) insn).label;
            } else if (insn instanceof TypeInsnNode type && type.getOpcode() == Opcodes.NEW && type.desc.equals(PACKET)) {
                if (end == null || m.instructions.indexOf(end) < m.instructions.indexOf(insn)) return;
                // a condition that is always met rather than a goto: the code after it stays reachable and its stack map frames stay valid
                InsnList code = new InsnList();
                code.add(new InsnNode(Opcodes.ICONST_0));
                code.add(new JumpInsnNode(Opcodes.IFEQ, end));
                m.instructions.insertBefore(insn, code);
                return;
            }
        }
    }

    private static void redraw(MethodNode m) {
        InsnList code = new InsnList();
        code.add(new FieldInsnNode(Opcodes.GETSTATIC, MOD + "HE", "waterBlocks", BLOCKS));
        code.add(new VarInsnNode(Opcodes.ILOAD, 0));
        code.add(new VarInsnNode(Opcodes.FLOAD, 1));
        code.add(new VarInsnNode(Opcodes.FLOAD, 2));
        code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, WATER, "levelChanged", "([Ljava/lang/Object;IFF)V", false));
        m.instructions.insert(code);
        m.maxStack = Math.max(m.maxStack, 4);
    }
}
