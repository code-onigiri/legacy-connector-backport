package dev.modding.legacyconnector.host;

import com.mojang.datafixers.util.Either;
import java.util.Optional;
import java.util.function.Predicate;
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

    private DeferredHolder(ResourceKey<R> key, RegistryObject<T> object) {
        this.key = key;
        this.object = object;
    }

    public static <R, T extends R> DeferredHolder<R, T> of(DeferredRegister<R> register, RegistryObject<T> object) {
        @SuppressWarnings("unchecked")
        ResourceKey<? extends Registry<R>> registry = (ResourceKey<? extends Registry<R>>) register.getRegistryKey();
        return new DeferredHolder<>(ResourceKey.create(registry, object.getId()), object);
    }

    @SuppressWarnings("unchecked")
    private Holder<R> holder() {
        return (Holder<R>) object.getHolder().orElseThrow(() -> new NullPointerException("Trying to access unbound value: " + key));
    }

    @Override
    public T value() {
        return object.get();
    }

    @Override
    public T get() {
        return object.get();
    }

    public Optional<T> asOptional() {
        return object.isPresent() ? Optional.of(object.get()) : Optional.empty();
    }

    public ResourceLocation getId() {
        return key.location();
    }

    public ResourceKey<R> getKey() {
        return key;
    }

    @Override
    public boolean isBound() {
        return object.isPresent();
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
