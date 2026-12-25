package dev.modding.legacyconnector.host;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** The tags that say in 1.21.1 where an enchantment is found; 1.20.1 asks the enchantment. */
public final class EnchantmentTags {
    public static final TagKey<Enchantment> TREASURE = tag("treasure");
    public static final TagKey<Enchantment> IN_ENCHANTING_TABLE = tag("in_enchanting_table");
    public static final TagKey<Enchantment> ON_RANDOM_LOOT = tag("on_random_loot");

    private EnchantmentTags() {
    }

    private static TagKey<Enchantment> tag(String name) {
        return TagKey.create(Registries.ENCHANTMENT, new ResourceLocation(name));
    }

    public static boolean is(Holder<Enchantment> enchantment, TagKey<Enchantment> tag) {
        Enchantment e = enchantment.value();
        return tag == TREASURE ? e.isTreasureOnly() : tag == IN_ENCHANTING_TABLE ? e.isDiscoverable() && !e.isTreasureOnly() : tag == ON_RANDOM_LOOT && e.isDiscoverable();
    }

    /** {@code EnchantmentHelper.enchantItem} with the enchantments of a tag; without one, those of the table. */
    public static ItemStack enchant(RandomSource random, ItemStack stack, int level, Optional<TagKey<Enchantment>> from) {
        return EnchantmentHelper.enchantItem(random, stack, level, from.isPresent() && from.get() == ON_RANDOM_LOOT);
    }
}
