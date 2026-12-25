package dev.modding.legacyconnector.host.advancement;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.resources.ResourceLocation;

/** A trigger that reads its criteria with a codec; it has the id it is registered with. */
public interface CriterionTrigger<T extends net.minecraft.advancements.CriterionTriggerInstance> extends net.minecraft.advancements.CriterionTrigger<T> {
    Codec<T> codec();

    @Override
    default ResourceLocation getId() {
        return Advancements.idOf(this);
    }

    @Override
    default T createInstance(JsonObject json, DeserializationContext context) {
        return codec().parse(JsonOps.INSTANCE, json).getOrThrow(false, error -> { });
    }
}
