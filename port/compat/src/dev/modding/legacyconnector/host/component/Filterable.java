package dev.modding.legacyconnector.host.component;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.server.network.FilteredText;

/** A text and what the filter of the server made of it. */
public record Filterable<T>(T raw, Optional<T> filtered) {
    public static <T> Codec<Filterable<T>> codec(Codec<T> codec) {
        Codec<Filterable<T>> full = RecordCodecBuilder.create(i -> i.group(codec.fieldOf("raw").forGetter(Filterable::raw),
                codec.optionalFieldOf("filtered").forGetter(Filterable::filtered)).apply(i, Filterable::new));
        return Codec.either(full, codec).xmap(e -> e.map(f -> f, Filterable::passThrough), Either::left);
    }

    public static <T> Filterable<T> passThrough(T value) {
        return new Filterable<>(value, Optional.empty());
    }

    public static Filterable<String> from(FilteredText text) {
        return new Filterable<>(text.raw(), text.isFiltered() ? Optional.of(text.filteredOrEmpty()) : Optional.empty());
    }

    public T get(boolean filter) {
        return filter ? filtered.orElse(raw) : raw;
    }

    public <U> Filterable<U> map(Function<T, U> change) {
        return new Filterable<>(change.apply(raw), filtered.map(change));
    }
}
