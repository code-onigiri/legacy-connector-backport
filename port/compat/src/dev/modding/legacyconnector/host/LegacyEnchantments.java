package dev.modding.legacyconnector.host;

import dev.modding.legacyconnector.core.registry.LegacyRegistrar;
import dev.modding.legacyconnector.v1_12_2.bridge.CoremodSitesGame1122;
import dev.modding.legacyconnector.v1_12_2.bridge.Enchantments1122;
import dev.modding.legacyconnector.v1_12_2.bridge.Registries1122;
import dev.modding.legacyconnector.v1_12_2.bridge.Stacks1122;
import dev.modding.legacyconnector.v1_7_10.bridge.Enchantments1710;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import org.slf4j.LoggerFactory;

/**
 * The enchantments of legacy mods. 1.21.1 reads enchantments from data files, which the layer writes; in 1.20.1 they are objects of a registry
 * that is frozen after the mods are loaded, so they are registered at the end of the legacy mods' loading, under the ids the files would have.
 */
public final class LegacyEnchantments {
    private LegacyEnchantments() {
    }

    public static void register1122() {
        int before = BuiltInRegistries.ENCHANTMENT.size();
        for (var old : Registries1122.ENCHANTMENTS.getValues()) {
            var name = old == null ? null : old.getRegistryName();
            if (name == null || "minecraft".equals(name.getNamespace())) continue;
            register(Enchantments1122.modernId(name), () -> new Of1122(old));
        }
        report("1.12.2", before);
    }

    public static void register1710() {
        int before = BuiltInRegistries.ENCHANTMENT.size();
        for (var old : legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment.enchantmentsList) {
            ResourceLocation id = Enchantments1710.modernId(old);
            register(id, () -> new Of1710(old));
        }
        report("1.4.7-1.7.10", before);
    }

    private static void report(String versions, int before) {
        int added = BuiltInRegistries.ENCHANTMENT.size() - before;
        if (added > 0) LoggerFactory.getLogger("LegacyConnector/Enchantments").info("{}: registered {} mod enchantment(s)", versions, added);
    }

    private static void register(ResourceLocation id, Supplier<Enchantment> enchantment) {
        if (id == null || BuiltInRegistries.ENCHANTMENT.containsKey(id)) return;
        try {
            LegacyRegistrar.register(BuiltInRegistries.ENCHANTMENT, id, enchantment.get());
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("LegacyConnector/Enchantments").warn("Could not register the enchantment {}: {}", id, e.toString());
        }
    }

    /** What a method of the mod answers, or the game's own answer when it throws. */
    private static <T> T ask(Supplier<T> legacy, T otherwise) {
        try {
            T answer = legacy.get();
            return answer == null ? otherwise : answer;
        } catch (RuntimeException | LinkageError e) {
            return otherwise;
        }
    }

    private static Enchantment.Rarity rarity(int weight) {
        return weight >= 10 ? Enchantment.Rarity.COMMON : weight >= 5 ? Enchantment.Rarity.UNCOMMON
                : weight >= 2 ? Enchantment.Rarity.RARE : Enchantment.Rarity.VERY_RARE;
    }

    private static final class Of1122 extends Enchantment {
        private final legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment old;

        Of1122(legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment old) {
            super(old.getRarity() == null ? Rarity.VERY_RARE : Rarity.valueOf(old.getRarity().name()), EnchantmentCategory.BREAKABLE, slots(old));
            this.old = old;
        }

        private static EquipmentSlot[] slots(legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment old) {
            var slots = old.mcc$slots();
            if (slots == null) return EquipmentSlot.values();
            var out = java.util.Arrays.stream(slots).filter(java.util.Objects::nonNull).map(s -> EquipmentSlot.valueOf(s.name())).toArray(EquipmentSlot[]::new);
            return out.length == 0 ? EquipmentSlot.values() : out;
        }

        @Override
        public String getDescriptionId() {
            return ask(old::getName, super.getDescriptionId());
        }

        @Override
        public int getMinLevel() {
            return ask(old::getMinLevel, 1);
        }

        @Override
        public int getMaxLevel() {
            return ask(old::getMaxLevel, 1);
        }

        @Override
        public int getMinCost(int level) {
            return ask(() -> old.getMinEnchantability(level), super.getMinCost(level));
        }

        @Override
        public int getMaxCost(int level) {
            return ask(() -> old.getMaxEnchantability(level), super.getMaxCost(level));
        }

