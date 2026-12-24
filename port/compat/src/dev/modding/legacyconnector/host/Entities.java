package dev.modding.legacyconnector.host;

import net.minecraft.world.entity.Entity;

public final class Entities {
    private Entities() {
    }

    /** Never shortens a fire that burns longer, like {@code Entity.igniteForTicks} of 1.21.1. */
    public static void ignite(Entity entity, int ticks) {
        if (entity.getRemainingFireTicks() < ticks) entity.setRemainingFireTicks(ticks);
    }

    /** 1.21.1 ends the effect when its tick answers false; 1.20.1 has no answer. */
    public static boolean effectTick(net.minecraft.world.effect.MobEffect effect, net.minecraft.world.entity.LivingEntity entity, int amplifier) {
        effect.applyEffectTick(entity, amplifier);
        return true;
    }

    private record CurveKey(net.minecraft.world.effect.MobEffect effect, java.util.UUID modifier) {}

    private static final java.util.Map<CurveKey, it.unimi.dsi.fastutil.ints.Int2DoubleFunction> CURVES = new java.util.concurrent.ConcurrentHashMap<>();

    /** The amount of an effect's modifier when {@link #effectCurve} set one, else null ({@code EffectCurveMixin}). */
    public static Double curveAmount(net.minecraft.world.effect.MobEffect effect, int amplifier, net.minecraft.world.entity.ai.attributes.AttributeModifier modifier) {
        if (CURVES.isEmpty()) return null;
        var curve = CURVES.get(new CurveKey(effect, modifier.getId()));
        return curve == null ? null : curve.get(amplifier);
    }

    public static net.minecraft.world.effect.MobEffect effectCurve(net.minecraft.world.effect.MobEffect effect,
            net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, net.minecraft.resources.ResourceLocation id,
            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation operation, it.unimi.dsi.fastutil.ints.Int2DoubleFunction curve) {
        var uuid = Modifiers.uuid(id);
        effect.addAttributeModifier(attribute.value(), uuid.toString(), curve.get(0), operation);
        CURVES.put(new CurveKey(effect, uuid), curve);
        return effect;
    }

    public static void effectModifiers(net.minecraft.world.effect.MobEffect effect, int amplifier,
            java.util.function.BiConsumer<net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute>, net.minecraft.world.entity.ai.attributes.AttributeModifier> to) {
        effect.getAttributeModifiers().forEach((attribute, m) -> to.accept(Holders.attribute(attribute),
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(m.getId(), m.getName(), effect.getAttributeModifierValue(amplifier, m), m.getOperation())));
    }
}
