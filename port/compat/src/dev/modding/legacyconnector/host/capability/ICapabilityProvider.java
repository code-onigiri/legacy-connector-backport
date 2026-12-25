package dev.modding.legacyconnector.host.capability;

/** What NeoForge asks for the capability of a block entity or an item; null when there is none. */
@FunctionalInterface
public interface ICapabilityProvider<O, C, T> {
    T getCapability(O object, C context);
}
