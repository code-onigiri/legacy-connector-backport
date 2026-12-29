package dev.modding.legacyconnector.core.client;

import dev.modding.legacyconnector.host.event.RenderFrameEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.searchtree.PlainTextSearchTree;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

/** The search indexes in the making ({@link GradualSearchIndex}) and the time each frame gives them. Client thread only. */
public final class GradualSearches {
    /** An index of fewer items is made at once, as the game does. */
    static final int MANY = 5000;
    /** Time for each frame: during play, with the creative inventory open, and while a search waits for the rest. */
    private static final long PLAY = 3_000_000, OPEN = 12_000_000, SEARCH = 40_000_000;

    private static final List<GradualSearchIndex<?>> PENDING = new ArrayList<>();
    private static boolean listening;
    private static boolean searching;

    /** A search tree of the game whose text index may be in the making. */
    public interface Tree {
        /** The tree is no longer used. */
        void legacyconnector$drop();
    }

    private GradualSearches() {}

    public static <T> PlainTextSearchTree<T> create(List<T> contents, Function<T, Stream<String>> filler) {
        if (!large(contents)) return PlainTextSearchTree.create(contents, filler);
        if (!listening) {
            listening = true;
            MinecraftForge.EVENT_BUS.addListener((RenderFrameEvent.Post e) -> frame());
        }
        GradualSearchIndex<T> index = new GradualSearchIndex<>(contents, filler);
        PENDING.add(index);
        return index;
    }

    static boolean large(List<?> contents) {
        return contents.size() >= MANY && contents.get(0) instanceof ItemStack;
    }

    /** The index was replaced by a newer one. */
    public static void drop(PlainTextSearchTree<?> index) {
        PENDING.remove(index);
    }

    /** Whether a search made now may miss items. */
    public static boolean incomplete() {
        return !PENDING.isEmpty();
    }

    /** Whether the open screen waits for the results of a search. */
    public static void searching(boolean now) {
        searching = now;
    }

    private static void frame() {
        if (PENDING.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        boolean open = mc.screen instanceof CreativeModeInventoryScreen;
        GradualSearchIndex<?> index = PENDING.get(0);
        index.work(!open ? PLAY : searching ? SEARCH : OPEN, System::nanoTime);
        if (index.done()) PENDING.remove(index);
    }
}
