package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import java.util.Locale;
import java.util.Set;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;

/** Where an attribute modifier works; without the body slot, which 1.20.1 does not have. */
public enum EquipmentSlotGroup implements StringRepresentable {
    ANY(EquipmentSlot.values()), MAINHAND(EquipmentSlot.MAINHAND), OFFHAND(EquipmentSlot.OFFHAND), HAND(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND),
    FEET(EquipmentSlot.FEET), LEGS(EquipmentSlot.LEGS), CHEST(EquipmentSlot.CHEST), HEAD(EquipmentSlot.HEAD),
    ARMOR(EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD);

    public static final Codec<EquipmentSlotGroup> CODEC = StringRepresentable.fromEnum(EquipmentSlotGroup::values);

    private final Set<EquipmentSlot> slots;

    EquipmentSlotGroup(EquipmentSlot... slots) {
        this.slots = Set.of(slots);
    }

    public static EquipmentSlotGroup bySlot(EquipmentSlot slot) {
        return switch (slot) {
            case MAINHAND -> MAINHAND;
            case OFFHAND -> OFFHAND;
            case FEET -> FEET;
            case LEGS -> LEGS;
            case CHEST -> CHEST;
            case HEAD -> HEAD;
        };
    }

    public boolean test(EquipmentSlot slot) {
        return slots.contains(slot);
    }

    /** The slots to write into a tag: 1.20.1 knows single slots, or none for all of them. */
    Set<EquipmentSlot> single() {
        return this == ANY ? Set.of() : slots;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
