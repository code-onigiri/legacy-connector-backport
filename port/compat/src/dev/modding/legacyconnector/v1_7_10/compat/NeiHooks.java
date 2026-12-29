package dev.modding.legacyconnector.v1_7_10.compat;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Container;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.org.lwjgl.input.Keyboard;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import org.slf4j.LoggerFactory;

/**
 * The {@code GuiContainerManager} of a NotEnoughItems that runs as a mod, for one container screen. NEI's class transformer puts calls of it
 * into the game's {@code GuiContainer}; the layer's class makes the same calls through this. An error in NEI is logged once for each hook
 * and the screen goes on without that hook's work.
 */
public final class NeiHooks {
    private static final Class<?> TYPE = find();
    private static final Map<String, Method> METHODS = methods();
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

    private final Object manager;

    private NeiHooks(Object manager) {
        this.manager = manager;
    }

    private static Class<?> find() {
        try {
            return Class.forName("codechicken.nei.guihook.GuiContainerManager", false, NeiHooks.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
    }

    private static Map<String, Method> methods() {
        Map<String, Method> found = new java.util.HashMap<>();
        if (TYPE == null) return found;
        for (Method m : TYPE.getMethods()) {
            if (!java.lang.reflect.Modifier.isStatic(m.getModifiers())) found.put(m.getName() + m.getParameterCount(), m);
        }
        return found;
    }

    public static boolean installed() {
        return TYPE != null;
    }

    /** Whether this is one of NEI's own screens. */
    public static boolean ownScreen(GuiContainer gui) {
        for (Class<?> c = gui.getClass(); c != null; c = c.getSuperclass()) if (c.getName().startsWith("codechicken.nei.")) return true;
        return false;
    }

    /** The hooks for a screen, or null without NEI. */
    public static NeiHooks create(GuiContainer gui) {
        if (TYPE == null) return null;
        try {
            return new NeiHooks(TYPE.getConstructor(GuiContainer.class).newInstance(gui));
        } catch (ReflectiveOperationException | LinkageError e) {
            report("<init>", e);
            return null;
        }
    }

    public Object manager() {
        return manager;
    }

    private static void report(String hook, Throwable e) {
        if (FAILED.add(hook)) LoggerFactory.getLogger("LegacyConnector/NEI").error("NotEnoughItems failed in {} (logged once)", hook, e);
    }

    /** Calls a method of the manager; {@code otherwise} when it is missing or fails. */
    private Object call(String name, Object otherwise, Object... args) {
        Method m = METHODS.get(name + args.length);
        if (m == null) return otherwise;
        try {
            Object result = m.invoke(manager, args);
            return result == null ? otherwise : result;
        } catch (InvocationTargetException e) {
            report(name, e.getCause());
        } catch (IllegalAccessException | IllegalArgumentException e) {
            report(name, e);
        }
        return otherwise;
    }

    private boolean ask(String name, Object... args) {
        return Boolean.TRUE.equals(call(name, false, args));
    }

    public void load() {
        call("load", null);
    }

    public void updateScreen() {
        call("updateScreen", null);
    }

    public void preDraw() {
        call("preDraw", null);
    }

    /**
     * The marks on the slots, NEI's panels and the tooltips, over everything the host has drawn. True when NEI drew the tooltips.
     */
    public boolean draw(Container container, int left, int top, int mouseX, int mouseY) {
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(left, top, 0.0F);
            if (container != null) {
                for (Object o : container.inventorySlots) {
                    if (!(o instanceof Slot slot)) continue;
                    call("renderSlotUnderlay", null, slot);
                    call("renderSlotOverlay", null, slot);
                }
            }
            call("renderObjects", null, mouseX, mouseY);
        } finally {
            GL11.glPopMatrix();
        }
        call("renderToolTips", null, mouseX, mouseY);
        return METHODS.containsKey("renderToolTips2") && !FAILED.contains("renderToolTips");
    }

    /** False when the key event is left to the screen: a release, or a NEI without this method. */
    public boolean keyboardInput() {
        int key = Keyboard.getEventKey();
        char c = Keyboard.getEventCharacter();
        // as NEI's handleKeyboardInput; that one ends with a call of the game that 1.7.10 used for input methods
        if (!METHODS.containsKey("keyTyped2") || !(Keyboard.getEventKeyState() || key == 0 && Character.isDefined(c))) return false;
        call("keyTyped", null, c, key);
        return true;
    }

    public boolean lastKeyTyped(int key, char c) {
        return ask("lastKeyTyped", key, c);
    }

    public boolean mouseHotkey() {
        return ask("handleMouseHotkey");
    }

    public void mouseWheel() {
        call("handleMouseWheel", null);
    }

    public boolean mouseClicked(int x, int y, int button) {
        return ask("mouseClicked", x, y, button);
    }

    public boolean overrideMouseUp(int x, int y, int button) {
        return ask("overrideMouseUp", x, y, button);
    }

    public void mouseUp(int x, int y, int button) {
        call("mouseUp", null, x, y, button);
    }

    public void mouseDragged(int x, int y, int button, long time) {
        call("mouseDragged", null, x, y, button, time);
    }

    /** False when NEI cannot take clicks: it has no such method, or that failed before. */
    public boolean slotClick(Slot slot, int slotId, int button, int mode) {
        if (!METHODS.containsKey("handleMouseClick4") || FAILED.contains("handleMouseClick")) return false;
        call("handleMouseClick", null, slot, slotId, button, mode);
        return true;
    }
}
