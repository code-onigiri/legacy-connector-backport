package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

public record WrittenBookContent(Filterable<String> title, String author, int generation, List<Filterable<Component>> pages, boolean resolved) {
    public static final int PAGE_LENGTH = 32767, TITLE_LENGTH = 16, TITLE_MAX_LENGTH = 32, MAX_GENERATION = 3, MAX_CRAFTABLE_GENERATION = 2;
    public static final WrittenBookContent EMPTY = new WrittenBookContent(Filterable.passThrough(""), "", 0, List.of(), true);
    /** A page is text in JSON, no longer than a page may be. */
    public static final Codec<Component> CONTENT_CODEC = ExtraCodecs.validate(ExtraCodecs.FLAT_COMPONENT, page -> {
        int length = Component.Serializer.toJson(page).length();
        return length > PAGE_LENGTH ? DataResult.error(() -> "Page is too long: " + length + ", maximum is " + PAGE_LENGTH) : DataResult.success(page);
    });
    public static final Codec<List<Filterable<Component>>> PAGES_CODEC = Filterable.codec(CONTENT_CODEC).listOf();
    public static final Codec<WrittenBookContent> CODEC = RecordCodecBuilder.create(i -> i.group(
            Filterable.codec(ExtraCodecs.sizeLimitedString(0, TITLE_MAX_LENGTH)).fieldOf("title").forGetter(WrittenBookContent::title),
            Codec.STRING.fieldOf("author").forGetter(WrittenBookContent::author),
            ExtraCodecs.intRange(0, MAX_GENERATION).optionalFieldOf("generation", 0).forGetter(WrittenBookContent::generation),
            PAGES_CODEC.optionalFieldOf("pages", List.of()).forGetter(WrittenBookContent::pages),
            Codec.BOOL.optionalFieldOf("resolved", false).forGetter(WrittenBookContent::resolved)).apply(i, WrittenBookContent::new));

    public WrittenBookContent {
        if (generation < 0 || generation > MAX_GENERATION) throw new IllegalArgumentException("Generation was " + generation + ", but must be between 0 and " + MAX_GENERATION);
    }

    public List<Component> getPages(boolean filter) {
        return pages.stream().map(p -> p.get(filter)).toList();
    }

    public WrittenBookContent withReplacedPages(List<Filterable<Component>> pages) {
        return new WrittenBookContent(title, author, generation, pages, false);
    }

    public WrittenBookContent markResolved() {
        return new WrittenBookContent(title, author, generation, pages, true);
    }

    public WrittenBookContent tryCraftCopy() {
        return generation >= MAX_CRAFTABLE_GENERATION ? null : new WrittenBookContent(title, author, generation + 1, pages, resolved);
    }
}
