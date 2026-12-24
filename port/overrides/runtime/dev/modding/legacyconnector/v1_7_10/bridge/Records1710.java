package dev.modding.legacyconnector.v1_7_10.bridge;

import java.util.Map;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.net.minecraft.item.ItemRecord;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.LevelAccessor;

/** The jukebox event of 1.20.1 names a disc by its item id, and only the game's own discs are {@code RecordItem}s. */
public final class Records1710 {
    private Records1710() {}

    public static int songId(LevelAccessor level, int legacyItemId) {
        try {
            var item = ItemBridge.byId(legacyItemId);
            return item instanceof ItemRecord disc && disc.mcc$vanilla != null ? Item.getId(ItemBridge.toModern(item, 1, 0).getItem()) : -1;
        } catch (RuntimeException | LinkageError e) {
            return -1;
        }
    }

    public static void contribute(Map<String, Supplier<byte[]>> out) {}
}
