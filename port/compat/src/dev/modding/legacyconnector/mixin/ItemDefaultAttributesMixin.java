package dev.modding.legacyconnector.mixin;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import dev.modding.legacyconnector.host.component.ItemAttributeModifiers;
import dev.modding.legacyconnector.host.component.ItemDefaults;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.21.1 gives an item its attribute modifiers through its properties; 1.20.1 asks the item's class. */
@Mixin(Item.class)
public abstract class ItemDefaultAttributesMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void legacyconnector$made(Item.Properties properties, CallbackInfo ci) {
        ItemDefaults.made((Item) (Object) this, properties);
    }

    @Inject(method = "getDefaultAttributeModifiers", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$ownAttributes(EquipmentSlot slot, CallbackInfoReturnable<Multimap<Attribute, AttributeModifier>> cir) {
        ItemAttributeModifiers own = ItemDefaults.ownAttributes((Item) (Object) this);
        if (own == null) return;
        ImmutableMultimap.Builder<Attribute, AttributeModifier> out = ImmutableMultimap.builder();
        own.forEach(slot, (attribute, modifier) -> out.put(attribute.value(), modifier));
        cir.setReturnValue(out.build());
    }
}
