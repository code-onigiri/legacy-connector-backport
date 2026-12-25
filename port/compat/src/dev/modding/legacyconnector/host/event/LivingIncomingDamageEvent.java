package dev.modding.legacyconnector.host.event;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * NeoForge's event of a hit that is about to count, before shield, hurt cooldown and armor; {@code IncomingDamageMixin} posts it. Forge has one
 * event before it ({@code LivingAttackEvent}, whose amount is fixed) and one after the cooldown ({@code LivingHurtEvent}).
 */
@Cancelable
public class LivingIncomingDamageEvent extends LivingEvent {
    private final DamageContainer container;

    public LivingIncomingDamageEvent(LivingEntity entity, DamageContainer container) {
        super(entity);
        this.container = container;
    }

    public DamageContainer getContainer() {
        return container;
    }

    public DamageSource getSource() {
        return container.getSource();
    }

    public float getAmount() {
        return container.getNewDamage();
    }

    public float getOriginalAmount() {
        return container.getOriginalDamage();
    }

    public void setAmount(float amount) {
        container.setNewDamage(amount);
    }

    public void addReductionModifier(DamageContainer.Reduction type, DamageContainer.IReductionFunction function) {
        container.addModifier(type, function);
    }

    public void setInvulnerabilityTicks(int ticks) {
        container.setPostAttackInvulnerabilityTicks(ticks);
    }
}
