package dev.modding.legacyconnector.host;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

public final class Items {
    private Items() {
    }

    /** The type of an item 1.20.1 does not have, for the questions whether something is one. */
    public abstract static class Mace extends net.minecraft.world.item.Item {
        private Mace() {
            super(new Properties());
        }
    }

    public static void hurtAndBreak(ItemStack stack, int amount, LivingEntity entity, EquipmentSlot slot) {
        stack.hurtAndBreak(amount, entity, e -> e.broadcastBreakEvent(slot));
    }

    /** The saturation the food restores: 1.20.1 stores the modifier, 1.21.1 the product. */
    public static float saturation(FoodProperties food) {
        return food.getNutrition() * food.getSaturationModifier() * 2;
    }

    /** For a setter 1.20.1 does not have: the object it was called on. */
    public static <T> T same(T object) {
        return object;
    }

    public static EquipmentSlot slot(net.minecraft.world.InteractionHand hand) {
        return hand == net.minecraft.world.InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
    }

    /** What the attacker hits with; null when nobody does. */
    public static ItemStack weapon(net.minecraft.world.damagesource.DamageSource source) {
        return source.getDirectEntity() instanceof LivingEntity attacker ? attacker.getMainHandItem() : null;
    }

    /** The number of a disc in the level event that plays it, or -1. */
    public static int disc(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.RecordItem ? net.minecraft.world.item.Item.getId(stack.getItem()) : -1;
    }

    /** Changes the item of a stack in place. Forge reads the delegate, not the field of the game, which has to stay private for a coremod of Forge. */
    public static void setItem(Object stack, net.minecraft.world.item.Item item) {
        var access = (dev.modding.legacyconnector.mixin.ItemStackItemAccess) stack;
        access.legacyconnector$setItem(item);
        access.legacyconnector$setDelegate(net.minecraftforge.registries.ForgeRegistries.ITEMS.getDelegateOrThrow(item));
    }

    /** After {@link #setItem}: the data that differs from the new item's own. */
    public static void setComponents(Object stack, dev.modding.legacyconnector.host.component.PatchedDataComponentMap components) {
        dev.modding.legacyconnector.host.component.Components.replace((ItemStack) stack, components.asPatch());
    }

    /** An empty stack is an empty tag, not one that names air. */
    public static net.minecraft.nbt.CompoundTag saveOptional(net.minecraft.world.item.ItemStack stack) {
        return stack.isEmpty() ? new net.minecraft.nbt.CompoundTag() : stack.save(new net.minecraft.nbt.CompoundTag());
    }
}
