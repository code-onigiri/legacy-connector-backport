package dev.modding.legacyconnector.host;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.enchantment.Enchantment;

/** Registry holders of the types Minecraft 1.20.1 still passes around as plain objects. */
public final class Holders {
    private Holders() {
    }

    public static Holder<MobEffect> effect(MobEffect effect) {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect);
    }

    public static Holder<Attribute> attribute(Attribute attribute) {
        return BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute);
    }

    public static Holder<Potion> potion(Potion potion) {
        return BuiltInRegistries.POTION.wrapAsHolder(potion);
    }

    public static Holder<Enchantment> enchantment(Enchantment enchantment) {
        return BuiltInRegistries.ENCHANTMENT.wrapAsHolder(enchantment);
    }
}
