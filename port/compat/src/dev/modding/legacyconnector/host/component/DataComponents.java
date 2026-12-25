package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Lifecycle;
import dev.modding.legacyconnector.host.Registries;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.CompassItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Instrument;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.storage.loot.LootTable;

/** The component types of the game, each with its place in the tag of a 1.20.1 stack. */
public final class DataComponents {
    private static final Set<Item> CONTAINERS = Set.of(Items.CHISELED_BOOKSHELF, Items.CHEST, Items.FURNACE, Items.ENDER_CHEST, Items.HOPPER, Items.DISPENSER, Items.DROPPER,
            Items.TRAPPED_CHEST, Items.BREWING_STAND, Items.BARREL, Items.SMOKER, Items.BLAST_FURNACE, Items.CAMPFIRE, Items.SOUL_CAMPFIRE);
    private static final Set<Item> GLINTING = Set.of(Items.ENCHANTED_GOLDEN_APPLE, Items.EXPERIENCE_BOTTLE, Items.WRITTEN_BOOK, Items.NETHER_STAR, Items.ENCHANTED_BOOK,
            Items.END_CRYSTAL, Items.DEBUG_STICK);
    private static final Codec<Unit> UNIT = Codec.unit(Unit.INSTANCE);
    private static final Predicate<Item> ALWAYS = item -> true;

    /** Not among the game's registries: nothing but the converted sources asks for it. */
    public static final ResourceKey<Registry<DataComponentType<?>>> REGISTRY_KEY = ResourceKey.createRegistryKey(new ResourceLocation("data_component_type"));
    public static final Registry<DataComponentType<?>> REGISTRY = new MappedRegistry<>(REGISTRY_KEY, Lifecycle.stable());

    // ------------------------------------------------------------------ data without a meaning to the game

    public static final DataComponentType<CustomData> CUSTOM_DATA = add("custom_data", new Rest(null, StackTag.KEPT, StackTag::owned));
    public static final DataComponentType<CustomData> BLOCK_ENTITY_DATA = add("block_entity_data", new Rest(StackTag.BLOCK_ENTITY, StackTag.KEPT_BLOCK, StackTag::ownedInBlockEntity));
    public static final DataComponentType<CustomData> ENTITY_DATA = add("entity_data", in(ALWAYS, CustomData.CODEC, null,
            (item, tag) -> tag.get("EntityTag") instanceof CompoundTag c ? CustomData.wrap(c) : null, (item, tag, v) -> StackTag.put(tag, "EntityTag", v == null ? null : v.getUnsafe())));
    public static final DataComponentType<CustomData> BUCKET_ENTITY_DATA = add("bucket_entity_data", in(item -> item instanceof MobBucketItem, CustomData.CODEC, item -> CustomData.EMPTY,
            (item, tag) -> {
                CompoundTag out = new CompoundTag();
                for (String key : StackTag.BUCKET) if (tag.contains(key)) out.put(key, tag.get(key));
                return out.isEmpty() ? null : CustomData.wrap(out);
            }, (item, tag, v) -> {
                for (String key : StackTag.BUCKET) StackTag.put(tag, key, v == null ? null : v.getUnsafe().get(key));
            }));

    // ------------------------------------------------------------------ numbers

    public static final DataComponentType<Integer> MAX_STACK_SIZE = add("max_stack_size", kept(ExtraCodecs.intRange(1, 99), item -> item.maxStackSize));
    public static final DataComponentType<Integer> MAX_DAMAGE = add("max_damage", kept(ExtraCodecs.POSITIVE_INT, item -> item.maxDamage > 0 ? item.maxDamage : null));
    /** The game writes a damage of 0 to every new stack that can be damaged, so that is how the default looks. */
    public static final DataComponentType<Integer> DAMAGE = add("damage", in(ALWAYS, ExtraCodecs.NON_NEGATIVE_INT, item -> item.maxDamage > 0 ? 0 : null,
            (item, tag) -> number(tag, "Damage"), (item, tag, v) -> StackTag.put(tag, "Damage", v != null ? IntTag.valueOf(v) : item.maxDamage > 0 ? IntTag.valueOf(0) : null)));
    public static final DataComponentType<Integer> REPAIR_COST = add("repair_cost", in(ALWAYS, ExtraCodecs.NON_NEGATIVE_INT, item -> 0,
            (item, tag) -> number(tag, "RepairCost"), (item, tag, v) -> StackTag.put(tag, "RepairCost", v == null ? null : IntTag.valueOf(v))));
    public static final DataComponentType<CustomModelData> CUSTOM_MODEL_DATA = add("custom_model_data", in(ALWAYS, CustomModelData.CODEC, null,
            (item, tag) -> map(number(tag, "CustomModelData"), CustomModelData::new), (item, tag, v) -> StackTag.put(tag, "CustomModelData", v == null ? null : IntTag.valueOf(v.value()))));

    // ------------------------------------------------------------------ names and tooltip

