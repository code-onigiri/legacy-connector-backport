package dev.modding.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.searchtree.PlainTextSearchTree;
import org.junit.jupiter.api.Test;

public class GradualSearchIndexTest {
    private static final List<String> ITEMS = List.of("Iron Ingot/Fe", "Gold Ingot/Au", "Iron Gear/a gear", "Stone/");
    private static final Function<String, Stream<String>> LINES = s -> Stream.of(s.split("/"));

    @Test
    void findsTheSameInTheSameOrderAsTheGame() {
        var game = PlainTextSearchTree.create(ITEMS, LINES);
        var index = new GradualSearchIndex<>(ITEMS, LINES);
        index.work(Long.MAX_VALUE, () -> 0);
        assertTrue(index.done());
        for (String text : List.of("i", "iron", "ingot", "gear", "fe", "ot", "stone", "nothing", "ingot/")) {
            assertEquals(game.search(text), index.search(text), text);
        }
    }

    @Test
    void stopsWhenItsTimeIsUpAndFindsWhatItHas() {
        var index = new GradualSearchIndex<>(ITEMS, LINES);
        long[] now = {0};
        index.work(2, () -> now[0]++);
        assertFalse(index.done());
        assertEquals(List.of("Iron Ingot/Fe"), index.search("iron"));
        index.work(0, () -> now[0]++);
        assertEquals(List.of("Iron Ingot/Fe", "Iron Gear/a gear"), index.search("iron"));
    }
}
