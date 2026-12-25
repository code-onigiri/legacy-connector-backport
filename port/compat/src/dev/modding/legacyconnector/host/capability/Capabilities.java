package dev.modding.legacyconnector.host.capability;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * NeoForge registers a capability for a type and asks for the bare object. Forge attaches a provider to each object and answers with a
 * {@link LazyOptional}. The providers attached here look the type up when they are asked, so an object made before the registration
 * (a stack in a static field of a mod) answers like any other.
 */
public final class Capabilities {
    private static final ResourceLocation ID = new ResourceLocation("legacyconnector", "registered");

    static final Table BLOCK_ENTITIES = new Table(), ITEMS = new Table();

    private Capabilities() {
    }

    /** By registered type and capability: the providers in the order of their registration, the first answer counts. */
    static final class Table {
        private final Map<Object, Map<Capability<?>, List<dev.modding.legacyconnector.host.capability.ICapabilityProvider<Object, Object, ?>>>> byType =
                new ConcurrentHashMap<>();
        private volatile boolean filled;

        @SuppressWarnings("unchecked")
        synchronized void add(Capability<?> capability, Object type, dev.modding.legacyconnector.host.capability.ICapabilityProvider<?, ?, ?> provider) {
            Map<Capability<?>, List<dev.modding.legacyconnector.host.capability.ICapabilityProvider<Object, Object, ?>>> of = new IdentityHashMap<>(byType.getOrDefault(type, Map.of()));
            var list = new ArrayList<>(of.getOrDefault(capability, List.of()));
            list.add((dev.modding.legacyconnector.host.capability.ICapabilityProvider<Object, Object, ?>) provider);
            of.put(capability, list);
            byType.put(type, of);
        }

        boolean mayHave(Object type) {
            return !filled || byType.containsKey(type);
        }

        <T> LazyOptional<T> find(Capability<T> capability, Object type, Object object, Object context) {
            var of = byType.get(type);
            var list = of == null ? null : of.get(capability);
            if (list == null) return LazyOptional.empty();
            for (var provider : list) {
                Object found = provider.getCapability(object, context);
                if (found != null) return LazyOptional.of(() -> found).cast();
            }
            return LazyOptional.empty();
        }
    }

    /** Lets the listeners of {@link RegisterCapabilitiesEvent} fill the tables. */
    public static void collect(IEventBus modBus) {
        modBus.post(new RegisterCapabilitiesEvent());
        BLOCK_ENTITIES.filled = ITEMS.filled = true;
    }

    public static void register(IEventBus gameBus) {
        gameBus.addGenericListener(ItemStack.class, (AttachCapabilitiesEvent<ItemStack> event) -> {
            ItemStack stack = event.getObject();
            var item = stack.getItem();
            if (!ITEMS.mayHave(item)) return;
            event.addCapability(ID, new ICapabilityProvider() {
                @Override
                public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
                    return ITEMS.find(capability, item, stack, null);
                }
            });
        });
        gameBus.addGenericListener(BlockEntity.class, (AttachCapabilitiesEvent<BlockEntity> event) -> {
            BlockEntity be = event.getObject();
            var type = be.getType();
            if (type == null || !BLOCK_ENTITIES.mayHave(type)) return;
            event.addCapability(ID, new ICapabilityProvider() {
                @Override
                public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
                    return BLOCK_ENTITIES.find(capability, type, be, side);
                }
            });
        });
    }

    public static <T> T get(Level level, Capability<T> capability, BlockPos pos, Direction side) {
        BlockEntity be = level.getBlockEntity(pos);
        return be == null ? null : be.getCapability(capability, side).orElse(null);
    }

    public static <T> T get(Level level, Capability<T> capability, BlockPos pos, BlockState state, BlockEntity be, Direction side) {
        return be == null ? get(level, capability, pos, side) : be.getCapability(capability, side).orElse(null);
    }

    public static <T> T get(ItemStack stack, Capability<T> capability) {
        return stack.getCapability(capability).orElse(null);
    }

    public static <T> T get(ItemStack stack, Capability<T> capability, Void context) {
        return get(stack, capability);
    }

    public static <T> T get(Entity entity, Capability<T> capability) {
        return entity.getCapability(capability).orElse(null);
    }

    public static <T> T get(Entity entity, Capability<T> capability, Direction side) {
        return entity.getCapability(capability, side).orElse(null);
    }
}
