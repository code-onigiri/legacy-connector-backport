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

    /** What the enchantments of both sides do after a melee hit; 1.20.1 has a method for each side. */
    public static void postAttack(Entity target, net.minecraft.world.damagesource.DamageSource source) {
        if (!(source.getEntity() instanceof net.minecraft.world.entity.LivingEntity attacker)) return;
        if (target instanceof net.minecraft.world.entity.LivingEntity living) net.minecraft.world.item.enchantment.EnchantmentHelper.doPostHurtEffects(living, attacker);
        net.minecraft.world.item.enchantment.EnchantmentHelper.doPostDamageEffects(attacker, target);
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

    /** The armour of an animal: 1.20.1 knows it of horses only. */
    public static net.minecraft.world.item.ItemStack bodyArmor(net.minecraft.world.entity.Mob mob) {
        return mob instanceof net.minecraft.world.entity.animal.horse.Horse horse ? horse.getArmor() : mob.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
    }

    public static void bodyArmor(net.minecraft.world.entity.Mob mob, net.minecraft.world.item.ItemStack armor) {
        if (mob instanceof net.minecraft.world.entity.animal.horse.Horse horse) horse.getSlot(401).set(armor);
        else mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, armor);
    }

    /** The players that are sent the entity. */
    public static java.util.List<net.minecraft.server.level.ServerPlayer> watching(net.minecraft.server.level.ChunkMap chunks, Entity entity) {
        var tracked = chunks.entityMap.get(entity.getId());
        return tracked == null ? java.util.List.of() : tracked.seenBy.stream().map(net.minecraft.server.network.ServerPlayerConnection::getPlayer).toList();
    }

    /** 1.21.1 hands the data itself, 1.20.1 the tag of the item that holds it. */
    public static void customData(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, Entity entity,
            dev.modding.legacyconnector.host.component.CustomData data) {
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.put("EntityTag", data.copyTag());
        net.minecraft.world.entity.EntityType.updateCustomEntityTag(level, player, entity, tag);
    }

    public static void accelerate(net.minecraft.world.entity.projectile.AbstractHurtingProjectile projectile, double x, double y, double z) {
        projectile.xPower = x;
        projectile.yPower = y;
        projectile.zPower = z;
    }

    /** {@code Leashable.readLeashData}: the saved lead as 1.20.1 writes it, or null. The newer form has a knot's place as three numbers. */
    public static net.minecraft.nbt.CompoundTag readLeash(net.minecraft.nbt.CompoundTag entity) {
        var tag = entity.contains("leash") ? entity.get("leash") : entity.get("Leash");
        if (tag instanceof net.minecraft.nbt.CompoundTag holder && !holder.isEmpty()) return holder.copy();
        if (!(tag instanceof net.minecraft.nbt.IntArrayTag at) || at.size() != 3) return null;
        var knot = new net.minecraft.nbt.CompoundTag();
        knot.putInt("X", at.get(0).getAsInt());
        knot.putInt("Y", at.get(1).getAsInt());
        knot.putInt("Z", at.get(2).getAsInt());
        return knot;
    }

    /** The holder is looked for in the mob's next ticks, as after loading. */
    public static void setLeash(net.minecraft.world.entity.Mob mob, net.minecraft.nbt.CompoundTag lead) {
        mob.leashHolder = null;
        mob.leashInfoTag = lead;
    }

    /** Not null when the mob is on a lead, also when the holder is still to be found. */
    public static Object leash(net.minecraft.world.entity.Mob mob) {
        return mob.leashHolder != null ? mob.leashHolder : mob.leashInfoTag;
    }

    /** {@code Mob.tickLeash} without what the game's own creatures do at the end of a lead. */
    public static void tickLeash(net.minecraft.world.entity.Mob mob) {
        if (mob.leashInfoTag != null) mob.restoreLeashFromSave();
        if (mob.leashHolder != null && (!mob.isAlive() || !mob.leashHolder.isAlive())) mob.dropLeash(true, true);
    }
}
