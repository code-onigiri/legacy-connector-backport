package dev.modding.legacyconnector.host.component;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.modding.legacyconnector.host.Holders;
import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.Collections;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class ItemEnchantments {
    public static final ItemEnchantments EMPTY = new ItemEnchantments(new Object2IntLinkedOpenHashMap<>(), true);
    private static final Codec<Object2IntMap<Holder<Enchantment>>> LEVELS = Codec.unboundedMap(BuiltInRegistries.ENCHANTMENT.holderByNameCodec(), ExtraCodecs.intRange(0, 255))
            .xmap(Object2IntLinkedOpenHashMap::new, map -> map);
    private static final Codec<ItemEnchantments> FULL = RecordCodecBuilder.create(i -> i.group(LEVELS.fieldOf("levels").forGetter(e -> e.levels),
            Codec.BOOL.optionalFieldOf("show_in_tooltip", true).forGetter(e -> e.showInTooltip)).apply(i, ItemEnchantments::new));
    public static final Codec<ItemEnchantments> CODEC = Codec.either(FULL, LEVELS).xmap(e -> e.map(f -> f, levels -> new ItemEnchantments(levels, true)), Either::left);

    final Object2IntMap<Holder<Enchantment>> levels;
    final boolean showInTooltip;

    ItemEnchantments(Object2IntMap<Holder<Enchantment>> levels, boolean showInTooltip) {
        this.levels = levels;
        this.showInTooltip = showInTooltip;
    }

    /** From {@code Enchantments} or {@code StoredEnchantments}; an enchantment that is gone is skipped. */
    static ItemEnchantments load(ListTag list, boolean showInTooltip) {
        Object2IntMap<Holder<Enchantment>> levels = new Object2IntLinkedOpenHashMap<>();
        for (int i = 0; i < list.size(); i++) {
            ResourceLocation id = EnchantmentHelper.getEnchantmentId(list.getCompound(i));
            Enchantment enchantment = id == null ? null : BuiltInRegistries.ENCHANTMENT.getOptional(id).orElse(null);
            int level = EnchantmentHelper.getEnchantmentLevel(list.getCompound(i));
            if (enchantment != null && level > 0) levels.putIfAbsent(Holders.enchantment(enchantment), level);
        }
        return new ItemEnchantments(levels, showInTooltip);
    }

    ListTag save() {
        ListTag out = new ListTag();
        for (Object2IntMap.Entry<Holder<Enchantment>> e : levels.object2IntEntrySet()) {
            out.add(EnchantmentHelper.storeEnchantment(EnchantmentHelper.getEnchantmentId(e.getKey().value()), e.getIntValue()));
        }
        return out;
    }

    /** {@code EnchantmentHelper.updateEnchantments}: a book keeps its enchantments in a component of their own. */
    public static ItemEnchantments update(ItemStack stack, Consumer<Mutable> change) {
        DataComponentType<ItemEnchantments> type = stack.is(Items.ENCHANTED_BOOK) ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS;
        ItemEnchantments old = Components.get(stack, type);
        if (old == null) return EMPTY;
        Mutable mutable = new Mutable(old);
        change.accept(mutable);
        ItemEnchantments changed = mutable.toImmutable();
        Components.set(stack, type, changed);
        return changed;
    }

    /** {@code ItemStack.enchant}. */
    public static void add(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        update(stack, m -> m.upgrade(enchantment, level));
    }

    public int getLevel(Holder<Enchantment> enchantment) {
        return levels.getInt(enchantment);
    }

    public ItemEnchantments withTooltip(boolean show) {
        return new ItemEnchantments(levels, show);
    }

    public Set<Holder<Enchantment>> keySet() {
        return Collections.unmodifiableSet(levels.keySet());
    }

    public Set<Object2IntMap.Entry<Holder<Enchantment>>> entrySet() {
        return Collections.unmodifiableSet(levels.object2IntEntrySet());
    }

    public int size() {
        return levels.size();
    }

    public boolean isEmpty() {
        return levels.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ItemEnchantments e && showInTooltip == e.showInTooltip && levels.equals(e.levels);
    }

    @Override
    public int hashCode() {
        return 31 * levels.hashCode() + Boolean.hashCode(showInTooltip);
    }

    @Override
    public String toString() {
        return "ItemEnchantments{enchantments=" + levels + ", showInTooltip=" + showInTooltip + "}";
    }

    public static final class Mutable {
        private final Object2IntMap<Holder<Enchantment>> levels;
        private final boolean showInTooltip;

        public Mutable(ItemEnchantments from) {
            levels = new Object2IntLinkedOpenHashMap<>(from.levels);
            showInTooltip = from.showInTooltip;
        }

        /** A level of 0 or less takes the enchantment away. */
        public void set(Holder<Enchantment> enchantment, int level) {
            if (level <= 0) levels.removeInt(enchantment);
            else levels.put(enchantment, Math.min(level, 255));
        }

        public void upgrade(Holder<Enchantment> enchantment, int level) {
            if (level > 0) levels.put(enchantment, Math.min(Math.max(levels.getInt(enchantment), level), 255));
        }

        public void removeIf(Predicate<Holder<Enchantment>> which) {
            levels.keySet().removeIf(which);
        }

        public int getLevel(Holder<Enchantment> enchantment) {
            return levels.getInt(enchantment);
        }

        public Set<Holder<Enchantment>> keySet() {
            return levels.keySet();
        }

        public ItemEnchantments toImmutable() {
            return new ItemEnchantments(new Object2IntLinkedOpenHashMap<>(levels), showInTooltip);
        }
    }
}
