package dev.modding.legacyconnector.host;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import dev.modding.legacyconnector.host.component.EquipmentSlotGroup;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;

/** 1.21.1 identifies an attribute modifier by a ResourceLocation, 1.20.1 by a UUID: the UUID is derived from the id, the name keeps it. */
public final class Modifiers {
    /** The two modifiers of weapons and tools, which the game itself looks for. */
    public static final ResourceLocation ATTACK_DAMAGE = new ResourceLocation("base_attack_damage"), ATTACK_SPEED = new ResourceLocation("base_attack_speed");
    private static final UUID ATTACK_DAMAGE_UUID = UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF"), ATTACK_SPEED_UUID = UUID.fromString("FA233E1C-4180-4865-B01B-BCCE9785ACA3");
    private static final String OF_UUID = "modifier/";
    private static final String[] OPERATIONS = {"add_value", "add_multiplied_base", "add_multiplied_total"};
    /** An operation by its number; the first for one that does not exist. */
    public static final java.util.function.IntFunction<AttributeModifier.Operation> BY_ID =
            id -> id < 0 || id > 2 ? AttributeModifier.Operation.ADDITION : AttributeModifier.Operation.fromValue(id);

    public static final Codec<AttributeModifier.Operation> OPERATION_CODEC = Codec.STRING.comapFlatMap(name -> {
        for (int i = 0; i < OPERATIONS.length; i++) if (OPERATIONS[i].equals(name)) return DataResult.success(AttributeModifier.Operation.fromValue(i));
        return DataResult.error(() -> "Unknown operation: " + name);
    }, o -> OPERATIONS[o.toValue()]);

    private Modifiers() {
    }

    public static void forEach(ItemStack stack, EquipmentSlot slot, BiConsumer<Holder<Attribute>, AttributeModifier> to) {
        stack.getAttributeModifiers(slot).forEach((attribute, modifier) -> to.accept(Holders.attribute(attribute), modifier));
    }

    /** The event of 1.20.1 is posted for each slot. */
    public static boolean add(ItemAttributeModifierEvent event, Holder<Attribute> attribute, AttributeModifier modifier, EquipmentSlotGroup slot) {
        return slot.test(event.getSlotType()) && event.addModifier(attribute.value(), modifier);
    }

    public static UUID uuid(ResourceLocation id) {
        if (id.equals(ATTACK_DAMAGE)) return ATTACK_DAMAGE_UUID;
        if (id.equals(ATTACK_SPEED)) return ATTACK_SPEED_UUID;
        if (id.getNamespace().equals("legacyconnector") && id.getPath().startsWith(OF_UUID)) {
            try {
                return UUID.fromString(id.getPath().substring(OF_UUID.length()));
            } catch (IllegalArgumentException notOneOfOurs) {
                // a name like any other
            }
        }
        if (id.getNamespace().equals("minecraft") && id.getPath().length() == 36) {
            try {
                return UUID.fromString(id.getPath()); // what id(AttributeModifier) made of a UUID
            } catch (IllegalArgumentException notOneOfOurs) {
                // a name like any other
            }
        }
        return UUID.nameUUIDFromBytes(id.toString().getBytes(StandardCharsets.UTF_8));
    }

    public static AttributeModifier create(ResourceLocation id, double amount, AttributeModifier.Operation operation) {
        return new AttributeModifier(uuid(id), id.toString(), amount, operation);
    }

    /** The id {@link #create} was given, or one made of the UUID for a modifier of another mod or of the game. */
    public static ResourceLocation id(AttributeModifier modifier) {
        if (modifier.getId().equals(ATTACK_DAMAGE_UUID)) return ATTACK_DAMAGE;
        if (modifier.getId().equals(ATTACK_SPEED_UUID)) return ATTACK_SPEED;
        ResourceLocation id = ResourceLocation.tryParse(modifier.getName());
        return id != null && uuid(id).equals(modifier.getId()) ? id : new ResourceLocation("minecraft", modifier.getId().toString());
    }

    /** The id for the UUID of an old modifier: the modifier made with it has that very UUID again. */
    public static ResourceLocation id(UUID uuid) {
        if (uuid.equals(ATTACK_DAMAGE_UUID)) return ATTACK_DAMAGE;
        if (uuid.equals(ATTACK_SPEED_UUID)) return ATTACK_SPEED;
        return new ResourceLocation("legacyconnector", OF_UUID + uuid);
    }

    public static AttributeModifier get(AttributeInstance attribute, ResourceLocation id) {
        AttributeModifier made = attribute.getModifier(uuid(id));
        if (made != null) return made;
        for (AttributeModifier m : attribute.getModifiers()) if (id(m).equals(id)) return m;
        return null;
    }

    public static boolean has(AttributeMap attributes, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance instance = attributes.getInstance(attribute.value());
        return instance != null && get(instance, id) != null;
    }

    public static boolean remove(AttributeInstance attribute, ResourceLocation id) {
        AttributeModifier modifier = get(attribute, id);
        if (modifier == null) return false;
        attribute.removeModifier(modifier);
        return true;
    }

    public static void addOrUpdate(AttributeInstance attribute, AttributeModifier modifier) {
        attribute.removeModifier(modifier.getId());
        attribute.addTransientModifier(modifier);
    }
}
