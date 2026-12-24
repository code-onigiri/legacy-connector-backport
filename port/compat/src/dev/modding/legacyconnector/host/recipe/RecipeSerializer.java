package dev.modding.legacyconnector.host.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import dev.modding.legacyconnector.host.Codecs;
import dev.modding.legacyconnector.host.Registries;
import dev.modding.legacyconnector.host.network.RegistryFriendlyByteBuf;
import dev.modding.legacyconnector.host.network.StreamCodec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;

/** A serializer that is written with codecs, as in 1.21.1. */
public interface RecipeSerializer<T extends Recipe<?>> extends net.minecraft.world.item.crafting.RecipeSerializer<T> {
    MapCodec<T> codec();

    StreamCodec<RegistryFriendlyByteBuf, T> streamCodec();

    @Override
    default T fromJson(ResourceLocation id, JsonObject json) {
        return RecipeIds.reading(id, () -> Codecs.getOrThrow(codec().codec().parse(RegistryOps.create(JsonOps.INSTANCE, Registries.current()), json), JsonParseException::new));
    }

    @Override
    default T fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
        return RecipeIds.reading(id, () -> streamCodec().decode(RegistryFriendlyByteBuf.of(buf)));
    }

    @Override
    default void toNetwork(FriendlyByteBuf buf, T recipe) {
        streamCodec().encode(RegistryFriendlyByteBuf.of(buf), recipe);
    }
}