        @Override
        public boolean isTreasureOnly() {
            return ask(old::isTreasureEnchantment, false);
        }

        @Override
        public boolean isCurse() {
            return ask(old::isCurse, false);
        }

        @Override
        public boolean isAllowedOnBooks() {
            return ask(old::isAllowedOnBooks, true);
        }

        @Override
        public boolean isTradeable() {
            return isAllowedOnBooks();
        }

        @Override
        public boolean canEnchant(ItemStack stack) {
            return ask(() -> old.canApply(Stacks1122.view(stack)), false);
        }

        @Override
        public boolean canApplyAtEnchantingTable(ItemStack stack) {
            return canEnchant(stack) && ask(() -> old.canApplyAtEnchantingTable(Stacks1122.view(stack)), false);
        }

        @Override
        protected boolean checkCompatibility(Enchantment other) {
            var legacy = CoremodSitesGame1122.legacyEnchantment(Holders.enchantment(other));
            return legacy == null ? super.checkCompatibility(other) : ask(() -> old.isCompatibleWith(legacy), super.checkCompatibility(other));
        }
    }

    private static final class Of1710 extends Enchantment {
        private final legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment old;

        Of1710(legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment old) {
            super(rarity(ask(old::getWeight, 1)), EnchantmentCategory.BREAKABLE, EquipmentSlot.values());
            this.old = old;
        }

        @Override
        public String getDescriptionId() {
            return ask(old::getName, super.getDescriptionId());
        }

        @Override
        public int getMinLevel() {
            return ask(old::getMinLevel, 1);
        }

        @Override
        public int getMaxLevel() {
            return ask(old::getMaxLevel, 1);
        }

        @Override
        public int getMinCost(int level) {
            return ask(() -> old.getMinEnchantability(level), super.getMinCost(level));
        }

        @Override
        public int getMaxCost(int level) {
            return ask(() -> old.getMaxEnchantability(level), super.getMaxCost(level));
        }

        @Override
        public boolean isAllowedOnBooks() {
            return ask(old::isAllowedOnBooks, true);
        }

        @Override
        public boolean isTradeable() {
            return isAllowedOnBooks();
        }

        @Override
        public boolean canEnchant(ItemStack stack) {
            return ask(() -> old.canApply(legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(stack)), false);
        }

        @Override
        public boolean canApplyAtEnchantingTable(ItemStack stack) {
            return canEnchant(stack) && ask(() -> old.canApplyAtEnchantingTable(legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(stack)), false);
        }

        @Override
        protected boolean checkCompatibility(Enchantment other) {
            var legacy = legacy(BuiltInRegistries.ENCHANTMENT.getKey(other));
            return legacy == null ? super.checkCompatibility(other) : ask(() -> old.canApplyTogether(legacy), super.checkCompatibility(other));
        }

        /** The numbers of 1.7.10 by the names of today. */
        private static final java.util.Map<String, Integer> NUMBERS = java.util.Map.ofEntries(
            java.util.Map.entry("protection", 0), java.util.Map.entry("fire_protection", 1), java.util.Map.entry("feather_falling", 2), java.util.Map.entry("blast_protection", 3),
            java.util.Map.entry("projectile_protection", 4), java.util.Map.entry("respiration", 5), java.util.Map.entry("aqua_affinity", 6), java.util.Map.entry("thorns", 7),
            java.util.Map.entry("sharpness", 16), java.util.Map.entry("smite", 17), java.util.Map.entry("bane_of_arthropods", 18), java.util.Map.entry("knockback", 19),
            java.util.Map.entry("fire_aspect", 20), java.util.Map.entry("looting", 21), java.util.Map.entry("efficiency", 32), java.util.Map.entry("silk_touch", 33),
            java.util.Map.entry("unbreaking", 34), java.util.Map.entry("fortune", 35), java.util.Map.entry("power", 48), java.util.Map.entry("punch", 49), java.util.Map.entry("flame", 50),
            java.util.Map.entry("infinity", 51), java.util.Map.entry("luck_of_the_sea", 61), java.util.Map.entry("lure", 62));

        private static legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment legacy(ResourceLocation id) {
            if (id == null) return null;
            Integer number = "minecraft".equals(id.getNamespace()) ? NUMBERS.get(id.getPath()) : (Integer) Enchantments1710.legacyId(id);
            var all = legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment.enchantmentsList;
            return number == null || number < 0 || number >= all.length ? null : all[number];
        }
    }
}
