package dev.modding.legacyconnector.host.world;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import java.util.Optional;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.Serializer;

/** 1.20.1 names loot tables and random sequences by id. */
public final class Loot {
    private Loot() {
    }

    public static ResourceLocation id(ResourceKey<?> table) {
        return table == null ? null : table.location();
    }

    public static ResourceKey<net.minecraft.world.level.storage.loot.LootTable> key(ResourceLocation table) {
        return table == null ? null : ResourceKey.create(dev.modding.legacyconnector.host.Registries.LOOT_TABLE, table);
    }

    /** The looting level that {@code LivingEntity.dropAllDeathLoot} hands on in 1.20.1. */
    public static int looting(net.minecraft.world.entity.LivingEntity victim, net.minecraft.world.damagesource.DamageSource source) {
        return source == null ? 0 : net.minecraftforge.common.ForgeHooks.getLootingLevel(victim, source.getEntity(), source);
    }

    public static net.minecraft.core.BlockPos spawn(net.minecraft.world.level.storage.LevelData level) {
        return new net.minecraft.core.BlockPos(level.getXSpawn(), level.getYSpawn(), level.getZSpawn());
    }

    public static ResourceLocation sequence(Optional<ResourceLocation> sequence) {
        return sequence.orElse(null);
    }

    /** Code-only loot parts cannot be serialized or deserialized. */
    public static <T> Serializer<T> codec(String what) {
        return new Serializer<>() {
            @Override
            public void serialize(JsonObject json, T value, JsonSerializationContext context) {
                throw new UnsupportedOperationException(what);
            }

            @Override
            public T deserialize(JsonObject json, JsonDeserializationContext context) {
                throw new UnsupportedOperationException(what);
            }
        };
    }

    public static net.minecraft.world.level.storage.loot.predicates.LootItemCondition[] conditions(java.util.List<net.minecraft.world.level.storage.loot.predicates.LootItemCondition> list) {
        return list.toArray(new net.minecraft.world.level.storage.loot.predicates.LootItemCondition[0]);
    }

    public static net.minecraft.world.level.storage.loot.functions.LootItemFunction[] functions(java.util.List<net.minecraft.world.level.storage.loot.functions.LootItemFunction> list) {
        return list.toArray(new net.minecraft.world.level.storage.loot.functions.LootItemFunction[0]);
    }

    /** 1.21.1's constructor of an entry, with lists. */
    public interface Entry {
        net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer build(int weight, int quality,
                java.util.List<net.minecraft.world.level.storage.loot.predicates.LootItemCondition> conditions,
                java.util.List<net.minecraft.world.level.storage.loot.functions.LootItemFunction> functions);
    }

    public static net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer.EntryConstructor entry(Entry entry) {
        return (weight, quality, conditions, functions) -> entry.build(weight, quality, java.util.List.of(conditions), java.util.List.of(functions));
    }

    /** A private field of a loot table or pool as 1.21.1 holds it: lists instead of arrays, and no null for the sequence. */
    @SuppressWarnings("unchecked")
    public static <T> T read(Class<?> owner, String name, Object from) {
        try {
            var field = dev.modding.legacyconnector.core.util.SrgReflect.getDeclaredField(owner, name);
            field.setAccessible(true);
            Object value = field.get(from);
            return (T) (value instanceof Object[] array ? java.util.List.of(array) : name.equals("randomSequence") ? Optional.ofNullable(value) : value);
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("Cannot read loot metadata " + owner.getSimpleName() + "." + name, e);
        }
    }

    public static void entries(net.minecraft.world.level.storage.loot.LootPool pool,
            java.util.List<net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer> entries) throws ReflectiveOperationException {
        var field = dev.modding.legacyconnector.core.util.SrgReflect.getDeclaredField(net.minecraft.world.level.storage.loot.LootPool.class, "entries");
        field.setAccessible(true);
        field.set(pool, entries.toArray(net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer[]::new));
    }
}
