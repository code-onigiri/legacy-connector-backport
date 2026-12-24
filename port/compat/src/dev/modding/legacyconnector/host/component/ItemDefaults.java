package dev.modding.legacyconnector.host.component;

import com.mojang.logging.LogUtils;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import org.slf4j.Logger;

/** The components an item gives its stacks: 1.20.1 has fields for some of them, and none for the rest. */
public final class ItemDefaults {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Changed defaults without a field. Only the converted sources know them, the game does not. */
    private static final Map<Item, Map<DataComponentType<?>, Optional<?>>> CHANGED = new ConcurrentHashMap<>();
    /** The attribute modifiers given to properties, until the item is made from them. 1.20.1's properties have no place for them. */
    private static final Map<Item.Properties, ItemAttributeModifiers> GIVEN = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final Set<DataComponentType<?>> REPORTED = ConcurrentHashMap.newKeySet();

    private ItemDefaults() {
    }

    public static DataComponentMap of(Item item) {
        return new DataComponentMap.OfItem(item);
    }

    @SuppressWarnings("unchecked")
    static <T> T get(Item item, DataComponentType<T> type) {
        Map<DataComponentType<?>, Optional<?>> changed = CHANGED.get(item);
        Optional<?> own = changed == null ? null : changed.get(type);
        return own != null ? (T) own.orElse(null) : type.defaultOf(item);
    }

    /** What the properties of an item not made yet would give it, of what has a field. */
    public static DataComponentMap of(Item.Properties p) {
        DataComponentMap.Builder out = DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, p.maxDamage > 0 ? 1 : p.maxStackSize)
                .set(DataComponents.RARITY, p.rarity).set(DataComponents.FOOD, p.foodProperties)
                .set(DataComponents.FIRE_RESISTANT, p.isFireResistant ? net.minecraft.util.Unit.INSTANCE : null)
                .set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        if (p.maxDamage > 0) out.set(DataComponents.MAX_DAMAGE, p.maxDamage).set(DataComponents.DAMAGE, 0);
        return out.build();
    }

    /** {@code Item.Properties.attributes}: the item made from {@code p} gives its stacks these modifiers. */
    public static Item.Properties attributes(Item.Properties p, ItemAttributeModifiers modifiers) {
        GIVEN.put(p, modifiers);
        return p;
    }

    /** Called at the end of the item's constructor (ItemDefaultAttributesMixin). */
    public static void made(Item item, Item.Properties p) {
        ItemAttributeModifiers given = GIVEN.isEmpty() ? null : GIVEN.get(p);
        if (given != null) change(item, DataComponents.ATTRIBUTE_MODIFIERS, given);
    }

    /** The modifiers set for the item itself, for the game to read; null when the class of the item decides. */
    public static ItemAttributeModifiers ownAttributes(Item item) {
        Map<DataComponentType<?>, Optional<?>> changed = CHANGED.isEmpty() ? null : CHANGED.get(item);
        Optional<?> own = changed == null ? null : changed.get(DataComponents.ATTRIBUTE_MODIFIERS);
        return own == null ? null : own.map(m -> (ItemAttributeModifiers) m).orElse(ItemAttributeModifiers.EMPTY);
    }

    /** Makes {@code map} the item's defaults. */
    public static void set(Item item, DataComponentMap map) {
        DataComponentMap now = of(item);
        Set<DataComponentType<?>> types = new LinkedHashSet<>(now.keySet());
        types.addAll(map.keySet());
        for (DataComponentType<?> type : types) if (!java.util.Objects.equals(now.get(type), map.get(type))) change(item, type, map.get(type));
    }

    public static void modify(Item item, DataComponentPatch patch) {
        patch.entrySet().forEach(e -> change(item, e.getKey(), e.getValue().orElse(null)));
    }

    private static void change(Item item, DataComponentType<?> type, Object value) {
        if (type == DataComponents.MAX_STACK_SIZE) item.maxStackSize = value == null ? 1 : (Integer) value;
        else if (type == DataComponents.MAX_DAMAGE) item.maxDamage = value == null ? 0 : (Integer) value;
        else if (type == DataComponents.RARITY) item.rarity = value == null ? Rarity.COMMON : (Rarity) value;
        else if (type == DataComponents.FOOD) item.foodProperties = (FoodProperties) value;
        else if (type == DataComponents.FIRE_RESISTANT) item.isFireResistant = value != null;
        else if (type == DataComponents.ITEM_NAME && value instanceof Component c && c.getContents() instanceof TranslatableContents t && t.getArgs().length == 0) item.descriptionId = t.getKey();
        else if (type != DataComponents.DAMAGE) {
            CHANGED.computeIfAbsent(item, i -> new IdentityHashMap<>()).put(type, Optional.ofNullable(value));
            if (type != DataComponents.ATTRIBUTE_MODIFIERS && REPORTED.add(type)) LOGGER.warn("Default component {} of {} has no counterpart in Minecraft 1.20.1; the game does not see it", type, item);
        }
    }
}