    public static final DataComponentType<Component> CUSTOM_NAME = add("custom_name", new CustomName());
    public static final DataComponentType<Component> ITEM_NAME = add("item_name", new ItemName());
    public static final DataComponentType<ItemLore> LORE = add("lore", in(ALWAYS, ItemLore.CODEC, item -> ItemLore.EMPTY, (item, tag) -> {
        if (!(StackTag.sub(tag, StackTag.DISPLAY).get("Lore") instanceof ListTag list) || list.isEmpty()) return null;
        List<Component> lines = new ArrayList<>();
        for (int i = 0; i < list.size() && i < ItemLore.MAX_LINES; i++) {
            Component line = text(list.getString(i));
            if (line != null) lines.add(line);
        }
        return new ItemLore(lines);
    }, (item, tag, v) -> StackTag.inside(tag, StackTag.DISPLAY, d -> StackTag.put(d, "Lore", v == null || v.lines().isEmpty() ? null
            : strings(v.lines().stream().map(Component.Serializer::toJson).toList())))));
    public static final DataComponentType<Rarity> RARITY = add("rarity", kept(Codec.STRING.xmap(s -> Rarity.valueOf(s.toUpperCase(Locale.ROOT)), r -> r.name().toLowerCase(Locale.ROOT)),
            item -> item.rarity));
    public static final DataComponentType<Unit> HIDE_ADDITIONAL_TOOLTIP = add("hide_additional_tooltip", in(ALWAYS, UNIT, null,
            (item, tag) -> StackTag.hidden(tag, 32) ? Unit.INSTANCE : null, (item, tag, v) -> StackTag.hide(tag, 32, v != null)));
    public static final DataComponentType<Unit> HIDE_TOOLTIP = add("hide_tooltip", kept(UNIT, null));
    public static final DataComponentType<Boolean> ENCHANTMENT_GLINT_OVERRIDE = add("enchantment_glint_override", kept(Codec.BOOL, item -> GLINTING.contains(item) ? true : null));

    // ------------------------------------------------------------------ enchantments, attributes, use

    public static final DataComponentType<ItemEnchantments> ENCHANTMENTS = add("enchantments", in(ALWAYS, ItemEnchantments.CODEC, item -> ItemEnchantments.EMPTY, (item, tag) -> {
        ListTag list = tag.getList("Enchantments", Tag.TAG_COMPOUND);
        boolean hidden = StackTag.hidden(tag, 1);
        return list.isEmpty() && !hidden ? null : ItemEnchantments.load(list, !hidden);
    }, (item, tag, v) -> {
        StackTag.put(tag, "Enchantments", v == null || v.isEmpty() ? null : v.save());
        StackTag.hide(tag, 1, v != null && !v.showInTooltip);
    }));
    /** Always reads as shown: the bit that hides the list in 1.20.1 is {@link #HIDE_ADDITIONAL_TOOLTIP}. */
    public static final DataComponentType<ItemEnchantments> STORED_ENCHANTMENTS = add("stored_enchantments", in(ALWAYS, ItemEnchantments.CODEC,
            item -> item == Items.ENCHANTED_BOOK ? ItemEnchantments.EMPTY : null, (item, tag) -> {
                ListTag list = tag.getList("StoredEnchantments", Tag.TAG_COMPOUND);
                return list.isEmpty() ? null : ItemEnchantments.load(list, true);
            }, (item, tag, v) -> {
                StackTag.put(tag, "StoredEnchantments", v == null || v.isEmpty() ? null : v.save());
                if (v != null && !v.showInTooltip) StackTag.hide(tag, 32, true);
            }));
    public static final DataComponentType<ItemAttributeModifiers> ATTRIBUTE_MODIFIERS = add("attribute_modifiers", new Attributes());
    public static final DataComponentType<Unbreakable> UNBREAKABLE = add("unbreakable", in(ALWAYS, Unbreakable.CODEC, null,
            (item, tag) -> tag.getBoolean("Unbreakable") ? new Unbreakable(!StackTag.hidden(tag, 4)) : null, (item, tag, v) -> {
                if (v == null) tag.remove("Unbreakable");
                else tag.putBoolean("Unbreakable", true);
                StackTag.hide(tag, 4, v != null && !v.showInTooltip());
            }));
    public static final DataComponentType<AdventureModePredicate> CAN_BREAK = add("can_break", blocks("CanDestroy", 8));
    public static final DataComponentType<AdventureModePredicate> CAN_PLACE_ON = add("can_place_on", blocks("CanPlaceOn", 16));
    /** No codec: a stack of 1.20.1 cannot have food of its own. */
    public static final DataComponentType<FoodProperties> FOOD = add("food", kept(null, item -> item.foodProperties));
    public static final DataComponentType<Unit> FIRE_RESISTANT = add("fire_resistant", kept(UNIT, item -> item.isFireResistant ? Unit.INSTANCE : null));

    // ------------------------------------------------------------------ looks

