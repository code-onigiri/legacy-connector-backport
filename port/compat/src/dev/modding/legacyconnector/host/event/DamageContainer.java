package dev.modding.legacyconnector.host.event;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.MinecraftForge;

/**
 * NeoForge's container of a hit, as far as the armor stage: {@code IncomingDamageMixin} makes one for every {@code LivingEntity.hurt}, a listener
 * of {@link LivingIncomingDamageEvent} adds how the armor's share changes, and {@code ArmorReductionMixin} asks it when the game computes that share.
 */
public final class DamageContainer {
    public enum Reduction { ARMOR }

    @FunctionalInterface
    public interface IReductionFunction {
        float modify(DamageContainer container, float reduction);
    }

    /** In the place of {@code LivingEntity.damageContainers}: 1.20.1 reads the amount from the argument, so nothing but the callers looks at it. */
    public static final Stack<DamageContainer> STACK = new Stack<>();

    /** Of the hit the thread is in. */
    private static final ThreadLocal<DamageContainer> CURRENT = new ThreadLocal<>();

    /** Null of a container that is not from {@code hurt}. */
    private final LivingEntity entity;
    private final DamageSource source;
    private final float originalDamage;
    private final List<IReductionFunction> armor = new ArrayList<>();
    private float damage;
    private int invulnerabilityTicks = 20;

    public DamageContainer(DamageSource source, float damage) {
        this(null, source, damage);
    }

    private DamageContainer(LivingEntity entity, DamageSource source, float damage) {
        this.entity = entity;
        this.source = source;
        this.originalDamage = damage;
        this.damage = damage;
    }

    /** Start of {@code hurt}: the hit it is part of, for {@link #leave}. */
    public static DamageContainer enter() {
        DamageContainer outer = CURRENT.get();
        CURRENT.remove();
        return outer;
    }

    public static void leave(DamageContainer outer) {
        if (outer == null) CURRENT.remove();
        else CURRENT.set(outer);
    }

    /** Posts the event of the hit; null when a listener cancelled it. */
    public static DamageContainer incoming(LivingEntity entity, DamageSource source, float damage) {
        DamageContainer container = new DamageContainer(entity, source, damage);
        if (MinecraftForge.EVENT_BUS.post(new LivingIncomingDamageEvent(entity, container))) return null;
        CURRENT.set(container);
        return container;
    }

    /** The hurt cooldown the hit starts. */
    public static int invulnerability(LivingEntity entity, int ticks) {
        DamageContainer container = CURRENT.get();
        return container != null && container.entity == entity ? container.invulnerabilityTicks : ticks;
    }

    /** What is left of {@code damage} after the armor stage, {@code left} being the game's own answer. */
    public static float afterArmor(LivingEntity entity, DamageSource source, float damage, float left) {
        DamageContainer container = CURRENT.get();
        if (container == null || container.entity != entity || container.source != source || container.armor.isEmpty()) return left;
        container.damage = damage;
        float reduction = damage - left;
        for (IReductionFunction f : container.armor) reduction = f.modify(container, reduction);
        return container.damage - Math.max(0.0F, reduction);
    }

    public void addModifier(Reduction type, IReductionFunction function) {
        armor.add(function);
    }

    public DamageSource getSource() {
        return source;
    }

    public int getPostAttackInvulnerabilityTicks() {
        return invulnerabilityTicks;
    }

    public void setPostAttackInvulnerabilityTicks(int ticks) {
        invulnerabilityTicks = ticks;
    }

    public float getOriginalDamage() {
        return originalDamage;
    }

    public float getNewDamage() {
        return damage;
    }

    public void setNewDamage(float damage) {
        this.damage = damage;
    }
}
