package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.util.ExtraCodecs;

public record WritableBookContent(List<Filterable<String>> pages) {
    public static final int PAGE_EDIT_LENGTH = 1024, MAX_PAGES = 100;
    public static final WritableBookContent EMPTY = new WritableBookContent(List.of());
    public static final Codec<WritableBookContent> CODEC = RecordCodecBuilder.create(i -> i.group(
            Filterable.codec(ExtraCodecs.sizeLimitedString(0, PAGE_EDIT_LENGTH)).listOf().optionalFieldOf("pages", List.of()).forGetter(WritableBookContent::pages)).apply(i, WritableBookContent::new));

    public WritableBookContent {
        if (pages.size() > MAX_PAGES) throw new IllegalArgumentException("Got " + pages.size() + " pages, but maximum is " + MAX_PAGES);
    }

    public Stream<String> getPages(boolean filter) {
        return pages.stream().map(p -> p.get(filter));
    }

    public WritableBookContent withReplacedPages(List<Filterable<String>> pages) {
        return new WritableBookContent(pages);
    }
}
