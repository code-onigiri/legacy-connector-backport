package dev.modding.legacyconnector.loader.host;

/** 1.20.1 asks the locators in the order of its service files, whatever their priority. */
public interface IOrderedProvider {
    int HIGHEST_SYSTEM_PRIORITY = 1000, DEFAULT_PRIORITY = 0, LOWEST_SYSTEM_PRIORITY = -1000;

    default int getPriority() {
        return DEFAULT_PRIORITY;
    }
}
