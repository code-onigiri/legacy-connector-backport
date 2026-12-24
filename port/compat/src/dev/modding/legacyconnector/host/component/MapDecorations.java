package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Holder;

public record MapDecorations(Map<String, Entry> decorations) {
    public static final MapDecorations EMPTY = new MapDecorations(Map.of());
    public static final Codec<MapDecorations> CODEC = Codec.unboundedMap(Codec.STRING, Entry.CODEC).xmap(MapDecorations::new, MapDecorations::decorations);

    public MapDecorations withDecoration(String id, Entry entry) {
        Map<String, Entry> out = new LinkedHashMap<>(decorations);
        out.put(id, entry);
        return new MapDecorations(out);
    }

    public record Entry(Holder<MapDecorationType> type, double x, double z, float rotation) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(MapDecorationTypes.REGISTRY.holderByNameCodec().fieldOf("type").forGetter(Entry::type),
                Codec.DOUBLE.fieldOf("x").forGetter(Entry::x), Codec.DOUBLE.fieldOf("z").forGetter(Entry::z), Codec.FLOAT.fieldOf("rotation").forGetter(Entry::rotation)).apply(i, Entry::new));
    }
}
