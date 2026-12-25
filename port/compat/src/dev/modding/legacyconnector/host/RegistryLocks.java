package dev.modding.legacyconnector.host;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegistryManager;

/**
 * Forge closes a registry as soon as its own {@code RegisterEvent} is over, NeoForge closes all of them after the last one. The converted code registers
 * into any registry during the last event, so they are opened for that time.
 */
public final class RegistryLocks {
    private RegistryLocks() {
    }

    /** Around what the converted code does during the last event. */
    public static void register(net.minecraftforge.eventbus.api.IEventBus modBus) {
        List<ForgeRegistry<?>> opened = new ArrayList<>();
        var last = Registries.registrationOrder().get(0);
        modBus.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST, (net.minecraftforge.registries.RegisterEvent e) -> {
            if (e.getRegistryKey().location().equals(last)) opened.addAll(open());
        });
        modBus.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, (net.minecraftforge.registries.RegisterEvent e) -> {
            if (!e.getRegistryKey().location().equals(last)) return;
            close(opened);
            opened.clear();
        });
    }

    /** @return the registries that were closed, for {@link #close} */
    public static List<ForgeRegistry<?>> open() {
        List<ForgeRegistry<?>> opened = new ArrayList<>();
        for (ForgeRegistry<?> registry : all()) {
            if (!registry.isLocked()) continue;
            open(registry);
            opened.add(registry);
        }
        return opened;
    }

    public static void close(List<ForgeRegistry<?>> registries) {
        for (ForgeRegistry<?> registry : registries) close(registry);
    }

    public static void open(ForgeRegistry<?> registry) {
        registry.unfreeze();
        lock(registry, false);
    }

    public static void close(ForgeRegistry<?> registry) {
        registry.freeze();
        lock(registry, true);
    }

    private static List<ForgeRegistry<?>> all() {
        List<ForgeRegistry<?>> out = new ArrayList<>();
        for (Object registry : ((Map<?, ?>) read(RegistryManager.class, "registries", RegistryManager.ACTIVE)).values()) out.add((ForgeRegistry<?>) registry);
        return out;
    }

    /** The game's view of the registry has a lock of its own. {@code ForgeRegistry.unfreeze} opens it in Forge 47.4 but not in 47.2. */
    private static void lock(ForgeRegistry<?> registry, boolean locked) {
        Registry<?> view = BuiltInRegistries.REGISTRY.get(registry.getRegistryName());
        for (Class<?> c = view == null ? null : view.getClass(); c != null && c.getName().startsWith("net.minecraftforge."); c = c.getSuperclass()) {
            try {
                Field field = c.getDeclaredField("locked");
                field.setAccessible(true);
                field.setBoolean(view, locked);
                return;
            } catch (NoSuchFieldException e) {
                // the lock is in the super class
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private static Object read(Class<?> owner, String name, Object from) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(from);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Forge has no " + owner.getName() + "." + name, e);
        }
    }
}
