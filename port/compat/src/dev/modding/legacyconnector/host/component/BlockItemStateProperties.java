package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public record BlockItemStateProperties(Map<String, String> properties) {
    public static final BlockItemStateProperties EMPTY = new BlockItemStateProperties(Map.of());
    public static final Codec<BlockItemStateProperties> CODEC = Codec.unboundedMap(Codec.STRING, Codec.STRING).xmap(BlockItemStateProperties::new, BlockItemStateProperties::properties);

    public <T extends Comparable<T>> BlockItemStateProperties with(Property<T> property, T value) {
        Map<String, String> out = new LinkedHashMap<>(properties);
        out.put(property.getName(), property.getName(value));
        return new BlockItemStateProperties(out);
    }

    public <T extends Comparable<T>> BlockItemStateProperties with(Property<T> property, BlockState state) {
        return with(property, state.getValue(property));
    }

    public <T extends Comparable<T>> T get(Property<T> property) {
        String value = properties.get(property.getName());
        return value == null ? null : property.getValue(value).orElse(null);
    }

    public BlockState apply(BlockState state) {
        for (Map.Entry<String, String> e : properties.entrySet()) {
            Property<?> property = state.getBlock().getStateDefinition().getProperty(e.getKey());
            if (property != null) state = with(state, property, e.getValue());
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
        return property.getValue(value).map(v -> state.setValue(property, v)).orElse(state);
    }

    public boolean isEmpty() {
        return properties.isEmpty();
    }
}
