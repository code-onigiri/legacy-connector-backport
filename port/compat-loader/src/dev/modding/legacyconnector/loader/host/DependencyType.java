package dev.modding.legacyconnector.loader.host;

import net.minecraftforge.forgespi.language.IModInfo;

/** 1.20.1 has no incompatible or discouraged rules. */
public enum DependencyType {
    REQUIRED, OPTIONAL, INCOMPATIBLE, DISCOURAGED;

    public static DependencyType of(IModInfo.ModVersion dependency) {
        return dependency.isMandatory() ? REQUIRED : OPTIONAL;
    }
}
