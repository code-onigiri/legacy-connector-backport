package dev.modding.legacyconnector.host;

import dev.modding.legacyconnector.core.registry.RenamedIds;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegistryManager;

/**
 * Other names of registry entries. NeoForge's registries take them at any time. Forge's {@link ForgeRegistry} takes them until it is frozen, forgets
 * them when a world brings its ids, and does not look at them for the ids of the world: {@link RenamedIds} answers for those.
 */
public final class Aliases {
    private static final Map<ForgeRegistry<?>, Set<ResourceLocation>> OF_WORLD = new HashMap<>();
    private static final Map<Registry<?>, Map<ResourceLocation, ResourceLocation>> ADDED = new HashMap<>();

    private Aliases() {
    }

    private static ForgeRegistry<?> forge(Registry<?> registry) {
        return RegistryManager.ACTIVE.getRegistry(registry.key().location());
    }

    private static Map<ResourceLocation, ResourceLocation> aliases(ForgeRegistry<?> registry) {
        return ObfuscationReflectionHelper.getPrivateValue(ForgeRegistry.class, registry, "aliases");
    }

    /** As NeoForge's: IllegalArgumentException when the name is taken or the alias would lead back to itself. */
    public static synchronized void add(Registry<?> registry, ResourceLocation from, ResourceLocation to) {
        put(registry, from, to);
        ADDED.computeIfAbsent(registry, k -> new HashMap<>()).put(from, to);
        RenamedIds.add(registry.key(), from, to);
    }

    /** After the ids of a world, or of the server, went into the registries. */
    public static synchronized void restore() {
        ADDED.forEach((registry, names) -> names.forEach((from, to) -> {
            try {
                put(registry, from, to);
            } catch (IllegalArgumentException theWorldHasItsOwn) {
                // its answer stands
            }
        }));
    }

    private static void put(Registry<?> registry, ResourceLocation from, ResourceLocation to) {
        ForgeRegistry<?> forge = forge(registry);
        if (forge == null) throw new IllegalArgumentException("Registry " + registry.key().location() + " takes no aliases on Forge 1.20.1");
        ResourceLocation other = aliases(forge).get(from);
        if (other != null && !other.equals(to)) throw new IllegalArgumentException("Alias " + from + " already leads to " + other);
        if (resolve(forge, to).equals(from)) throw new IllegalArgumentException("Alias " + from + " -> " + to + " leads back to itself");
        boolean locked = forge.isLocked();
        if (locked) forge.unfreeze();
        try {
            forge.addAlias(from, to);
        } finally {
            if (locked) forge.freeze();
        }
    }

    public static ResourceLocation resolve(Registry<?> registry, ResourceLocation id) {
        ForgeRegistry<?> forge = forge(registry);
        return forge == null ? id : resolve(forge, id);
    }

    private static ResourceLocation resolve(ForgeRegistry<?> forge, ResourceLocation id) {
        Map<ResourceLocation, ResourceLocation> aliases = aliases(forge);
        ResourceLocation at = id;
        for (int steps = aliases.size(); steps > 0 && !forge.containsKey(at); steps--) {
            ResourceLocation next = aliases.get(at);
            if (next == null) break;
            at = next;
        }
        return at;
    }

    /** An alias only for the open world, false when it cannot be added. */
    public static synchronized boolean addForWorld(Registry<?> registry, ResourceLocation from, ResourceLocation to) {
        ForgeRegistry<?> forge = forge(registry);
        if (forge == null || from.equals(to)) return false;
        boolean had = aliases(forge).containsKey(from);
        try {
            put(registry, from, to);
        } catch (IllegalArgumentException e) {
            return false;
        }
        if (!had) OF_WORLD.computeIfAbsent(forge, k -> new HashSet<>()).add(from);
        return true;
    }

    public static synchronized void clearWorld() {
        OF_WORLD.forEach((registry, names) -> aliases(registry).keySet().removeAll(names));
        OF_WORLD.clear();
    }
}
