package dev.modding.legacyconnector.host.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class DataFilesTest {
    private static final String EITHER = "{'type':'forge:compound','children':[{'item':'a:x'},{'type':'forge:compound','children':[{'item':'a:y'},{'item':'a:z'}]}]}";

    @Test
    void alternativesOfAShapelessIngredientStayOneIngredient() {
        assertEquals(json("{'type':'minecraft:crafting_shapeless','ingredients':[{'item':'a:b'},[{'item':'a:x'},{'item':'a:y'},{'item':'a:z'}]]}"),
                converted("{'type':'minecraft:crafting_shapeless','ingredients':[{'item':'a:b'}," + EITHER + "]}"));
    }

    @Test
    void alternativesOfAShapedKeyAreOneArray() {
        assertEquals(json("{'type':'minecraft:crafting_shaped','key':{'#':[{'item':'a:x'},{'item':'a:y'},{'item':'a:z'}]}}"),
                converted("{'type':'minecraft:crafting_shaped','key':{'#':" + EITHER + "}}"));
    }

    private static JsonObject converted(String recipe) {
        JsonObject o = json(recipe);
        DataFiles.recipe(o);
        return o;
    }

    private static JsonObject json(String text) {
        return JsonParser.parseString(text.replace('\'', '"')).getAsJsonObject();
    }
}
