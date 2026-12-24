package dev.modding.legacyconnector.host.component;

/** What a map is about to become when it is taken out of the cartography table or the crafting grid. */
public enum MapPostProcessing {
    LOCK, SCALE;

    public int id() {
        return ordinal();
    }
}
