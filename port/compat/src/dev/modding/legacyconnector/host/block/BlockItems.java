package dev.modding.legacyconnector.host.block;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/**
 * The items of every mod block, looked up from the item. Made once for a set of registered items: reading the whole item registry again for each tag
 * took over a minute with GT New Horizons (its ore names give thousands of tags).
 */
public final class BlockItems {
    public final int items = BuiltInRegistries.ITEM.size();
    private final Map<Block, List<String>> byBlock;
    private final Map<String, Block> byItem = new HashMap<>();

    public BlockItems(Map<Block, List<String>> byBlock) {
        this.byBlock = byBlock;
        byBlock.forEach((block, items) -> items.forEach(id -> byItem.put(id, block)));
    }

    /** The ids of the blocks all of whose items are in {@code itemIds}. */
    public Set<String> blocksOf(Set<String> itemIds) {
        Set<String> out = new LinkedHashSet<>();
        for (String id : itemIds) {
            Block block = byItem.get(id);
            if (block != null && itemIds.containsAll(byBlock.get(block))) out.add(BuiltInRegistries.BLOCK.getKey(block).toString());
        }
        return out;
    }
}
