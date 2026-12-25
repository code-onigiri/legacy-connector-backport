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

    /** An attribute 1.20.1 does not have: no entity has it either. */
    public static Holder<Attribute> absent(String name) {
        return Holder.direct(new net.minecraft.world.entity.ai.attributes.RangedAttribute("attribute.name." + name, 0, -1024, 1024));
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

    /** The id as text, as Holder#getRegisteredName of 1.21.1 gives it. */
    public static String name(Holder<?> holder) {
        return holder.unwrapKey().map(k -> k.location().toString()).orElse("[unregistered]");
    }
}
