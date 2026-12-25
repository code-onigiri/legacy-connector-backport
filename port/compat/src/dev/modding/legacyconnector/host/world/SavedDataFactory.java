package dev.modding.legacyconnector.host.world;

import dev.modding.legacyconnector.host.Registries;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ForcedChunksSavedData;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;

/** 1.21.1's {@code SavedData.Factory}; the storage of 1.20.1 takes its parts. */
public record SavedDataFactory<T extends SavedData>(Supplier<T> constructor, BiFunction<CompoundTag, HolderLookup.Provider, T> deserializer, DataFixTypes type) {
    public SavedDataFactory(Supplier<T> constructor, BiFunction<CompoundTag, HolderLookup.Provider, T> deserializer) {
        this(constructor, deserializer, null);
    }

    public static <T extends SavedData> T computeIfAbsent(DimensionDataStorage storage, SavedDataFactory<T> factory, String name) {
        return storage.computeIfAbsent(tag -> factory.deserializer.apply(tag, Registries.current()), factory.constructor, name);
    }

    public static <T extends SavedData> T get(DimensionDataStorage storage, SavedDataFactory<T> factory, String name) {
        return storage.get(tag -> factory.deserializer.apply(tag, Registries.current()), name);
    }

    public static SavedDataFactory<ForcedChunksSavedData> forcedChunks() {
        return new SavedDataFactory<>(ForcedChunksSavedData::new, (tag, registries) -> ForcedChunksSavedData.load(tag));
    }
}