    public static final DataComponentType<DyedItemColor> DYED_COLOR = add("dyed_color", in(ALWAYS, DyedItemColor.CODEC, null,
            (item, tag) -> map(number(StackTag.sub(tag, StackTag.DISPLAY), "color"), rgb -> new DyedItemColor(rgb, !StackTag.hidden(tag, 64))), (item, tag, v) -> {
                StackTag.inside(tag, StackTag.DISPLAY, d -> StackTag.put(d, "color", v == null ? null : IntTag.valueOf(v.rgb())));
                StackTag.hide(tag, 64, v != null && !v.showInTooltip());
            }));
    public static final DataComponentType<ArmorTrim> TRIM = add("trim", in(ALWAYS, ArmorTrim.CODEC, null,
            (item, tag) -> tag.contains("Trim") ? ArmorTrim.CODEC.parse(DataComponentType.ops(), tag.get("Trim")).result().orElse(null) : null,
            (item, tag, v) -> StackTag.put(tag, "Trim", v == null ? null : ArmorTrim.CODEC.encodeStart(DataComponentType.ops(), v).getOrThrow(false, e -> { }))));
    public static final DataComponentType<BannerPatternLayers> BANNER_PATTERNS = add("banner_patterns", in(StackTag::patterned, BannerPatternLayers.CODEC, item -> BannerPatternLayers.EMPTY,
            (item, tag) -> map(list(blockEntity(tag), "Patterns", Tag.TAG_COMPOUND), BannerPatternLayers::load),
            (item, tag, v) -> inBlockEntity(tag, "Patterns", v == null || v.layers().isEmpty() ? null : v.save())));
    public static final DataComponentType<DyeColor> BASE_COLOR = add("base_color", in(item -> item == Items.SHIELD, DyeColor.CODEC, null,
            (item, tag) -> map(number(blockEntity(tag), "Base"), DyeColor::byId), (item, tag, v) -> inBlockEntity(tag, "Base", v == null ? null : IntTag.valueOf(v.getId()))));
    public static final DataComponentType<PotDecorations> POT_DECORATIONS = add("pot_decorations", in(item -> item == Items.DECORATED_POT, PotDecorations.CODEC, item -> PotDecorations.EMPTY,
            (item, tag) -> map(list(blockEntity(tag), "sherds", Tag.TAG_STRING), DataComponents::sherds),
            (item, tag, v) -> inBlockEntity(tag, "sherds", v == null ? null : strings(v.ordered().stream().map(i -> BuiltInRegistries.ITEM.getKey(i).toString()).toList()))));
    public static final DataComponentType<ResolvableProfile> PROFILE = add("profile", in(item -> item == Items.PLAYER_HEAD, ResolvableProfile.CODEC, null,
            (item, tag) -> map(tag.get("SkullOwner"), ResolvableProfile::load), (item, tag, v) -> StackTag.put(tag, "SkullOwner", v == null ? null : v.save())));

    // ------------------------------------------------------------------ what blocks keep

    public static final DataComponentType<BlockItemStateProperties> BLOCK_STATE = add("block_state", in(ALWAYS, BlockItemStateProperties.CODEC, null, (item, tag) -> {
        CompoundTag state = StackTag.sub(tag, "BlockStateTag");
        Map<String, String> out = new TreeMap<>();
        for (String key : state.getAllKeys()) out.put(key, state.get(key).getAsString());
        return out.isEmpty() ? null : new BlockItemStateProperties(out);
    }, (item, tag, v) -> {
        CompoundTag state = new CompoundTag();
        if (v != null) v.properties().forEach(state::putString);
        StackTag.put(tag, "BlockStateTag", state.isEmpty() ? null : state);
    }));
    public static final DataComponentType<ItemContainerContents> CONTAINER = add("container", in(DataComponents::isContainer, ItemContainerContents.CODEC, item -> ItemContainerContents.EMPTY,
            (item, tag) -> map(list(blockEntity(tag), "Items", Tag.TAG_COMPOUND), ItemContainerContents::load),
            (item, tag, v) -> inBlockEntity(tag, "Items", v == null || v.getSlots() == 0 ? null : v.save())));
    public static final DataComponentType<LockCode> LOCK = add("lock", in(item -> isContainer(item) || item == Items.BEACON, LockCode.CODEC, null,
            (item, tag) -> blockEntity(tag).contains("Lock", Tag.TAG_STRING) ? new LockCode(blockEntity(tag).getString("Lock")) : null,
            (item, tag, v) -> inBlockEntity(tag, "Lock", v == null ? null : StringTag.valueOf(v.key()))));
    public static final DataComponentType<SeededContainerLoot> CONTAINER_LOOT = add("container_loot", in(DataComponents::isContainer, SeededContainerLoot.CODEC, null, (item, tag) -> {
        ResourceLocation id = blockEntity(tag).contains("LootTable", Tag.TAG_STRING) ? ResourceLocation.tryParse(blockEntity(tag).getString("LootTable")) : null;
        ResourceKey<LootTable> key = id == null ? null : ResourceKey.create(Registries.LOOT_TABLE, id);
        return key == null ? null : new SeededContainerLoot(key, blockEntity(tag).getLong("LootTableSeed"));
    }, (item, tag, v) -> StackTag.inside(tag, StackTag.BLOCK_ENTITY, d -> {
        d.remove("LootTable");
        d.remove("LootTableSeed");
        if (v != null) d.putString("LootTable", v.lootTable().location().toString());
        if (v != null && v.seed() != 0) d.putLong("LootTableSeed", v.seed());
    })));

