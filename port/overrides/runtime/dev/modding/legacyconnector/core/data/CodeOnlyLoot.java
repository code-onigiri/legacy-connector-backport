package dev.modding.legacyconnector.core.data;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.world.level.storage.loot.Serializer;

/**
 * Loot parts an old mod made in code: they run the mod's own classes and stand in no file. A part that answered one of the game's types instead was cast to that
 * type's class by whoever wrote a table out (a data dump, a loot viewer).
 */
public final class CodeOnlyLoot {
    private CodeOnlyLoot() {}

    /** The serializer for the type of such a part: writing or reading it is an error that says {@code what} it is. */
    public static <T> Serializer<T> codec(String what) {
        return new Serializer<>() {
            @Override
            public void serialize(JsonObject json, T value, JsonSerializationContext context) {
                throw new UnsupportedOperationException(what);
            }

            @Override
            public T deserialize(JsonObject json, JsonDeserializationContext context) {
                throw new UnsupportedOperationException(what);
            }
        };
    }
}
