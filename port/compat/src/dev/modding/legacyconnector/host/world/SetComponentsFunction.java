package dev.modding.legacyconnector.host.world;

import dev.modding.legacyconnector.host.component.Components;
import dev.modding.legacyconnector.host.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Gives what an entry drops a component. For entries that are added in code; it is not written to a file. */
public final class SetComponentsFunction<T> extends LootItemConditionalFunction {
    private final DataComponentType<T> type;
    private final T value;

    private SetComponentsFunction(LootItemCondition[] conditions, DataComponentType<T> type, T value) {
        super(conditions);
        this.type = type;
        this.value = value;
    }

    public static <T> LootItemConditionalFunction.Builder<?> setComponent(DataComponentType<T> type, T value) {
        return simpleBuilder(conditions -> new SetComponentsFunction<>(conditions, type, value));
    }

    @Override
    public LootItemFunctionType getType() {
        return LootItemFunctions.SET_NBT;
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        Components.set(stack, type, value);
        return stack;
    }
}
