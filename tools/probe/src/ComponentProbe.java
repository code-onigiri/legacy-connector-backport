import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.Filterable;
import net.minecraft.util.Unit;
import net.minecraft.world.LockCode;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.entity.PotDecorations;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;

/**
 * Prints what the component API answers. Written against 1.21.1; the same file runs there as it is and on 1.20.1 after the conversion,
 * and tools/probe.sh compares the two outputs.
 */
public final class ComponentProbe {
    private static HolderLookup.Provider lookup;
    private static DynamicOps<JsonElement> ops;
    /** Values to put on stacks, by component. */
    private static final Map<DataComponentType<?>, List<Object>> VALUES = new LinkedHashMap<>();
    /** Changes the game of 1.20.1 has no place for on a stack: not part of what the game itself is asked. */
    private static final List<DataComponentType<?>> TOLD_BY_GAME = List.of(DataComponents.DAMAGE, DataComponents.CUSTOM_NAME, DataComponents.ENCHANTMENTS, DataComponents.UNBREAKABLE);

    static void run(HolderLookup.Provider registries) {
        lookup = registries;
        ops = RegistryOps.create(JsonOps.INSTANCE, lookup);
        values();
        defaults();
        single();
        collisions();
        enchanting();
        contents();
        patches();
        random(20000);
    }

    @SafeVarargs
    private static <T> void add(DataComponentType<T> type, T... values) {
        VALUES.put(type, List.of(values));
    }

