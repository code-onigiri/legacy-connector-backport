package dev.modding.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class LegacyProgramShaderTest {
    @Test
    void theDescriptionHasTheAttributesThatMakeTheGameBindTheirLocations() {
        var json = JsonParser.parseString(LegacyProgramShader.json("lcprog1_1", "[]", "")).getAsJsonObject();
        assertTrue(json.has("attributes") && json.get("attributes").isJsonArray());
    }

    @Test
    void onlyALightOfTheModReplacesTheGamesLights() {
        LegacyFixedState state = new LegacyFixedState();
        state.material(LegacyFixedState.GL_DIFFUSE, new float[] {1, 1, 1, 1});
        assertFalse(state.lightsSet());
        state.light(LegacyFixedState.GL_LIGHT0, LegacyFixedState.GL_POSITION, new float[] {0, 1, 0, 0}, null);
        assertTrue(state.lightsSet());
        state.reset();
        assertFalse(state.lightsSet());
    }
}
