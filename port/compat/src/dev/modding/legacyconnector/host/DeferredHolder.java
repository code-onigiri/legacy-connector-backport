package dev.modding.legacyconnector.host;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.MapCodec;
import dev.modding.legacyconnector.host.component.DataComponentType;
import dev.modding.legacyconnector.host.component.DataComponents;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** NeoForge's holder of a deferred registration, on top of Forge's {@link RegistryObject}. Forge makes every Holder a Supplier. */
public final class DeferredHolder<R, T extends R> implements Holder<R> {
    private final ResourceKey<R> key;
    private final RegistryObject<T> object;
    /** Of a registration Forge has no registry for. */
    private final Holder<R> own;

    /** The map codec whose codec is registered. */
    private final Object[] codec;

    private DeferredHolder(ResourceKey<R> key, RegistryObject<T> object, Holder<R> own, Object[] codec) {
        this.codec = codec;
        this.key = key;
        this.object = object;
        this.own = own;
    }

    /** A registry of 1.20.1 may hold another type than the same one of 1.21.1: codecs instead of map codecs, which {@link #register} converts. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <R> DeferredRegister<R> create(ResourceKey<? extends Registry<?>> registry, String namespace) {
        return (DeferredRegister<R>) DeferredRegister.create((ResourceKey) registry, namespace);
    }

    @SuppressWarnings("unchecked")
    public static <R, T extends R> DeferredHolder<R, T> register(DeferredRegister<R> register, String name, Supplier<? extends T> supplier) {
        if (register.getRegistryKey().equals(Registries.TRIGGER_TYPE) || register.getRegistryKey().equals(Registries.ATTACHMENT_TYPES.key())) {
            T value = supplier.get(); // there is no such registry
            ResourceLocation id = new ResourceLocation("legacyconnector", name);
            if (value instanceof net.minecraft.advancements.CriterionTrigger<?> trigger) {
                dev.modding.legacyconnector.host.advancement.Advancements.name(trigger, id);
                net.minecraft.advancements.CriteriaTriggers.register(trigger);
                id = trigger.getId();
            } else {
                dev.modding.legacyconnector.host.attachment.AttachmentType.register(id, (dev.modding.legacyconnector.host.attachment.AttachmentType<?>) value);
            }
            return new DeferredHolder<>(ResourceKey.create((ResourceKey<? extends Registry<R>>) register.getRegistryKey(), id), null, Holder.direct(value), new Object[1]);
        }
        if (!register.getRegistryKey().equals(DataComponents.REGISTRY_KEY)) {
            Object[] made = new Object[1];
            RegistryObject<T> object = register.register(name, () -> {
                T value = supplier.get();
                if (!(value instanceof MapCodec<?> codec)) return value;
                made[0] = codec;
                return (T) Codecs.codec(codec);
            });
            return new DeferredHolder<>(ResourceKey.create((ResourceKey<? extends Registry<R>>) register.getRegistryKey(), object.getId()), object, null, made);
        }
        // component types are data for the converted sources only: Forge has no such registry and refuses to start with an object for one
        ResourceKey<R> key = ResourceKey.create((ResourceKey<? extends Registry<R>>) register.getRegistryKey(), new ResourceLocation("legacyconnector", name));
        DataComponents.register(key.location(), (DataComponentType<?>) supplier.get());
        return new DeferredHolder<>(key, null, (Holder<R>) DataComponents.REGISTRY.getHolderOrThrow((ResourceKey<DataComponentType<?>>) (Object) key), new Object[1]);
    }

    /** For a use as a supplier of the very type: here a holder is one of the registry's type. */
    public static <R, T extends R> Supplier<T> supplier(DeferredRegister<R> register, String name, Supplier<? extends T> supplier) {
        return register(register, name, supplier)::value;
    }

    public static <R, T extends R> DeferredHolder<R, T> of(DeferredRegister<R> register, RegistryObject<T> object) {
        @SuppressWarnings("unchecked")
        ResourceKey<? extends Registry<R>> registry = (ResourceKey<? extends Registry<R>>) register.getRegistryKey();
        return new DeferredHolder<>(ResourceKey.create(registry, object.getId()), object, null, new Object[1]);
    }

    @SuppressWarnings("unchecked")
    private Holder<R> holder() {
        return own != null ? own : (Holder<R>) object.getHolder().orElseThrow(() -> new NullPointerException("Trying to access unbound value: " + key));
    }

    @Override
    @SuppressWarnings("unchecked")
    public T value() {
        return codec[0] != null ? (T) codec[0] : own != null ? (T) own.value() : object.get();
    }

    @Override
    public T get() {
        return value();
    }

    public Optional<T> asOptional() {
        return isBound() ? Optional.of(value()) : Optional.empty();
    }

    public ResourceLocation getId() {
        return key.location();
    }

    public ResourceKey<R> getKey() {
        return key;
    }

    @Override
    public boolean isBound() {
        return own != null || object.isPresent();
    }

    @Override
    public boolean is(ResourceLocation id) {
        return id.equals(key.location());
    }

    @Override
    public boolean is(ResourceKey<R> other) {
        return other == key;
    }

    @Override
    public boolean is(Predicate<ResourceKey<R>> filter) {
        return filter.test(key);
    }

    @Override
    public boolean is(TagKey<R> tag) {
        return isBound() && holder().is(tag);
    }

    @Override
    public Stream<TagKey<R>> tags() {
        return isBound() ? holder().tags() : Stream.empty();
    }

    @Override
    public Either<ResourceKey<R>, R> unwrap() {
        return Either.left(key);
    }

    @Override
    public Optional<ResourceKey<R>> unwrapKey() {
        return Optional.of(key);
    }

    @Override
    public Kind kind() {
        return Kind.REFERENCE;
    }

    @Override
    public boolean canSerializeIn(HolderOwner<R> owner) {
        return isBound() && holder().canSerializeIn(owner);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Holder<?> h && h.kind() == Kind.REFERENCE && h.unwrapKey().orElse(null) == key;
    }

    @Override
    public int hashCode() {
        return key.hashCode();
    }

    @Override
    public String toString() {
        return "DeferredHolder{" + key + "}";
    }
}
