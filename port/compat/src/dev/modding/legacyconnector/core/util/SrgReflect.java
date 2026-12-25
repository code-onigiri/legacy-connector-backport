package dev.modding.legacyconnector.core.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * The lookups of {@link Class} and {@link ObfuscationReflectionHelper} for members of Minecraft by their Mojang names. Forge 1.20.1 has these
 * names in the development environment only, outside of it the members have SRG names: a name that is not there is tried once more as those.
 * The conversion puts these methods in the place of the original ones.
 */
public final class SrgReflect {
    private SrgReflect() {}

    /** Read on the first name that is not there; the development environment has no table. */
    private static final class Table {
        /** Owner (binary name), then Mojang name, to the SRG names. */
        static final Map<String, Map<String, Set<String>>> FIELDS = new HashMap<>(), METHODS = new HashMap<>();

        static {
            try (InputStream in = SrgReflect.class.getResourceAsStream("/META-INF/legacyconnector/srg-members.tsv")) {
                if (in != null) {
                    var reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                    for (String line; (line = reader.readLine()) != null;) {
                        String[] p = line.split("\t"); // F or M, owner, Mojang name, SRG name
                        if (p.length == 4) (p[0].equals("F") ? FIELDS : METHODS).computeIfAbsent(p[1], k -> new HashMap<>())
                                .computeIfAbsent(p[2], k -> new LinkedHashSet<>()).add(p[3]);
                    }
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    /** Fields that have another name in 1.20.1, by the one of 1.21.1. */
    private static final Map<String, String> RENAMED = Map.of(
            "net.minecraft.world.entity.EntityType#trackDeltasSupplier", "velocityUpdateSupplier",
            "net.minecraft.server.players.PlayerList#allowCommandsForAll", "allowCheatsForAllPlayers");

    /** The SRG names a member of {@code owner} can have: the ones of the types it inherits from too, as an override has the name of what it overrides. */
    private static Set<String> names(Map<String, Map<String, Set<String>>> table, Class<?> owner, String name) {
        if (table.isEmpty()) return Set.of();
        Set<String> out = new LinkedHashSet<>();
        collect(table, owner, name, out);
        return out;
    }

    private static void collect(Map<String, Map<String, Set<String>>> table, Class<?> c, String name, Set<String> out) {
        for (; c != null && c != Object.class; c = c.getSuperclass()) {
            out.addAll(table.getOrDefault(c.getName(), Map.of()).getOrDefault(name, Set.of()));
            for (Class<?> i : c.getInterfaces()) collect(table, i, name, out);
        }
    }

    /** The SRG names the methods called {@code name} of a class have, for code that works on class files. */
    public static Set<String> methodNames(String owner, String name) {
        return Table.METHODS.getOrDefault(owner, Map.of()).getOrDefault(name, Set.of());
    }

    public static Field getDeclaredField(Class<?> owner, String name) throws NoSuchFieldException {
        // by its name: this runs while Mixin transforms the class, and loading it then fails
        if (name.equals("damageContainers") && owner.getName().equals("net.minecraft.world.entity.LivingEntity")) {
            return dev.modding.legacyconnector.host.event.DamageContainer.class.getField("STACK");
        }
        name = RENAMED.getOrDefault(owner.getName() + "#" + name, name);
        try {
            return owner.getDeclaredField(name);
        } catch (NoSuchFieldException e) {
            for (String srg : Table.FIELDS.getOrDefault(owner.getName(), Map.of()).getOrDefault(name, Set.of())) {
                try {
                    return owner.getDeclaredField(srg);
                } catch (NoSuchFieldException next) {
                    // the exception of the name asked for says more
                }
            }
            throw e;
        }
    }

    public static Field getField(Class<?> owner, String name) throws NoSuchFieldException {
        try {
            return owner.getField(name);
        } catch (NoSuchFieldException e) {
            for (String srg : names(Table.FIELDS, owner, name)) {
                try {
                    return owner.getField(srg);
                } catch (NoSuchFieldException next) {
                    // as above
                }
            }
            throw e;
        }
    }

    public static Method getDeclaredMethod(Class<?> owner, String name, Class<?>... parameters) throws NoSuchMethodException {
        try {
            return owner.getDeclaredMethod(name, parameters);
        } catch (NoSuchMethodException e) {
            for (String srg : names(Table.METHODS, owner, name)) {
                try {
                    return owner.getDeclaredMethod(srg, parameters);
                } catch (NoSuchMethodException next) {
                    // as above
                }
            }
            throw e;
        }
    }

    public static Method getMethod(Class<?> owner, String name, Class<?>... parameters) throws NoSuchMethodException {
        try {
            return owner.getMethod(name, parameters);
        } catch (NoSuchMethodException e) {
            for (String srg : names(Table.METHODS, owner, name)) {
                try {
                    return owner.getMethod(srg, parameters);
                } catch (NoSuchMethodException next) {
                    // as above
                }
            }
            throw e;
        }
    }

    /** For a use of the member on the spot. */
    public static <T extends java.lang.reflect.AccessibleObject> T open(T member) {
        member.setAccessible(true);
        return member;
    }

    /** The name a field has in this environment; the given one when there is no such field. */
    public static String fieldName(Class<?> owner, String name) {
        try {
            return getDeclaredField(owner, name).getName();
        } catch (NoSuchFieldException e) {
            return name;
        }
    }

    public static <T> Field findField(Class<? super T> owner, String name) {
        return ObfuscationReflectionHelper.findField(owner, fieldName(owner, name));
    }

    public static Method findMethod(Class<?> owner, String name, Class<?>... parameters) {
        try {
            name = getDeclaredMethod(owner, name, parameters).getName();
        } catch (NoSuchMethodException e) {
            // reported by the call below
        }
        return ObfuscationReflectionHelper.findMethod(owner, name, parameters);
    }

    public static <T, E> T getPrivateValue(Class<? super E> owner, E instance, String name) {
        return ObfuscationReflectionHelper.getPrivateValue(owner, instance, fieldName(owner, name));
    }

    public static <T, E> void setPrivateValue(Class<? super T> owner, T instance, E value, String name) {
        ObfuscationReflectionHelper.setPrivateValue(owner, instance, value, fieldName(owner, name));
    }
}
