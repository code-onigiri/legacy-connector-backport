package dev.modding.legacyconnector.host.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.MapCodec;
import dev.modding.legacyconnector.host.Registries;
import dev.modding.legacyconnector.host.network.RegistryFriendlyByteBuf;
import dev.modding.legacyconnector.host.network.StreamCodec;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;

/** The codecs of any recipe serializer: its own, or some around the methods for JSON and network buffers of a 1.20.1 one. */
public final class Serializers {
    private Serializers() {
    }

    public static <T extends Recipe<?>> MapCodec<T> codec(RecipeSerializer<T> serializer) {
        if (serializer instanceof dev.modding.legacyconnector.host.recipe.RecipeSerializer<T> own) return own.codec();
        return JsonCodecs.map(json -> serializer.fromJson(RecipeIds.current(), json), Serializers::write);
    }

    public static <T extends Recipe<?>> StreamCodec<RegistryFriendlyByteBuf, T> streamCodec(RecipeSerializer<T> serializer) {
        if (serializer instanceof dev.modding.legacyconnector.host.recipe.RecipeSerializer<T> own) return own.streamCodec();
        return StreamCodec.of(serializer::toNetwork, in -> serializer.fromNetwork(RecipeIds.current(), in));
    }

    /** 1.20.1 recipes cannot write themselves as JSON; these are the kinds the layer makes. */
    private static JsonObject write(Recipe<?> recipe) {
        JsonObject json = new JsonObject();
        if (!recipe.getGroup().isEmpty()) json.addProperty("group", recipe.getGroup());
        var result = recipe.getResultItem(Registries.current());
        if (recipe instanceof net.minecraft.world.item.crafting.ShapedRecipe shaped) {
            json.addProperty("category", shaped.category().getSerializedName());
            ShapedRecipePattern.of(shaped).toJson().entrySet().forEach(e -> json.add(e.getKey(), e.getValue()));
            if (!shaped.showNotification()) json.addProperty("show_notification", false);
        } else if (recipe instanceof net.minecraft.world.item.crafting.ShapelessRecipe shapeless) {
            json.addProperty("category", shapeless.category().getSerializedName());
            JsonArray list = new JsonArray();
            for (Ingredient i : shapeless.getIngredients()) list.add(i.toJson());
            json.add("ingredients", list);
        } else if (recipe instanceof AbstractCookingRecipe cooking) {
            json.addProperty("category", cooking.category().getSerializedName());
            json.add("ingredient", cooking.getIngredients().get(0).toJson());
            json.addProperty("experience", cooking.getExperience());
            json.addProperty("cookingtime", cooking.getCookingTime());
        } else {
            throw new JsonSyntaxException("A " + recipe.getClass().getName() + " cannot be written as JSON in 1.20.1");
        }
        json.add("result", StackCodecs.write(result));
        return json;
    }
}
