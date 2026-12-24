package dev.modding.legacyconnector.host.event;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * NeoForge's container of a hit, as far as the armor stage: a listener of {@link LivingHurtEvent} adds how the armor's share changes, and
 * {@code ArmorReductionMixin} asks it when the game computes that share, right after the event.
 */
public final class DamageContainer {
    public enum Reduction { ARMOR }

    @FunctionalInterface
    public interface IReductionFunction {
        float modify(DamageContainer container, float reduction);
    }

    private static final ThreadLocal<DamageContainer> PENDING = new ThreadLocal<>();

    private final LivingHurtEvent event;
    private final List<IReductionFunction> armor = new ArrayList<>();
    private float damage;

    private DamageContainer(LivingHurtEvent event) {
        this.event = event;
        this.damage = event.getAmount();
    }

    public static DamageContainer of(LivingHurtEvent event) {
        DamageContainer container = PENDING.get();
        if (container == null || container.event != event) PENDING.set(container = new DamageContainer(event));
        return container;
    }

    /** What is left of {@code damage} after the armor stage, {@code left} being the game's own answer. */
    public static float afterArmor(LivingEntity entity, DamageSource source, float damage, float left) {
        DamageContainer container = PENDING.get();
        if (container == null) return left;
        PENDING.remove();
        if (container.event.getEntity() != entity || container.event.getSource() != source || container.event.isCanceled()) return left;
        container.damage = damage;
        float reduction = damage - left;
        for (IReductionFunction f : container.armor) reduction = f.modify(container, reduction);
        return container.damage - Math.max(0.0F, reduction);
    }

    public void addModifier(Reduction type, IReductionFunction function) {
        armor.add(function);
    }

    public DamageSource getSource() {
        return event.getSource();
    }

    public float getNewDamage() {
        return damage;
    }

    public void setNewDamage(float damage) {
        this.damage = damage;
    }
}
