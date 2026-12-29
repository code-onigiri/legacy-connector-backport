package dev.modding.legacyconnector.loader.fabric;

/** The folders below {@code mods/} the original has for Fabric mods, which are not mod folders here either. */
public enum FabricSource {
    MC_1_20_1("1.20.1"), MC_1_19_2("1.19.2"), MC_1_18_2("1.18.2"), MC_1_16_5("1.16.5");

    public final String folder;

    FabricSource(String mc) {
        folder = "fabric-" + mc;
    }
}
