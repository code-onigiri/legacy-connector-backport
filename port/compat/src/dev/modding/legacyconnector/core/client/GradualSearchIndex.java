package dev.modding.legacyconnector.core.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.stream.Stream;
import net.minecraft.client.searchtree.PlainTextSearchTree;

/**
 * The text index of a creative search, made a little at a time. The game asks every item for its tooltip before the creative inventory opens the first
 * time; with the items of a large legacy mod pack that stopped it for most of a minute. The screen opens at once here, a few milliseconds of each frame
 * go into the index, and a search that comes early finds what is indexed so far and is repeated as the index grows ({@link GradualSearches}).
 * <p>
 * The texts are searched one after another: the results and their order are those of the game's suffix array, which itself takes long to sort for so
 * many texts. Client thread only.
 */
public final class GradualSearchIndex<T> implements PlainTextSearchTree<T> {
    private final List<T> contents;
    private final Function<T, Stream<String>> filler;
    /** The lines of each element indexed so far, in lower case, one array for each element. */
    private final List<String[]> lines;

    public GradualSearchIndex(List<T> contents, Function<T, Stream<String>> filler) {
        this.contents = contents;
        this.filler = filler;
        this.lines = new ArrayList<>(contents.size());
    }

    public boolean done() {
        return lines.size() >= contents.size();
    }

    /** Indexes elements for {@code nanos}, at least one. */
    void work(long nanos, LongSupplier clock) {
        long start = clock.getAsLong();
        while (!done()) {
            T element = contents.get(lines.size());
            String[] texts;
            try (Stream<String> text = filler.apply(element)) {
                texts = text.map(s -> s.toLowerCase(Locale.ROOT)).toArray(String[]::new);
            }
            lines.add(texts);
            if (clock.getAsLong() - start >= nanos) return;
        }
    }

    @Override
    public List<T> search(String text) {
        List<T> found = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (PlainIdSearch.contains(lines.get(i), text)) found.add(contents.get(i));
        }
        return found;
    }
}
