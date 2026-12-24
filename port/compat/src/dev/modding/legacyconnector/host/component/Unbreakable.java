package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record Unbreakable(boolean showInTooltip) {
    public static final Codec<Unbreakable> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.BOOL.optionalFieldOf("show_in_tooltip", true).forGetter(Unbreakable::showInTooltip)).apply(i, Unbreakable::new));

    public Unbreakable withTooltip(boolean show) {
        return new Unbreakable(show);
    }
}
