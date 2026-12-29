package dev.modding.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.searchtree.ResourceLocationSearchTree;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

public class PlainIdSearchTest {
    @Test
    void findsTheSameInTheSameOrderAsTheGame() {
        List<String> items = List.of("c:ingots/iron c:ingots", "forge:ingots/gold", "", "c:gears/iron forge:gears");
        Function<String, Stream<ResourceLocation>> ids = s -> s.isEmpty() ? Stream.empty() : Stream.of(s.split(" ")).map(ResourceLocation::new);
        var game = ResourceLocationSearchTree.create(items, ids);
        var plain = PlainIdSearch.of(items, ids);
        for (String text : List.of("c", "forge", "iron", "ingots", "gears", "/", "none")) {
            assertEquals(game.searchNamespace(text), plain.searchNamespace(text), text);
            assertEquals(game.searchPath(text), plain.searchPath(text), text);
        }
    }
}
