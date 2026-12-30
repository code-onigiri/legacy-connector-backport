package dev.modding.legacyconnector.host;

import java.util.AbstractSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What ends an effect. Forge 1.20.1 keeps a list of items for it, so a cure stands for the item in its name. */
public record EffectCure(String name) {
    public static final EffectCure MILK = new EffectCure("milk");
    public static final EffectCure HONEY = new EffectCure("honey");
    private static final String ITEM = "legacyconnector:item/";

    public static EffectCure get(String name) {
        return new EffectCure(name);
    }

    public ItemStack stack() {
        if (equals(MILK)) return new ItemStack(Items.MILK_BUCKET);
        if (equals(HONEY)) return new ItemStack(Items.HONEY_BOTTLE);
        return name.startsWith(ITEM) ? new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(name.substring(ITEM.length())))) : ItemStack.EMPTY;
    }

    private static EffectCure of(ItemStack stack) {
        return stack.is(Items.MILK_BUCKET) ? MILK : stack.is(Items.HONEY_BOTTLE) ? HONEY : new EffectCure(ITEM + BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    /** A list of items after {@code change} worked on the cures it stands for. */
    public static List<ItemStack> items(List<ItemStack> before, java.util.function.Consumer<Set<EffectCure>> change) {
        Set<EffectCure> cures = new java.util.LinkedHashSet<>();
        for (ItemStack stack : before) cures.add(of(stack));
        change.accept(cures);
        List<ItemStack> out = new java.util.ArrayList<>();
        for (EffectCure cure : cures) if (!cure.stack().isEmpty()) out.add(cure.stack());
        return out;
    }

    /** The cures of an effect; changes go to its list. */
    public static Set<EffectCure> of(MobEffectInstance effect) {
        return new AbstractSet<>() {
            private List<ItemStack> stacks() {
                return effect.getCurativeItems();
            }

            @Override
            public Iterator<EffectCure> iterator() {
                return stacks().stream().map(EffectCure::of).iterator();
            }

            @Override
            public int size() {
                return stacks().size();
            }

            @Override
            public boolean add(EffectCure cure) {
                if (contains(cure) || cure.stack().isEmpty()) return false;
                List<ItemStack> next = new java.util.ArrayList<>(stacks());
                next.add(cure.stack());
                effect.setCurativeItems(next);
                return true;
            }

            @Override
            public boolean remove(Object cure) {
                List<ItemStack> next = new java.util.ArrayList<>(stacks());
                if (!next.removeIf(s -> of(s).equals(cure))) return false;
                effect.setCurativeItems(next);
                return true;
            }
        };
    }
}
