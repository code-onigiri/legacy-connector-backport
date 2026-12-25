package dev.modding.legacyconnector.host.advancement;

import com.google.gson.JsonObject;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.resources.ResourceLocation;

/** A criterion that does not know its trigger. The game asks for these two only while it writes advancements into files. */
public interface CriterionTriggerInstance extends net.minecraft.advancements.CriterionTriggerInstance {
    @Override
    default ResourceLocation getCriterion() {
        throw new UnsupportedOperationException();
    }

    @Override
    default JsonObject serializeToJson(SerializationContext context) {
        throw new UnsupportedOperationException();
    }
}
