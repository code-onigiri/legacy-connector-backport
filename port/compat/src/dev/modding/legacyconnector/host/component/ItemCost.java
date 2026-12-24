package dev.modding.legacyconnector.host.component;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ItemLike;

/** What a trade takes; a stack in 1.20.1. */
public record ItemCost(Holder<Item> item, int count, DataComponentPredicate components, ItemStack itemStack) {
    public ItemCost(ItemLike item) {
        this(item, 1);
    }

    @SuppressWarnings("deprecation")
    public ItemCost(ItemLike item, int count) {
        this(item.asItem().builtInRegistryHolder(), count, DataComponentPredicate.EMPTY);
    }

    public ItemCost(Holder<Item> item, int count, DataComponentPredicate components) {
        this(item, count, components, Components.of(item, count, components.asPatch()));
    }

    public static ItemCost of(ItemStack stack) {
        return new ItemCost(stack.getItemHolder(), stack.getCount(), DataComponentPredicate.allOf(PatchedDataComponentMap.fromPatch(DataComponentMap.EMPTY, Components.changes(stack))), stack);
    }

    public static MerchantOffer offer(ItemCost a, Optional<ItemCost> b, ItemStack result, int uses, int maxUses, int xp, float priceMultiplier) {
        return new MerchantOffer(a.itemStack.copy(), b.map(c -> c.itemStack.copy()).orElse(ItemStack.EMPTY), result, uses, maxUses, xp, priceMultiplier);
    }

    public boolean test(ItemStack stack) {
        return stack.is(item) && components.test(stack);
    }
}
