package dev.modding.legacyconnector.host.component;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.modding.legacyconnector.host.Holders;
import dev.modding.legacyconnector.host.Modifiers;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;

public record ItemAttributeModifiers(List<Entry> modifiers, boolean showInTooltip) {
    public static final ItemAttributeModifiers EMPTY = new ItemAttributeModifiers(List.of(), true);
    private static final Codec<ItemAttributeModifiers> FULL = RecordCodecBuilder.create(i -> i.group(Entry.CODEC.listOf().fieldOf("modifiers").forGetter(ItemAttributeModifiers::modifiers),
            Codec.BOOL.optionalFieldOf("show_in_tooltip", true).forGetter(ItemAttributeModifiers::showInTooltip)).apply(i, ItemAttributeModifiers::new));
    public static final Codec<ItemAttributeModifiers> CODEC = Codec.either(FULL, Entry.CODEC.listOf()).xmap(e -> e.map(m -> m, list -> new ItemAttributeModifiers(list, true)), Either::left);

    public ItemAttributeModifiers withTooltip(boolean show) {
        return new ItemAttributeModifiers(modifiers, show);
    }

    public ItemAttributeModifiers withModifierAdded(Holder<Attribute> attribute, AttributeModifier modifier, EquipmentSlotGroup slot) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : modifiers) if (!e.matches(attribute, Modifiers.id(modifier))) out.add(e);
        out.add(new Entry(attribute, modifier, slot));
        return new ItemAttributeModifiers(List.copyOf(out), showInTooltip);
    }

    public void forEach(EquipmentSlot slot, BiConsumer<Holder<Attribute>, AttributeModifier> to) {
        for (Entry e : modifiers) if (e.slot.test(slot)) to.accept(e.attribute, e.modifier);
    }

    public static Builder builder() {
        return new Builder();
    }

    /** What an item that answers for each slot says. */
    public static ItemAttributeModifiers of(java.util.function.Function<EquipmentSlot, com.google.common.collect.Multimap<Attribute, AttributeModifier>> slots) {
        List<Entry> out = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values())
            slots.apply(slot).forEach((attribute, modifier) -> out.add(new Entry(Holders.attribute(attribute), modifier, EquipmentSlotGroup.bySlot(slot))));
        return new ItemAttributeModifiers(out, true);
    }

    public com.google.common.collect.Multimap<Attribute, AttributeModifier> forSlot(EquipmentSlot slot) {
        var out = com.google.common.collect.LinkedHashMultimap.<Attribute, AttributeModifier>create();
        for (Entry e : modifiers) if (e.slot.test(slot)) out.put(e.attribute.value(), e.modifier);
        return out;
    }

    static List<Entry> of(Item item) {
        List<Entry> out = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            item.getDefaultAttributeModifiers(slot).forEach((attribute, modifier) -> out.add(new Entry(Holders.attribute(attribute), modifier, EquipmentSlotGroup.bySlot(slot))));
        }
        return out;
    }

    static List<Entry> load(ListTag list) {
        List<Entry> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(c.getString("AttributeName"));
            Attribute attribute = id == null ? null : BuiltInRegistries.ATTRIBUTE.get(id);
            AttributeModifier modifier = AttributeModifier.load(c);
            if (attribute == null || modifier == null) continue;
            EquipmentSlotGroup slot = EquipmentSlotGroup.ANY;
            if (c.contains("Slot", Tag.TAG_STRING)) for (EquipmentSlotGroup g : EquipmentSlotGroup.values()) if (g.getSerializedName().equals(c.getString("Slot"))) slot = g;
            out.add(new Entry(Holders.attribute(attribute), modifier, slot));
        }
        return out;
    }

    ListTag save() {
        ListTag out = new ListTag();
        for (Entry e : modifiers) {
            CompoundTag c = e.modifier.save();
            c.putString("AttributeName", String.valueOf(BuiltInRegistries.ATTRIBUTE.getKey(e.attribute.value())));
            if (e.slot == EquipmentSlotGroup.ANY) out.add(c);
            for (EquipmentSlot slot : e.slot.single()) {
                CompoundTag own = c.copy();
                own.putString("Slot", slot.getName());
                out.add(own);
            }
        }
        return out;
    }

    public record Entry(Holder<Attribute> attribute, AttributeModifier modifier, EquipmentSlotGroup slot) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(BuiltInRegistries.ATTRIBUTE.holderByNameCodec().fieldOf("type").forGetter(Entry::attribute),
                ResourceLocation.CODEC.fieldOf("id").forGetter(e -> Modifiers.id(e.modifier)), Codec.DOUBLE.fieldOf("amount").forGetter(e -> e.modifier.getAmount()),
                Modifiers.OPERATION_CODEC.fieldOf("operation").forGetter(e -> e.modifier.getOperation()),
                EquipmentSlotGroup.CODEC.optionalFieldOf("slot", EquipmentSlotGroup.ANY).forGetter(Entry::slot))
                .apply(i, (type, id, amount, operation, slot) -> new Entry(type, Modifiers.create(id, amount, operation), slot)));

        public boolean matches(Holder<Attribute> attribute, ResourceLocation id) {
            return attribute.equals(this.attribute) && Modifiers.id(modifier).equals(id);
        }

        /** Two modifiers of 1.20.1 are equal when their ids are; here the amount and the operation count too. */
        @Override
        public boolean equals(Object o) {
            return o instanceof Entry e && attribute.equals(e.attribute) && slot == e.slot && modifier.getId().equals(e.modifier.getId())
                    && Double.compare(modifier.getAmount(), e.modifier.getAmount()) == 0 && modifier.getOperation() == e.modifier.getOperation();
        }

        @Override
        public int hashCode() {
            return Objects.hash(attribute, slot, modifier.getId(), modifier.getAmount(), modifier.getOperation());
        }
    }

    public static final class Builder {
        private final List<Entry> entries = new ArrayList<>();

        private Builder() {
        }

        public Builder add(Holder<Attribute> attribute, AttributeModifier modifier, EquipmentSlotGroup slot) {
            entries.add(new Entry(attribute, modifier, slot));
            return this;
        }

        public ItemAttributeModifiers build() {
            return new ItemAttributeModifiers(List.copyOf(entries), true);
        }
    }
}
