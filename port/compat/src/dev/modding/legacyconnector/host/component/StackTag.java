package dev.modding.legacyconnector.host.component;

import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.TippedArrowItem;

/** Which keys of a stack's tag are a component's, and how to change a tag without touching the old one. */
final class StackTag {
    /** Custom data under keys that belong to a component on this item. */
    static final String KEPT = "legacyconnector:custom_data";
    /** The same for the data of a block entity. */
    static final String KEPT_BLOCK = "legacyconnector:block_entity_data";
    static final String BLOCK_ENTITY = "BlockEntityTag", DISPLAY = "display", HIDE = "HideFlags";
    static final Set<String> BUCKET = Set.of("NoAI", "Silent", "NoGravity", "Glowing", "Invulnerable", "Health", "Age", "Variant", "HuntingCooldown", "BucketVariantTag");

    private StackTag() {
    }

    static boolean potion(Item item) {
        return item instanceof PotionItem || item instanceof TippedArrowItem;
    }

    static boolean patterned(Item item) {
        return item instanceof BannerItem || item == Items.SHIELD;
    }

    /** Whether a key of the tag itself is a component's on this item. */
    static boolean owned(Item item, String key) {
        return switch (key) {
            case "Damage", "Unbreakable", "RepairCost", "CustomModelData", HIDE, "Enchantments", "StoredEnchantments", "AttributeModifiers", "CanDestroy", "CanPlaceOn",
                 DISPLAY, "BlockStateTag", BLOCK_ENTITY, "EntityTag", "Trim", KEPT, KEPT_BLOCK -> true;
            case "map", "Decorations", "map_scale_direction", "map_to_lock" -> item == Items.FILLED_MAP;
            case "Potion", "CustomPotionEffects", "CustomPotionColor" -> potion(item);
            case "pages", "filtered_pages" -> item == Items.WRITTEN_BOOK || item == Items.WRITABLE_BOOK;
            case "title", "filtered_title", "author", "generation", "resolved" -> item == Items.WRITTEN_BOOK;
            case "Explosion" -> item == Items.FIREWORK_STAR;
            case "Fireworks" -> item == Items.FIREWORK_ROCKET;
            case "SkullOwner" -> item == Items.PLAYER_HEAD;
            case "Charged", "ChargedProjectiles" -> item instanceof CrossbowItem;
            case "Items" -> item instanceof BundleItem;
            case "Effects" -> item == Items.SUSPICIOUS_STEW;
            case "instrument" -> item == Items.GOAT_HORN;
            case "LodestonePos", "LodestoneDimension", "LodestoneTracked" -> item == Items.COMPASS;
            case "Recipes" -> item == Items.KNOWLEDGE_BOOK;
            default -> item instanceof MobBucketItem && BUCKET.contains(key) || key.indexOf(':') > 0 && DataComponents.byKey(key) != null;
        };
    }

    /** Whether a key of the block entity's data is a component's on this item. */
    static boolean ownedInBlockEntity(Item item, String key) {
        return switch (key) {
            case "Items", "LootTable", "LootTableSeed" -> DataComponents.isContainer(item);
            case "Lock" -> DataComponents.isContainer(item) || item == Items.BEACON;
            case "Patterns" -> patterned(item);
            case "Base" -> item == Items.SHIELD;
            case "sherds" -> item == Items.DECORATED_POT;
            default -> false;
        };
    }

    /** A new compound with the same values: components are values, so a tag someone already read is never changed. */
    static CompoundTag shallow(CompoundTag tag) {
        CompoundTag out = new CompoundTag();
        if (tag != null) for (String key : tag.getAllKeys()) out.put(key, tag.get(key));
        return out;
    }

    static CompoundTag sub(CompoundTag tag, String name) {
        return tag.get(name) instanceof CompoundTag c ? c : new CompoundTag();
    }

    /** Changes a copy of the compound {@code name} and puts it back, or takes it away when nothing is left. */
    static void inside(CompoundTag tag, String name, Consumer<CompoundTag> change) {
        CompoundTag c = shallow(sub(tag, name));
        change.accept(c);
        put(tag, name, c.isEmpty() ? null : c);
    }

    static void put(CompoundTag tag, String key, Tag value) {
        if (value == null) tag.remove(key);
        else tag.put(key, value);
    }

    static boolean hidden(CompoundTag tag, int bit) {
        return (tag.getInt(HIDE) & bit) != 0;
    }

    static void hide(CompoundTag tag, int bit, boolean hide) {
        int now = tag.getInt(HIDE), next = hide ? now | bit : now & ~bit;
        if (next == now) return;
        if (next == 0) tag.remove(HIDE);
        else tag.putInt(HIDE, next);
    }
}