    // ------------------------------------------------------------------ single items

    public static final DataComponentType<MapId> MAP_ID = add("map_id", in(item -> item == Items.FILLED_MAP, MapId.CODEC, null,
            (item, tag) -> map(number(tag, "map"), MapId::new), (item, tag, v) -> StackTag.put(tag, "map", v == null ? null : IntTag.valueOf(v.id()))));
    public static final DataComponentType<MapItemColor> MAP_COLOR = add("map_color", in(item -> item == Items.FILLED_MAP, MapItemColor.CODEC, item -> MapItemColor.DEFAULT,
            (item, tag) -> map(number(StackTag.sub(tag, StackTag.DISPLAY), "MapColor"), MapItemColor::new),
            (item, tag, v) -> StackTag.inside(tag, StackTag.DISPLAY, d -> StackTag.put(d, "MapColor", v == null ? null : IntTag.valueOf(v.rgb())))));
    public static final DataComponentType<MapDecorations> MAP_DECORATIONS = add("map_decorations", in(item -> item == Items.FILLED_MAP, MapDecorations.CODEC, item -> MapDecorations.EMPTY,
            (item, tag) -> map(list(tag, "Decorations", Tag.TAG_COMPOUND), DataComponents::icons), (item, tag, v) -> StackTag.put(tag, "Decorations", v == null ? null : icons(v))));
    public static final DataComponentType<MapPostProcessing> MAP_POST_PROCESSING = add("map_post_processing", in(item -> item == Items.FILLED_MAP, null, null,
            (item, tag) -> tag.getBoolean("map_to_lock") ? MapPostProcessing.LOCK : tag.getInt("map_scale_direction") > 0 ? MapPostProcessing.SCALE : null, (item, tag, v) -> {
                tag.remove("map_to_lock");
                tag.remove("map_scale_direction");
                if (v == MapPostProcessing.LOCK) tag.putBoolean("map_to_lock", true);
                else if (v == MapPostProcessing.SCALE) tag.putInt("map_scale_direction", 1);
            }));
    public static final DataComponentType<ChargedProjectiles> CHARGED_PROJECTILES = add("charged_projectiles", in(item -> item instanceof CrossbowItem, ChargedProjectiles.CODEC,
            item -> item == Items.CROSSBOW ? ChargedProjectiles.EMPTY : null,
            (item, tag) -> tag.getBoolean("Charged") ? map(list(tag, "ChargedProjectiles", Tag.TAG_COMPOUND), l -> ChargedProjectiles.of(StackLists.load(l))) : null, (item, tag, v) -> {
                boolean charged = v != null && !v.isEmpty();
                StackTag.put(tag, "ChargedProjectiles", charged ? StackLists.save(v.getItems()) : null);
                if (charged) tag.putBoolean("Charged", true);
                else tag.remove("Charged");
            }));
    public static final DataComponentType<BundleContents> BUNDLE_CONTENTS = add("bundle_contents", in(item -> item instanceof BundleItem, BundleContents.CODEC, item -> BundleContents.EMPTY,
            (item, tag) -> map(list(tag, "Items", Tag.TAG_COMPOUND), l -> new BundleContents(StackLists.load(l))),
            (item, tag, v) -> StackTag.put(tag, "Items", v == null || v.isEmpty() ? null : StackLists.save(v.items()))));
    public static final DataComponentType<PotionContents> POTION_CONTENTS = add("potion_contents", in(StackTag::potion, PotionContents.CODEC, item -> PotionContents.EMPTY, (item, tag) -> {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("Potion"));
        Optional<Holder<Potion>> potion = id == null || id.getPath().isEmpty() || id.equals(new ResourceLocation("empty")) ? Optional.empty()
                : BuiltInRegistries.POTION.getHolder(ResourceKey.create(BuiltInRegistries.POTION.key(), id)).map(h -> h);
        List<MobEffectInstance> effects = PotionUtils.getCustomEffects(tag);
        Optional<Integer> color = Optional.ofNullable(number(tag, "CustomPotionColor"));
        return potion.isEmpty() && effects.isEmpty() && color.isEmpty() ? null : new PotionContents(potion, color, effects);
    }, (item, tag, v) -> {
        StackTag.put(tag, "Potion", v == null || v.potion().isEmpty() ? null : StringTag.valueOf(BuiltInRegistries.POTION.getKey(v.potion().get().value()).toString()));
        StackTag.put(tag, "CustomPotionColor", v == null || v.customColor().isEmpty() ? null : IntTag.valueOf(v.customColor().get()));
        ListTag effects = new ListTag();
        if (v != null) for (MobEffectInstance e : v.customEffects()) effects.add(e.save(new CompoundTag()));
        StackTag.put(tag, "CustomPotionEffects", effects.isEmpty() ? null : effects);
    }));
    public static final DataComponentType<SuspiciousStewEffects> SUSPICIOUS_STEW_EFFECTS = add("suspicious_stew_effects", in(item -> item == Items.SUSPICIOUS_STEW, SuspiciousStewEffects.CODEC,
            item -> SuspiciousStewEffects.EMPTY, (item, tag) -> map(list(tag, "Effects", Tag.TAG_COMPOUND), SuspiciousStewEffects::load),
            (item, tag, v) -> StackTag.put(tag, "Effects", v == null || v.effects().isEmpty() ? null : v.save())));
    public static final DataComponentType<WritableBookContent> WRITABLE_BOOK_CONTENT = add("writable_book_content", in(item -> item == Items.WRITABLE_BOOK, WritableBookContent.CODEC,
            item -> WritableBookContent.EMPTY, (item, tag) -> map(list(tag, "pages", Tag.TAG_STRING),
                    l -> new WritableBookContent(pages(l, tag, Function.identity()).stream().limit(WritableBookContent.MAX_PAGES).toList())),
            (item, tag, v) -> pages(tag, v == null ? null : v.pages(), Function.identity())));
    public static final DataComponentType<WrittenBookContent> WRITTEN_BOOK_CONTENT = add("written_book_content", in(item -> item == Items.WRITTEN_BOOK, WrittenBookContent.CODEC, null, (item, tag) -> {
        if (!tag.contains("title") && !tag.contains("author") && !tag.contains("pages")) return null;
        Filterable<String> title = new Filterable<>(tag.getString("title"), tag.contains("filtered_title", Tag.TAG_STRING) ? Optional.of(tag.getString("filtered_title")) : Optional.empty());
        List<Filterable<Component>> pages = pages(tag.getList("pages", Tag.TAG_STRING), tag, page -> {
            Component c = text(page);
            return c != null ? c : Component.literal(page);
        });
        return new WrittenBookContent(title, tag.getString("author"), Math.max(0, Math.min(tag.getInt("generation"), WrittenBookContent.MAX_GENERATION)), pages, tag.getBoolean("resolved"));
    }, (item, tag, v) -> {
        for (String key : List.of("title", "filtered_title", "author", "generation", "resolved")) tag.remove(key);
        pages(tag, v == null ? null : v.pages(), Component.Serializer::toJson);
        if (v == null) return;
        tag.putString("title", v.title().raw());
        v.title().filtered().ifPresent(t -> tag.putString("filtered_title", t));
        tag.putString("author", v.author());
        if (v.generation() != 0) tag.putInt("generation", v.generation());
        if (v.resolved()) tag.putBoolean("resolved", true);
        if (!tag.contains("pages")) tag.put("pages", new ListTag()); // without it the game takes the book for a broken one
    }));
    public static final DataComponentType<FireworkExplosion> FIREWORK_EXPLOSION = add("firework_explosion", in(item -> item == Items.FIREWORK_STAR, FireworkExplosion.CODEC, null,
            (item, tag) -> tag.get("Explosion") instanceof CompoundTag c ? FireworkExplosion.load(c) : null, (item, tag, v) -> StackTag.put(tag, "Explosion", v == null ? null : v.save())));
    public static final DataComponentType<Fireworks> FIREWORKS = add("fireworks", in(item -> item == Items.FIREWORK_ROCKET, Fireworks.CODEC, item -> new Fireworks(1, List.of()), (item, tag) -> {
        if (!(tag.get("Fireworks") instanceof CompoundTag c)) return null;
        List<FireworkExplosion> explosions = new ArrayList<>();
        ListTag list = c.getList("Explosions", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size() && i < Fireworks.MAX_EXPLOSIONS; i++) explosions.add(FireworkExplosion.load(list.getCompound(i)));
        return new Fireworks(c.getByte("Flight") & 255, explosions);
    }, (item, tag, v) -> {
        CompoundTag c = new CompoundTag();
        if (v != null) {
            c.putByte("Flight", (byte) v.flightDuration());
            ListTag list = new ListTag();
            for (FireworkExplosion e : v.explosions()) list.add(e.save());
            if (!list.isEmpty()) c.put("Explosions", list);
        }
        StackTag.put(tag, "Fireworks", c.isEmpty() ? null : c);
    }));
    public static final DataComponentType<Holder<Instrument>> INSTRUMENT = add("instrument", in(item -> item == Items.GOAT_HORN, BuiltInRegistries.INSTRUMENT.holderByNameCodec(), null,
            (item, tag) -> map(ResourceLocation.tryParse(tag.getString("instrument")), id -> BuiltInRegistries.INSTRUMENT.getHolder(ResourceKey.create(BuiltInRegistries.INSTRUMENT.key(), id)).orElse(null)),
            (item, tag, v) -> StackTag.put(tag, "instrument", v == null ? null : StringTag.valueOf(BuiltInRegistries.INSTRUMENT.getKey(v.value()).toString()))));
    public static final DataComponentType<List<ResourceLocation>> RECIPES = add("recipes", in(item -> item == Items.KNOWLEDGE_BOOK, ResourceLocation.CODEC.listOf(), item -> List.of(),
            (item, tag) -> map(list(tag, "Recipes", Tag.TAG_STRING), l -> l.stream().map(t -> ResourceLocation.tryParse(t.getAsString())).filter(java.util.Objects::nonNull).toList()),
            (item, tag, v) -> StackTag.put(tag, "Recipes", v == null || v.isEmpty() ? null : strings(v.stream().map(ResourceLocation::toString).toList()))));
    public static final DataComponentType<LodestoneTracker> LODESTONE_TRACKER = add("lodestone_tracker", in(item -> item == Items.COMPASS, LodestoneTracker.CODEC, null,
            (item, tag) -> !tag.contains("LodestonePos") && !tag.contains("LodestoneTracked") ? null
                    : new LodestoneTracker(Optional.ofNullable(CompassItem.getLodestonePosition(tag)), !tag.contains("LodestoneTracked") || tag.getBoolean("LodestoneTracked")), (item, tag, v) -> {
                for (String key : List.of("LodestonePos", "LodestoneDimension", "LodestoneTracked")) tag.remove(key);
                if (v == null) return;
                tag.putBoolean("LodestoneTracked", v.tracked());
                GlobalPos target = v.target().orElse(null);
                if (target == null) return;
                tag.put("LodestonePos", NbtUtils.writeBlockPos(target.pos()));
                StackTag.put(tag, "LodestoneDimension", net.minecraft.world.level.Level.RESOURCE_KEY_CODEC.encodeStart(NbtOps.INSTANCE, target.dimension()).result().orElse(null));
            }));

    /** The book of Patchouli's guide item. */
    public static final DataComponentType<ResourceLocation> PATCHOULI_BOOK = register(new ResourceLocation("patchouli", "book"),
            in(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("patchouli"), ResourceLocation.CODEC, null,
                    (item, tag) -> tag.contains("patchouli:book", Tag.TAG_STRING) ? ResourceLocation.tryParse(tag.getString("patchouli:book")) : null,
                    (item, tag, v) -> StackTag.put(tag, "patchouli:book", v == null ? null : StringTag.valueOf(v.toString()))));

    private DataComponents() {
    }

    static DataComponentType<?> byKey(String key) {
        ResourceLocation id = ResourceLocation.tryParse(key);
        return id == null ? null : REGISTRY.get(id);
    }

    /** Whether the block of the item keeps items, as far as the game's own go. */
    static boolean isContainer(Item item) {
        return CONTAINERS.contains(item) || item instanceof BlockItem b && b.getBlock() instanceof ShulkerBoxBlock && BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("minecraft");
    }

    /** Registers a type of the converted sources; called while the class that holds it is loaded. */
    public static <T> DataComponentType<T> register(ResourceLocation id, DataComponentType<T> type) {
        return Registry.register(REGISTRY, id, type);
    }

    private static <T> DataComponentType<T> add(String name, DataComponentType<T> type) {
        return register(new ResourceLocation(name), type);
    }

    // ------------------------------------------------------------------ kinds of storage

    private interface Reader<T> {
        T read(Item item, CompoundTag tag);
    }

    private interface Writer<T> {
        void write(Item item, CompoundTag tag, T value);
    }

    /** Kept under its id only. */
    private static <T> DataComponentType<T> kept(Codec<T> codec, Function<Item, T> usual) {
        return in(item -> false, codec, usual, null, null);
    }

    /** In the tag's own way on the items {@code on}, under the id of the type on others. {@code usual}: the default of the items {@code on}, or of any when it is only kept. */
    private static <T> DataComponentType<T> in(Predicate<Item> on, Codec<T> codec, Function<Item, T> usual, Reader<T> reader, Writer<T> writer) {
        return new DataComponentType<>(codec) {
            @Override
            protected T read(Item item, CompoundTag tag) {
                return on.test(item) ? reader.read(item, tag) : super.read(item, tag);
            }

            @Override
            protected void write(Item item, CompoundTag tag, T value) {
                if (on.test(item)) writer.write(item, tag, value);
                else super.write(item, tag, value);
            }

            @Override
            protected T defaultOf(Item item) {
                return usual != null && (reader == null || on.test(item)) ? usual.apply(item) : null;
            }
        };
    }

    private static DataComponentType<AdventureModePredicate> blocks(String key, int bit) {
        return in(ALWAYS, AdventureModePredicate.CODEC, null, (item, tag) -> map(list(tag, key, Tag.TAG_STRING), l -> AdventureModePredicate.load(l, !StackTag.hidden(tag, bit))), (item, tag, v) -> {
            StackTag.put(tag, key, v == null ? null : v.save());
            StackTag.hide(tag, bit, v != null && !v.showInTooltip());
        });
    }

    /** Everything of a compound no component owns; what collides with a component goes to a compound of its own. */
    /**
     * What no other component owns. A copy both ways: 1.20.1 code changes the tag of a stack in place, and a value somebody
     * kept to tell whether the data changed must not change with it.
     */
    private static final class Rest extends DataComponentType<CustomData> {
        private final String parent, kept;
        private final java.util.function.BiPredicate<Item, String> owned;

        Rest(String parent, String kept, java.util.function.BiPredicate<Item, String> owned) {
            super(CustomData.CODEC);
            this.parent = parent;
            this.kept = kept;
            this.owned = owned;
        }

        @Override
        protected CustomData read(Item item, CompoundTag tag) {
            CompoundTag from = parent == null ? tag : StackTag.sub(tag, parent), beside = StackTag.sub(tag, kept);
            // empty data is not the same as none: a legacy mod gives a stack an empty tag, then fills it
            boolean some = false, none = parent == null ? !tag.isEmpty() && !tag.contains(kept) : !tag.contains(kept);
            for (String key : from.getAllKeys()) some |= owned.test(item, key);
            if (!some && !tag.contains(kept)) return from.isEmpty() && none ? null : CustomData.of(from);
            CompoundTag out = new CompoundTag();
            for (String key : from.getAllKeys()) if (!owned.test(item, key)) out.put(key, from.get(key).copy());
            // the id is only there to tell whose data the component's is
            if (parent != null && some && beside.isEmpty() && out.size() == 1 && out.contains("id")) out.remove("id");
            for (String key : beside.getAllKeys()) out.put(key, beside.get(key).copy());
            return out.isEmpty() && none ? null : CustomData.wrap(out);
        }

        @Override
        protected void write(Item item, CompoundTag tag, CustomData value) {
            CompoundTag out = parent == null ? tag : StackTag.shallow(StackTag.sub(tag, parent)), beside = new CompoundTag();
            for (String key : Set.copyOf(out.getAllKeys())) if (!owned.test(item, key)) out.remove(key);
            if (value != null) for (String key : value.getUnsafe().getAllKeys()) (owned.test(item, key) ? beside : out).put(key, value.getUnsafe().get(key).copy());
            if (parent != null) StackTag.put(tag, parent, out.isEmpty() ? null : out);
            StackTag.put(tag, kept, beside.isEmpty() && (value == null || !value.isEmpty()) ? null : beside);
        }
    }

    /** {@code display.Name}, unless that is what {@link ItemName} put there. */
    private static final class CustomName extends DataComponentType<Component> {
        CustomName() {
            super(ExtraCodecs.FLAT_COMPONENT);
        }

        @Override
        protected Component read(Item item, CompoundTag tag) {
            String name = StackTag.sub(tag, StackTag.DISPLAY).getString("Name");
            return name.isEmpty() || name.equals(ItemName.shown(tag)) ? null : text(name);
        }

        @Override
        protected void write(Item item, CompoundTag tag, Component value) {
            String name = value != null ? Component.Serializer.toJson(value) : ItemName.shown(tag);
            StackTag.inside(tag, StackTag.DISPLAY, d -> StackTag.put(d, "Name", name == null ? null : StringTag.valueOf(name)));
        }
    }

    /** The game has one name for a stack: without a custom one this is shown in its place, upright as the name of an item. */
    private static final class ItemName extends DataComponentType<Component> {
        private static final String KEY = "minecraft:item_name";

        ItemName() {
            super(ExtraCodecs.FLAT_COMPONENT);
        }

        static String shown(CompoundTag tag) {
            Component own = tag.contains(KEY, Tag.TAG_STRING) ? text(tag.getString(KEY)) : null;
            return own == null ? null : Component.Serializer.toJson(own.copy().withStyle(s -> s.isItalic() ? s : s.withItalic(false)));
        }

        @Override
        protected void write(Item item, CompoundTag tag, Component value) {
            String name = StackTag.sub(tag, StackTag.DISPLAY).getString("Name");
            boolean free = name.isEmpty() || name.equals(shown(tag));
            super.write(item, tag, value);
            String next = shown(tag);
            if (free) StackTag.inside(tag, StackTag.DISPLAY, d -> StackTag.put(d, "Name", next == null ? null : StringTag.valueOf(next)));
        }
    }

    /** {@code AttributeModifiers} replaces the item's own; without it a hidden tooltip is the item's own, hidden. */
    private static final class Attributes extends DataComponentType<ItemAttributeModifiers> {
        private static final String KEY = "AttributeModifiers";

        Attributes() {
            super(ItemAttributeModifiers.CODEC);
        }

        @Override
        protected ItemAttributeModifiers read(Item item, CompoundTag tag) {
            boolean hidden = StackTag.hidden(tag, 2);
            if (tag.contains(KEY, Tag.TAG_LIST)) return new ItemAttributeModifiers(ItemAttributeModifiers.load(tag.getList(KEY, Tag.TAG_COMPOUND)), !hidden);
            return hidden ? ItemDefaults.get(item, this).withTooltip(false) : null;
        }

        @Override
        protected void write(Item item, CompoundTag tag, ItemAttributeModifiers value) {
            StackTag.put(tag, KEY, value == null || value.modifiers().equals(ItemDefaults.get(item, this).modifiers()) ? null : value.save());
            StackTag.hide(tag, 2, value != null && !value.showInTooltip());
        }

        @Override
        protected void writeRemoved(Item item, CompoundTag tag) {
            write(item, tag, ItemAttributeModifiers.EMPTY);
        }

        /** Armour has none in 1.21.1 either: the game asks the item when the component is empty. */
        @Override
        protected ItemAttributeModifiers defaultOf(Item item) {
            if (item instanceof ArmorItem) return ItemAttributeModifiers.EMPTY;
            List<ItemAttributeModifiers.Entry> own = ItemAttributeModifiers.of(item);
            return own.isEmpty() ? ItemAttributeModifiers.EMPTY : new ItemAttributeModifiers(own, true);
        }
    }

    // ------------------------------------------------------------------ pieces of tags

    private static <A, B> B map(A value, Function<A, B> to) {
        return value == null ? null : to.apply(value);
    }

    private static Integer number(CompoundTag tag, String key) {
        return tag.get(key) instanceof NumericTag n ? n.getAsInt() : null;
    }

    /** Null when there is no such list or it is empty. */
    private static ListTag list(CompoundTag tag, String key, int type) {
        ListTag list = tag.getList(key, type);
        return list.isEmpty() ? null : list;
    }

    private static CompoundTag blockEntity(CompoundTag tag) {
        return StackTag.sub(tag, StackTag.BLOCK_ENTITY);
    }

    private static void inBlockEntity(CompoundTag tag, String key, Tag value) {
        StackTag.inside(tag, StackTag.BLOCK_ENTITY, d -> StackTag.put(d, key, value));
    }

    private static ListTag strings(List<String> strings) {
        ListTag out = new ListTag();
        for (String s : strings) out.add(StringTag.valueOf(s));
        return out;
    }

    /** Null when it is no text in JSON. */
    private static Component text(String json) {
        try {
            return Component.Serializer.fromJson(json);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static <T> List<Filterable<T>> pages(ListTag list, CompoundTag tag, Function<String, T> read) {
        CompoundTag filtered = StackTag.sub(tag, "filtered_pages");
        List<Filterable<T>> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            String key = String.valueOf(i);
            out.add(new Filterable<>(read.apply(list.getString(i)), filtered.contains(key, Tag.TAG_STRING) ? Optional.of(read.apply(filtered.getString(key))) : Optional.empty()));
        }
        return out;
    }

    private static <T> void pages(CompoundTag tag, List<Filterable<T>> pages, Function<T, String> write) {
        ListTag list = new ListTag();
        CompoundTag filtered = new CompoundTag();
        if (pages != null) {
            for (Filterable<T> page : pages) {
                page.filtered().ifPresent(p -> filtered.putString(String.valueOf(list.size()), write.apply(p)));
                list.add(StringTag.valueOf(write.apply(page.raw())));
            }
        }
        StackTag.put(tag, "pages", list.isEmpty() ? null : list);
        StackTag.put(tag, "filtered_pages", filtered.isEmpty() ? null : filtered);
    }

    private static PotDecorations sherds(ListTag list) {
        return PotDecorations.of(list.stream().map(t -> BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(t.getAsString()))).map(i -> i == Items.AIR ? Items.BRICK : i).toList());
    }

    private static MapDecorations icons(ListTag list) {
        Map<String, MapDecorations.Entry> out = new java.util.LinkedHashMap<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            out.put(c.getString("id"), new MapDecorations.Entry(MapDecorationTypes.of(net.minecraft.world.level.saveddata.maps.MapDecoration.Type.byIcon(c.getByte("type"))),
                    c.getDouble("x"), c.getDouble("z"), (float) c.getDouble("rot")));
        }
        return new MapDecorations(out);
    }

    private static ListTag icons(MapDecorations icons) {
        ListTag out = new ListTag();
        icons.decorations().forEach((id, icon) -> {
            CompoundTag c = new CompoundTag();
            c.putString("id", id);
            c.putByte("type", MapDecorationTypes.type(icon.type()).getIcon());
            c.putDouble("x", icon.x());
            c.putDouble("z", icon.z());
            c.putDouble("rot", icon.rotation());
            out.add(c);
        });
        return out;
    }
}
