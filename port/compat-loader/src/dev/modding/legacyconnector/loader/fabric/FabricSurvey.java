package dev.modding.legacyconnector.loader.fabric;

import java.util.Map;
import java.util.Set;

/** Only the type the gap report of the other versions names. */
public final class FabricSurvey {
    private FabricSurvey() {
    }

    public record Stubs(Set<String> symbols, Map<String, Set<String>> sites, Set<String> mixinSymbols) {
    }
}
