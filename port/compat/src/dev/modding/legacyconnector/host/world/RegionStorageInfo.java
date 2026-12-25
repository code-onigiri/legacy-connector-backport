package dev.modding.legacyconnector.host.world;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** The name of a region file for 1.21.1's profiler. */
public record RegionStorageInfo(String level, ResourceKey<Level> dimension, String type) {
}
