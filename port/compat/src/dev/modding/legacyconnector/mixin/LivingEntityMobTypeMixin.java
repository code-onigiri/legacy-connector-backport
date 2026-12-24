package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The kinds of mob are entity type tags in 1.21.1, and the layer tags the mobs of legacy mods. 1.20.1 asks the entity, whose own answer is "none".
 * Smite, the healing potions and breathing under water go by it.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMobTypeMixin {
    @Unique
    private static final TagKey<EntityType<?>> legacyconnector$UNDEAD = legacyconnector$tag("undead");
    @Unique
    private static final TagKey<EntityType<?>> legacyconnector$ARTHROPOD = legacyconnector$tag("arthropod");
    @Unique
    private static final TagKey<EntityType<?>> legacyconnector$ILLAGER = legacyconnector$tag("illager");
    @Unique
    private static final TagKey<EntityType<?>> legacyconnector$AQUATIC = legacyconnector$tag("aquatic");
    @Unique
    private static final TagKey<EntityType<?>> legacyconnector$BREATHES = legacyconnector$tag("can_breathe_under_water");

    @Unique
    private static TagKey<EntityType<?>> legacyconnector$tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(name));
    }

    @ModifyReturnValue(method = "getMobType", at = @At("RETURN"))
    private MobType legacyconnector$taggedType(MobType type) {
        if (type != MobType.UNDEFINED) return type;
        EntityType<?> entity = ((LivingEntity) (Object) this).getType();
        if (entity.is(legacyconnector$UNDEAD)) return MobType.UNDEAD;
        if (entity.is(legacyconnector$ARTHROPOD)) return MobType.ARTHROPOD;
        if (entity.is(legacyconnector$ILLAGER)) return MobType.ILLAGER;
        return entity.is(legacyconnector$AQUATIC) ? MobType.WATER : type;
    }

    @ModifyReturnValue(method = "canBreatheUnderwater", at = @At("RETURN"))
    private boolean legacyconnector$taggedBreathing(boolean breathes) {
        return breathes || ((LivingEntity) (Object) this).getType().is(legacyconnector$BREATHES);
    }
}
