package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

public record MapId(int id) {
    public static final Codec<MapId> CODEC = Codec.INT.xmap(MapId::new, MapId::id);

    /** The name of the saved data. */
    public String key() {
        return "map_" + id;
    }

    static MapId ofNullable(Integer id) {
        return id == null ? null : new MapId(id);
    }

    public static MapItemSavedData data(MapId id, Level level) {
        return MapItem.getSavedData(id == null ? null : (Integer) id.id, level);
    }

    /** {@code MapItem.getMapId}. */
    public static MapId of(ItemStack stack) {
        return ofNullable(MapItem.getMapId(stack));
    }
}
