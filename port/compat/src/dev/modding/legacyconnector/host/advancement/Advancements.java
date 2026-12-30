package dev.modding.legacyconnector.host.advancement;

import com.mojang.serialization.Codec;
import dev.modding.legacyconnector.host.recipe.JsonCodecs;
import java.util.List;
import java.util.Optional;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Members of 1.21.1's advancements that 1.20.1 does not have. */
public final class Advancements {
    public static final Codec<AdvancementRewards> REWARDS = JsonCodecs.of(json -> AdvancementRewards.deserialize(json.getAsJsonObject()),
            r -> r == AdvancementRewards.EMPTY ? new com.google.gson.JsonObject() : r.serializeToJson());

    private static final java.util.Map<Object, ResourceLocation> TRIGGERS = java.util.Collections.synchronizedMap(new java.util.IdentityHashMap<>());

    private Advancements() {
    }

    /** The id a trigger is about to be registered with. */
    public static void name(net.minecraft.advancements.CriterionTrigger<?> trigger, ResourceLocation id) {
        TRIGGERS.put(trigger, id);
    }

    static ResourceLocation idOf(net.minecraft.advancements.CriterionTrigger<?> trigger) {
        return TRIGGERS.get(trigger);
    }

    public static Optional<ResourceLocation> parent(Advancement a) {
        return Optional.ofNullable(a.getParent()).map(Advancement::getId);
    }

    /** The name in chat; without a display there is none. */
    public static Optional<Component> name(Advancement a) {
        return a.getDisplay() == null ? Optional.empty() : Optional.of(a.getChatComponent());
    }

    public static AdvancementRewards rewards(int experience, java.util.List<net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable>> loot,
            java.util.List<ResourceLocation> recipes, Optional<net.minecraft.commands.CommandFunction.CacheableFunction> function) {
        return new AdvancementRewards(experience, loot.stream().map(net.minecraft.resources.ResourceKey::location).toArray(ResourceLocation[]::new), recipes.toArray(new ResourceLocation[0]),
                function.orElse(net.minecraft.commands.CommandFunction.CacheableFunction.NONE));
    }

    /** The registry of the triggers: 1.20.1's criteria name their trigger instead. */
    public static final class TriggerNames {
        private TriggerNames() {
        }

        public ResourceLocation getKey(ResourceLocation trigger) {
            return trigger;
        }
    }

    public static final TriggerNames TRIGGER_TYPES = new TriggerNames();

    public static java.time.Instant first(net.minecraft.advancements.AdvancementProgress progress) {
        java.util.Date date = progress.getFirstProgressDate();
        return date == null ? null : date.toInstant();
    }

    public static java.time.Instant obtained(net.minecraft.advancements.CriterionProgress progress) {
        return progress.getObtained() == null ? null : progress.getObtained().toInstant();
    }

    /** "2/3" of an advancement with several requirements, else null. */
    public static net.minecraft.network.chat.Component text(net.minecraft.advancements.AdvancementProgress progress) {
        String text = progress.getProgressText();
        return text == null ? null : net.minecraft.network.chat.Component.literal(text);
    }

    /** An advancement for a packet: the parent is only named there, and the client knows the criteria by name. */
    public static Advancement forClient(ResourceLocation id, ResourceLocation parent, net.minecraft.advancements.DisplayInfo display,
            net.minecraft.advancements.AdvancementRewards rewards, List<List<String>> requirements) {
        var none = net.minecraft.advancements.AdvancementRewards.EMPTY;
        Advancement named = parent == null ? null : new Advancement(parent, null, null, none, java.util.Map.of(), new String[0][], false);
        var criteria = new java.util.LinkedHashMap<String, net.minecraft.advancements.Criterion>();
        for (List<String> group : requirements) for (String name : group) criteria.put(name, new net.minecraft.advancements.Criterion());
        return new Advancement(id, named, display, rewards, criteria, requirements.stream().map(g -> g.toArray(String[]::new)).toArray(String[][]::new), false);
    }
}
