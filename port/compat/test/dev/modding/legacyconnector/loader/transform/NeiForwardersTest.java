package dev.modding.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The empty methods NEI expects its own class transformer to fill in. */
class NeiForwardersTest {
    private static final String GUI = "legacyconnector/v1_7_10/net/minecraft/client/gui/inventory/GuiContainer";
    private static final String SLOT = "legacyconnector/v1_7_10/net/minecraft/inventory/Slot";

    private static ClassNode owner(String name, String method, String desc) {
        ClassNode node = new ClassNode();
        node.name = name;
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, method, desc, null, null);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods = new java.util.ArrayList<>(List.of(m));
        return node;
    }

    private static MethodInsnNode call(ClassNode node) {
        for (AbstractInsnNode i : node.methods.get(0).instructions) if (i instanceof MethodInsnNode m) return m;
        return null;
    }

    @Test
    void unusedKeysGoBackToTheScreen() {
        ClassNode node = owner("codechicken/nei/guihook/GuiContainerManager", "callKeyTyped", "(L" + GUI + ";CI)V");
        assertEquals(1, NeiForwarders.apply(node));
        MethodInsnNode call = call(node);
        assertEquals("mcc$callKeyTyped(CI)V", call.name + call.desc);
        assertEquals(3, node.methods.get(0).maxStack);
    }

    @Test
    void slotClicksReachTheScreen() {
        ClassNode node = owner("codechicken/nei/guihook/DefaultSlotClickHandler", "callHandleMouseClick", "(L" + GUI + ";L" + SLOT + ";III)V");
        assertEquals(1, NeiForwarders.apply(node));
        MethodInsnNode call = call(node);
        assertEquals("mcc$handleMouseClick(L" + SLOT + ";III)V", call.name + call.desc);
        assertEquals(5, node.methods.get(0).maxStack);
    }

    @Test
    void otherClassesAreLeftAlone() {
        ClassNode node = owner("example/GuiContainerManager", "callKeyTyped", "(L" + GUI + ";CI)V");
        assertEquals(0, NeiForwarders.apply(node));
        assertNull(call(node));
    }
}
