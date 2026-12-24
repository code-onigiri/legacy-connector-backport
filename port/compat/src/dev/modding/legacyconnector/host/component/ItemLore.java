package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

public record ItemLore(List<Component> lines) {
    public static final ItemLore EMPTY = new ItemLore(List.of());
    public static final int MAX_LINES = 256;
    public static final Codec<ItemLore> CODEC = ExtraCodecs.FLAT_COMPONENT.listOf().xmap(ItemLore::new, ItemLore::lines);

    public ItemLore {
        if (lines.size() > MAX_LINES) throw new IllegalArgumentException("Got " + lines.size() + " lines, but maximum is " + MAX_LINES);
        lines = List.copyOf(lines);
    }

    public ItemLore withLineAdded(Component line) {
        return new ItemLore(Stream.concat(lines.stream(), Stream.of(line)).toList());
    }
}
