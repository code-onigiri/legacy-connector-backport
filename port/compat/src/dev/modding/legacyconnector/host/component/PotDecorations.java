package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public record PotDecorations(Optional<Item> back, Optional<Item> left, Optional<Item> right, Optional<Item> front) {
    public static final PotDecorations EMPTY = new PotDecorations(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
    public static final Codec<PotDecorations> CODEC = BuiltInRegistries.ITEM.byNameCodec().listOf().xmap(PotDecorations::of, PotDecorations::ordered);

    public PotDecorations(Item back, Item left, Item right, Item front) {
        this(sherd(back), sherd(left), sherd(right), sherd(front));
    }

    private static Optional<Item> sherd(Item item) {
        return item == Items.BRICK ? Optional.empty() : Optional.of(item);
    }

    static PotDecorations of(List<Item> items) {
        return new PotDecorations(at(items, 0), at(items, 1), at(items, 2), at(items, 3));
    }

    private static Item at(List<Item> items, int i) {
        return i < items.size() ? items.get(i) : Items.BRICK;
    }

    /** Four items, a brick where there is no sherd. */
    public List<Item> ordered() {
        return Stream.of(back, left, right, front).map(o -> o.orElse(Items.BRICK)).toList();
    }
}
