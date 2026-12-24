package dev.modding.legacyconnector.host.advancement;

import com.mojang.serialization.Codec;
import dev.modding.legacyconnector.host.recipe.JsonCodecs;
import java.util.Optional;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Members of 1.21.1's advancements that 1.20.1 does not have. */
public final class Advancements {
    public static final Codec<AdvancementRewards> REWARDS = JsonCodecs.of(json -> AdvancementRewards.deserialize(json.getAsJsonObject()),
            r -> r == AdvancementRewards.EMPTY ? new com.google.gson.JsonObject() : r.serializeToJson());

    private Advancements() {
    }

    public static Optional<ResourceLocation> parent(Advancement a) {
        return Optional.ofNullable(a.getParent()).map(Advancement::getId);
    }

    /** The name in chat; without a display there is none. */
    public static Optional<Component> name(Advancement a) {
        return a.getDisplay() == null ? Optional.empty() : Optional.of(a.getChatComponent());
    }
}