    private static Holder<Enchantment> enchantment(ResourceKey<Enchantment> key) {
        return lookup.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static ItemEnchantments enchantments(Object... pairs) {
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        for (int i = 0; i < pairs.length; i += 2) {
            @SuppressWarnings("unchecked") ResourceKey<Enchantment> key = (ResourceKey<Enchantment>) pairs[i];
            m.set(enchantment(key), (Integer) pairs[i + 1]);
        }
        return m.toImmutable();
    }

    private static ItemStack named(Item item, int count, String name) {
        ItemStack out = new ItemStack(item, count);
        out.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return out;
    }

    private static CompoundTag tag(String text) {
        try {
            return TagParser.parseTag(text);
        } catch (Exception e) {
            throw new IllegalArgumentException(text, e);
        }
    }

    private static void values() {
        add(DataComponents.CUSTOM_DATA, CustomData.of(tag("{own:1b,list:[1,2]}")), CustomData.of(tag("{display:{Name:\"plain\",own:3},HideFlags:7,Damage:9}")),
                CustomData.of(tag("{Enchantments:[{id:\"minecraft:mending\",lvl:1s}],Potion:\"x\",pages:[\"a\"],SkullOwner:\"b\"}")), CustomData.EMPTY);
        add(DataComponents.MAX_STACK_SIZE, 1, 16, 64);
        add(DataComponents.MAX_DAMAGE, 5, 250);
        add(DataComponents.DAMAGE, 0, 3, 12);
        add(DataComponents.REPAIR_COST, 0, 7);
        add(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(0), new CustomModelData(12));
        add(DataComponents.UNBREAKABLE, new Unbreakable(true), new Unbreakable(false));
        add(DataComponents.CUSTOM_NAME, Component.literal("own"), Component.translatable("item.minecraft.stick").withStyle(ChatFormatting.RED));
        add(DataComponents.ITEM_NAME, Component.literal("item"), Component.literal("slanted").withStyle(ChatFormatting.ITALIC));
        add(DataComponents.LORE, new ItemLore(List.of(Component.literal("one"), Component.literal("two").withStyle(ChatFormatting.BLUE))), ItemLore.EMPTY);
        add(DataComponents.RARITY, Rarity.EPIC, Rarity.COMMON);
        add(DataComponents.ENCHANTMENTS, enchantments(Enchantments.SHARPNESS, 3, Enchantments.LOOTING, 1), enchantments(Enchantments.MENDING, 1).withTooltip(false),
                ItemEnchantments.EMPTY, ItemEnchantments.EMPTY.withTooltip(false));
        add(DataComponents.STORED_ENCHANTMENTS, enchantments(Enchantments.EFFICIENCY, 5), ItemEnchantments.EMPTY);
        add(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 4.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.MOVEMENT_SPEED, new AttributeModifier(ResourceLocation.fromNamespaceAndPath("probe", "fast"), 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.ANY)
                .build(), ItemAttributeModifiers.EMPTY.withTooltip(false), ItemAttributeModifiers.EMPTY);
        add(DataComponents.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
        add(DataComponents.HIDE_TOOLTIP, Unit.INSTANCE);
        add(DataComponents.FIRE_RESISTANT, Unit.INSTANCE);
        add(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true, false);
        add(DataComponents.DYED_COLOR, new DyedItemColor(0x123456, true), new DyedItemColor(0x654321, false));
        add(DataComponents.MAP_COLOR, new MapItemColor(0x112233), MapItemColor.DEFAULT);
        add(DataComponents.MAP_ID, new MapId(4));
        add(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY.withDecoration("a", new MapDecorations.Entry(MapDecorationTypes.RED_X, 1.5, -2, 90)), MapDecorations.EMPTY);
        add(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStack(Items.ARROW)), ChargedProjectiles.EMPTY);
        add(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(new ItemStack(Items.STONE, 3), named(Items.STICK, 1, "in"))), BundleContents.EMPTY);
        add(DataComponents.POTION_CONTENTS, new PotionContents(Potions.STRONG_HEALING), PotionContents.EMPTY,
                new PotionContents(Optional.of(Potions.SWIFTNESS), Optional.of(0x00FF00), List.of(new MobEffectInstance(MobEffects.POISON, 40, 2, true, false))));
        add(DataComponents.SUSPICIOUS_STEW_EFFECTS, new SuspiciousStewEffects(List.of(new SuspiciousStewEffects.Entry(MobEffects.BLINDNESS, 70))), SuspiciousStewEffects.EMPTY);
        add(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(List.of(Filterable.passThrough("page"), new Filterable<>("rude", Optional.of("###")))), WritableBookContent.EMPTY);
        add(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("title"), "author", 1, List.of(Filterable.passThrough(Component.literal("page"))), true),
                new WrittenBookContent(new Filterable<>("t", Optional.of("f")), "", 0, List.of(), false));
        add(DataComponents.FIREWORK_EXPLOSION, new FireworkExplosion(FireworkExplosion.Shape.STAR, IntList.of(255, 65280), IntList.of(1), true, false), FireworkExplosion.DEFAULT);
        add(DataComponents.FIREWORKS, new Fireworks(3, List.of(new FireworkExplosion(FireworkExplosion.Shape.BURST, IntList.of(9), IntList.of(), false, true))), new Fireworks(1, List.of()));
        add(DataComponents.BASE_COLOR, DyeColor.LIME);
        add(DataComponents.POT_DECORATIONS, new PotDecorations(Items.BRICK, Items.ANGLER_POTTERY_SHERD, Items.BRICK, Items.SKULL_POTTERY_SHERD), PotDecorations.EMPTY);
        add(DataComponents.PROFILE, new ResolvableProfile(Optional.of("Name"), Optional.of(new java.util.UUID(1, 2)), new com.mojang.authlib.properties.PropertyMap()));
        add(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of("lit", "true")));
        add(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(ItemStack.EMPTY, new ItemStack(Items.DIRT, 5), named(Items.BOOK, 1, "deep"), ItemStack.EMPTY)), ItemContainerContents.EMPTY);
        add(DataComponents.LOCK, new LockCode("key"));
        add(DataComponents.CONTAINER_LOOT, new SeededContainerLoot(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace("chests/igloo_chest")), 5));
        add(DataComponents.ENTITY_DATA, CustomData.of(tag("{id:\"minecraft:pig\",Health:3f}")));
        add(DataComponents.BUCKET_ENTITY_DATA, CustomData.of(tag("{Health:2f}")));
        add(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(tag("{id:\"minecraft:chest\",own:4}")), CustomData.of(tag("{id:\"minecraft:chest\",Items:[],Lock:\"other\"}")));
        add(DataComponents.RECIPES, List.of(ResourceLocation.withDefaultNamespace("stick")), List.of());
    }

    // ------------------------------------------------------------------ words for values

    private static JsonElement sorted(JsonElement e) {
        if (e instanceof JsonObject o) {
            TreeMap<String, JsonElement> keys = new TreeMap<>();
            for (Map.Entry<String, JsonElement> x : o.entrySet()) keys.put(x.getKey(), sorted(x.getValue()));
            // plain text is an object in 1.20.1, and Forge has no cures on an effect
            keys.remove("neoforge:cures");
            if (keys.size() == 1 && keys.containsKey("text")) return keys.get("text");
            JsonObject out = new JsonObject();
            keys.forEach(out::add);
            return out;
        }
        if (e instanceof JsonArray l) {
            JsonArray out = new JsonArray();
            for (JsonElement x : l) out.add(sorted(x));
            return out;
        }
        // text inside of other values is JSON in a string
        return e.isJsonPrimitive() && e.getAsJsonPrimitive().isString() && e.getAsString().matches("(?s)[{\"].*") ? new JsonPrimitive(text(e.getAsString())) : e;
    }

    /** Text components are JSON in a string, with keys in no fixed order. */
    private static String text(String json) {
        try {
            return sorted(JsonParser.parseString(json)).toString();
        } catch (RuntimeException e) {
            return json;
        }
    }

    private static String stacks(Iterable<ItemStack> stacks) {
        List<String> out = new ArrayList<>();
        for (ItemStack s : stacks) out.add(show(s));
        return out.toString();
    }

    @SuppressWarnings("unchecked")
    private static <T> String word(DataComponentType<T> type, Object value) {
        if (value == null) return "none";
        // stacks have another form in 1.20.1, and food is an object there
        if (value instanceof ItemContainerContents c) return c.getSlots() + stacks(c.stream().toList());
        if (value instanceof BundleContents c) return stacks(c.items());
        if (value instanceof ChargedProjectiles c) return stacks(c.getItems());
        if (type == DataComponents.FOOD) return "food";
        if (value instanceof ItemEnchantments e) {
            TreeMap<String, Integer> levels = new TreeMap<>();
            for (Holder<Enchantment> h : e.keySet()) levels.put(h.unwrapKey().orElseThrow().location().getPath(), e.getLevel(h));
            return levels + (e.equals(e.withTooltip(true)) ? "" : " hidden");
        }
        if (type.codec() == null) return String.valueOf(value);
        JsonElement json = type.codec().encodeStart(ops, (T) value).result().orElse(null);
        if (json == null) return "unencodable " + value;
        return json.isJsonPrimitive() && json.getAsJsonPrimitive().isString() ? text(json.getAsString()) : sorted(json).toString();
    }

    private static String name(DataComponentType<?> type) {
        return BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type).getPath();
    }

    private static String show(DataComponentPatch patch) {
        TreeMap<String, String> out = new TreeMap<>();
        for (Map.Entry<DataComponentType<?>, Optional<?>> e : patch.entrySet()) out.put(name(e.getKey()), e.getValue().isPresent() ? word(e.getKey(), e.getValue().get()) : "removed");
        return out.toString();
    }

    private static String show(ItemStack stack) {
        return stack.isEmpty() ? "empty" : stack.getCount() + " " + BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath() + show(stack.getComponentsPatch());
    }

    private static void say(String what, Object answer) {
        System.out.println(what + " = " + answer);
    }

    // ------------------------------------------------------------------ parts

    /** The rarity of these two is another in 1.21.1. */
    private static final List<Item> OTHER_RARITY = List.of(Items.TRIDENT, Items.PIGLIN_BANNER_PATTERN);

    private static void defaults() {
        for (Item item : BuiltInRegistries.ITEM) {
            if (OTHER_RARITY.contains(item)) continue;
            TreeMap<String, String> out = new TreeMap<>();
            for (TypedDataComponent<?> c : item.components()) if ((VALUES.containsKey(c.type()) || c.type() == DataComponents.FOOD) && !nothing(item, c.type(), c.value())) out.put(name(c.type()), word(c.type(), c.value()));
            say("default " + BuiltInRegistries.ITEM.getKey(item).getPath(), out);
        }
    }

    private static final List<Item> ITEMS = List.of(Items.STICK, Items.DIAMOND_SWORD, Items.LEATHER_BOOTS, Items.POTION, Items.CHEST, Items.WRITTEN_BOOK, Items.WRITABLE_BOOK, Items.ENCHANTED_BOOK,
            Items.PLAYER_HEAD, Items.SHIELD, Items.CROSSBOW, Items.BUNDLE, Items.FILLED_MAP, Items.FIREWORK_ROCKET, Items.FIREWORK_STAR, Items.TROPICAL_FISH_BUCKET, Items.DECORATED_POT,
            Items.SUSPICIOUS_STEW, Items.KNOWLEDGE_BOOK, Items.RED_SHULKER_BOX, Items.TIPPED_ARROW, Items.PIG_SPAWN_EGG, Items.BEACON);

    @SuppressWarnings("unchecked")
    private static <T> Object set(ItemStack stack, DataComponentType<T> type, Object value) {
        return stack.set(type, (T) value);
    }

    /** What the game itself makes of the stack. */
    private static String game(ItemStack stack) {
        return stack.getHoverName().getString() + " damage " + (stack.isDamageableItem() ? stack.getDamageValue() : 0) + " enchanted " + stack.isEnchanted() + " worn " + stack.isDamageableItem()
                + " sharp " + EnchantmentHelper.getItemEnchantmentLevel(enchantment(Enchantments.SHARPNESS), stack);
    }

    /** An empty value where the item gives none: 1.20.1 has one form for that and for no value. */
    private static boolean nothing(Item item, DataComponentType<?> type, Object value) {
        // a decorated pot stacks since 1.20.2
        if (item == Items.DECORATED_POT && type == DataComponents.MAX_STACK_SIZE) return true;
        return item.components().get(type) == null && value == ItemEnchantments.EMPTY;
    }

    private static void single() {
        for (Item item : ITEMS) {
            for (Map.Entry<DataComponentType<?>, List<Object>> e : VALUES.entrySet()) {
                int n = 0;
                for (Object value : e.getValue()) {
                    if (nothing(item, e.getKey(), value)) continue;
                    ItemStack stack = new ItemStack(item);
                    String label = BuiltInRegistries.ITEM.getKey(item).getPath() + " " + name(e.getKey()) + " " + n++;
                    Object old = set(stack, e.getKey(), value);
                    say(label, show(stack) + " was " + word(e.getKey(), old) + " same " + value.equals(stack.get(e.getKey())) + " has " + stack.has(e.getKey()));
                    if (TOLD_BY_GAME.contains(e.getKey())) say(label + " game", game(stack));
                    ItemStack copy = stack.copy(), fresh = new ItemStack(item);
                    set(fresh, e.getKey(), value);
                    say(label + " equal", ItemStack.isSameItemSameComponents(stack, copy) + " " + ItemStack.isSameItemSameComponents(stack, fresh));
                    // back to what the item gives
                    set(copy, e.getKey(), item.components().get(e.getKey()));
                    say(label + " undone", show(copy) + " " + show(stack));
                }
            }
        }
    }

    private static void collisions() {
        ItemStack s = new ItemStack(Items.DIAMOND_SWORD);
        s.set(DataComponents.CUSTOM_NAME, Component.literal("name"));
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(tag("{display:{Name:\"other\"},own:1,Enchantments:[],HideFlags:63}")));
        say("collide 1", show(s) + game(s));
        s.set(DataComponents.ENCHANTMENTS, enchantments(Enchantments.SHARPNESS, 2));
        s.remove(DataComponents.CUSTOM_NAME);
        say("collide 2", show(s) + game(s));
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putInt("Damage", 5));
        say("collide 3", show(s) + game(s));
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> new ArrayList<>(t.getAllKeys()).forEach(t::remove));
        say("collide 4", show(s) + game(s));
        ItemStack chest = new ItemStack(Items.CHEST);
        chest.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIRT))));
        say("block 1", show(chest) + chest.has(DataComponents.BLOCK_ENTITY_DATA));
        chest.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(tag("{id:\"minecraft:chest\",Items:[{Slot:1b}],own:2}")));
        say("block 2", show(chest));
        chest.remove(DataComponents.BLOCK_ENTITY_DATA);
        say("block 3", show(chest));
        // the tag handed out stays the caller's
        CompoundTag mine = tag("{own:1}");
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(mine));
        mine.putInt("own", 2);
        CompoundTag copy = s.get(DataComponents.CUSTOM_DATA).copyTag();
        copy.putInt("own", 3);
        say("handed out", show(s));
        ItemStack before = s.copy();
        CustomData held = before.get(DataComponents.CUSTOM_DATA);
        s.set(DataComponents.REPAIR_COST, 4);
        before.set(DataComponents.CUSTOM_DATA, CustomData.of(tag("{own:9}")));
        say("held", held.copyTag() + show(s) + show(before));
        // both kinds of names
        ItemStack n = new ItemStack(Items.STICK);
        n.set(DataComponents.ITEM_NAME, Component.literal("of the item"));
        say("names 1", show(n) + n.getHoverName().getString());
        n.set(DataComponents.CUSTOM_NAME, Component.literal("own"));
        say("names 2", show(n) + n.getHoverName().getString());
        n.set(DataComponents.ITEM_NAME, Component.literal("changed"));
        say("names 3", show(n) + n.getHoverName().getString());
        n.remove(DataComponents.CUSTOM_NAME);
        say("names 4", show(n) + n.getHoverName().getString());
        say("empty", ItemStack.EMPTY.get(DataComponents.LORE) + " " + ItemStack.EMPTY.has(DataComponents.RARITY) + " " + ItemStack.EMPTY.getOrDefault(DataComponents.REPAIR_COST, 8)
                + " " + ItemStack.EMPTY.getComponentsPatch().isEmpty());
    }

    private static void enchanting() {
        for (Item item : List.of(Items.DIAMOND_SWORD, Items.ENCHANTED_BOOK, Items.STICK)) {
            ItemStack s = new ItemStack(item);
            s.enchant(enchantment(Enchantments.SHARPNESS), 2);
            say("enchant " + BuiltInRegistries.ITEM.getKey(item).getPath(), show(s) + game(s));
            EnchantmentHelper.updateEnchantments(s, m -> {
                m.set(enchantment(Enchantments.KNOCKBACK), 1);
                m.upgrade(enchantment(Enchantments.SHARPNESS), 1);
                m.upgrade(enchantment(Enchantments.SHARPNESS), 4);
            });
            say("update " + BuiltInRegistries.ITEM.getKey(item).getPath(), show(s) + game(s));
            EnchantmentHelper.updateEnchantments(s, m -> m.removeIf(e -> e.is(Enchantments.SHARPNESS)));
            say("remove " + BuiltInRegistries.ITEM.getKey(item).getPath(), show(s) + " " + s.getTagEnchantments().size());
        }
        ItemEnchantments e = enchantments(Enchantments.FORTUNE, 3, Enchantments.UNBREAKING, 2);
        say("levels", e.getLevel(enchantment(Enchantments.FORTUNE)) + " " + e.getLevel(enchantment(Enchantments.POWER)) + " " + e.size() + " " + e.keySet().size() + " " + e.isEmpty());
        say("same levels", e.equals(enchantments(Enchantments.UNBREAKING, 2, Enchantments.FORTUNE, 3)) + " " + e.equals(e.withTooltip(false)));
    }

    private static void contents() {
        for (Object o : VALUES.get(DataComponents.POTION_CONTENTS)) {
            PotionContents p = (PotionContents) o;
            List<String> effects = new ArrayList<>();
            p.getAllEffects().forEach(x -> effects.add(x.getEffect().unwrapKey().orElseThrow().location() + " " + x.getAmplifier() + " " + x.getDuration()));
            say("potion", Integer.toHexString(p.getColor()) + " " + p.hasEffects() + " " + p.is(Potions.STRONG_HEALING) + effects);
        }
        ItemContainerContents c = ItemContainerContents.fromItems(List.of(ItemStack.EMPTY, new ItemStack(Items.DIRT, 5), ItemStack.EMPTY));
        say("container", c.getSlots() + stacks(c.nonEmptyItems()) + show(c.copyOne()) + c.equals(ItemContainerContents.fromItems(List.of(ItemStack.EMPTY, new ItemStack(Items.DIRT, 5))))
                + c.equals(ItemContainerContents.fromItems(List.of(ItemStack.EMPTY, new ItemStack(Items.DIRT, 4)))));
        say("color", Integer.toHexString(DyedItemColor.getOrDefault(new ItemStack(Items.LEATHER_BOOTS), -6265536)));
        WrittenBookContent book = (WrittenBookContent) VALUES.get(DataComponents.WRITTEN_BOOK_CONTENT).get(0);
        say("book", book.tryCraftCopy().generation() + " " + (book.tryCraftCopy().tryCraftCopy() == null) + " " + book.getPages(false).size() + book.withReplacedPages(List.of()).resolved());
    }

    private static void patches() {
        for (Map.Entry<DataComponentType<?>, List<Object>> e : VALUES.entrySet()) {
            ItemStack s = new ItemStack(e.getKey() == DataComponents.CUSTOM_DATA ? Items.STICK : Items.DIAMOND_SWORD);
            set(s, e.getKey(), e.getValue().get(0));
            DataComponentPatch patch = s.getComponentsPatch();
            DataComponentPatch read = DataComponentPatch.CODEC.encodeStart(ops, patch).flatMap(j -> DataComponentPatch.CODEC.parse(ops, j)).result().orElse(null);
            // the enchantments of 1.21.1 belong to a world, which there is none of here
            if (!(e.getValue().get(0) instanceof ItemEnchantments)) say("patch " + name(e.getKey()), read == null ? "unreadable" : show(read) + read.equals(patch));
            ItemStack other = new ItemStack(Items.STICK);
            other.set(DataComponents.REPAIR_COST, 3);
            other.applyComponents(patch);
            say("applied " + name(e.getKey()), show(other));
            say("moved " + name(e.getKey()), show(s.transmuteCopy(Items.CHEST, 2)));
        }
        for (String text : new String[] {"{a:{b:[],c:0b},d:'x'}", "{}", "not a tag"}) {
            JsonObject json = new JsonObject();
            json.addProperty("minecraft:custom_data", text);
            say("text " + text, DataComponentPatch.CODEC.parse(ops, json).result().map(ComponentProbe::show).orElse("unreadable"));
        }
        DataComponentPatch built = DataComponentPatch.builder().set(DataComponents.REPAIR_COST, 2).set(DataComponents.DYED_COLOR, new DyedItemColor(5, true)).build();
        say("built", show(built) + built.size() + built.get(DataComponents.REPAIR_COST) + built.get(DataComponents.LORE) + show(built.forget(t -> t == DataComponents.DYED_COLOR)));
        PatchedDataComponentMap map = PatchedDataComponentMap.fromPatch(Items.DIAMOND_SWORD.components(), built);
        say("map", map.get(DataComponents.REPAIR_COST) + " " + map.has(DataComponents.MAX_DAMAGE) + " " + map.has(DataComponents.TRIM) + show(map.asPatch()));
        DataComponentPredicate asks = DataComponentPredicate.builder().expect(DataComponents.REPAIR_COST, 2).build();
        ItemStack s = new ItemStack(Items.STICK);
        boolean no = asks.test(s);
        s.set(DataComponents.REPAIR_COST, 2);
        say("asks", no + " " + asks.test(s) + show(asks.asPatch()) + DataComponentPredicate.allOf(DataComponentMap.EMPTY).test(s));
    }

    /** Many changes in a row on the same stacks: whatever one component leaves in another's place shows up. */
    private static void random(int steps) {
        Random r = new Random(1);
        List<DataComponentType<?>> types = new ArrayList<>(VALUES.keySet());
        ItemStack[] stacks = ITEMS.stream().map(ItemStack::new).toArray(ItemStack[]::new);
        for (int i = 0; i < steps; i++) {
            int at = r.nextInt(stacks.length);
            ItemStack s = stacks[at];
            DataComponentType<?> type = types.get(r.nextInt(types.size()));
            List<Object> values = VALUES.get(type);
            int kind = r.nextInt(8), pick = r.nextInt(values.size());
            // a default taken away has no place in 1.20.1 unless the game knows it
            Object usual = s.getItem().components().get(type);
            if (nothing(s.getItem(), type, values.get(pick))) continue;
            if (kind < 5) set(s, type, values.get(pick));
            else if (kind < 7) set(s, type, usual);
            else stacks[at] = s.copy();
            say("step " + i + " " + name(type), show(stacks[at]));
        }
    }
}
