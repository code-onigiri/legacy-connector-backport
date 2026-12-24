package dev.modding.legacyconnector.loader.host;

/** What to do about a file that is no mod file. */
public enum IncompatibleFileReporting {
    ERROR, WARN_ALWAYS, WARN_ON_KNOWN_INCOMPATIBILITY, IGNORE
}
