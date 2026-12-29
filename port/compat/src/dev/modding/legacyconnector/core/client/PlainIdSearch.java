package dev.modding.legacyconnector.core.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.searchtree.ResourceLocationSearchTree;
import net.minecraft.resources.ResourceLocation;

/**
 * The id index of a creative search without the game's suffix arrays, which take seconds to sort for the items of a large legacy mod pack: the ids are
 * searched one after another, with the same results in the same order.
 */
public final class PlainIdSearch<T> implements ResourceLocationSearchTree<T> {
    private record Entry<T>(T element, String[] namespaces, String[] paths) {}

    private final List<Entry<T>> entries;

    private PlainIdSearch(List<Entry<T>> entries) {
        this.entries = entries;
    }

    public static <T> ResourceLocationSearchTree<T> create(List<T> contents, Function<T, Stream<ResourceLocation>> ids) {
        if (!GradualSearches.large(contents)) return ResourceLocationSearchTree.create(contents, ids);
        return of(contents, ids);
    }

    static <T> PlainIdSearch<T> of(List<T> contents, Function<T, Stream<ResourceLocation>> ids) {
        List<Entry<T>> entries = new ArrayList<>(contents.size());
        for (T element : contents) {
            List<ResourceLocation> own = ids.apply(element).toList();
            if (own.isEmpty()) continue;
            String[] namespaces = new String[own.size()], paths = new String[own.size()];
            for (int i = 0; i < namespaces.length; i++) {
                namespaces[i] = own.get(i).getNamespace().toLowerCase(Locale.ROOT);
                paths[i] = own.get(i).getPath().toLowerCase(Locale.ROOT);
            }
            entries.add(new Entry<>(element, namespaces, paths));
        }
        return new PlainIdSearch<>(entries);
    }

    @Override
    public List<T> searchNamespace(String text) {
        return search(text, Entry::namespaces);
    }

    @Override
    public List<T> searchPath(String text) {
        return search(text, Entry::paths);
    }

    private List<T> search(String text, Function<Entry<T>, String[]> of) {
        List<T> found = new ArrayList<>();
        for (Entry<T> entry : entries) if (contains(of.apply(entry), text)) found.add(entry.element);
        return found;
    }

    static boolean contains(String[] lines, String text) {
        for (String line : lines) if (line.contains(text)) return true;
        return false;
    }
}
