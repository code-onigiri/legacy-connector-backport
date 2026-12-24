package dev.modding.legacyconnector.host.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import dev.modding.legacyconnector.host.Codecs;
import dev.modding.legacyconnector.host.Registries;
import dev.modding.legacyconnector.host.network.ByteBufCodecs;
import dev.modding.legacyconnector.host.network.RegistryFriendlyByteBuf;
import dev.modding.legacyconnector.host.network.StreamCodec;
import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.IIngredientSerializer;
import net.minecraftforge.registries.NewRegistryEvent;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryBuilder;

/** The kind of a custom ingredient. Forge has no registry for these; the layer has its own and passes them on to {@link CraftingHelper}. */
public final class IngredientType<T extends ICustomIngredient> implements IIngredientSerializer<CustomIngredient> {
    public static final ResourceKey<Registry<IngredientType<?>>> REGISTRY = ResourceKey.createRegistryKey(new ResourceLocation("legacyconnector", "ingredient_type"));
    private static java.util.function.Supplier<net.minecraftforge.registries.IForgeRegistry<IngredientType<?>>> registry;

    private final MapCodec<T> codec;
    private final StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec;

    public IngredientType(MapCodec<T> codec) {
        this(codec, ByteBufCodecs.fromCodecWithRegistries(codec.codec()));
    }

    public IngredientType(MapCodec<T> codec, StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec) {
        this.codec = codec;
        this.streamCodec = streamCodec;
    }

    public MapCodec<T> codec() {
        return codec;
    }

    public StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec() {
        return streamCodec;
    }

    public static void createRegistry(NewRegistryEvent event) {
        registry = event.create(new RegistryBuilder<IngredientType<?>>().setName(REGISTRY.location()).disableSaving().disableSync());
    }

    /** Runs after the entries of the registry are there. */
    public static void registered(RegisterEvent event) {
        if (!event.getRegistryKey().equals(REGISTRY) || registry == null) return;
        registry.get().getEntries().forEach(e -> CraftingHelper.register(e.getKey().location(), e.getValue()));
    }

    @Override
    public CustomIngredient parse(FriendlyByteBuf buffer) {
        return new CustomIngredient(streamCodec.decode(RegistryFriendlyByteBuf.of(buffer)));
    }

    @Override
    public CustomIngredient parse(JsonObject json) {
        return new CustomIngredient(Codecs.getOrThrow(codec.codec().parse(RegistryOps.create(JsonOps.INSTANCE, Registries.current()), json), JsonParseException::new));
    }

    @Override
    @SuppressWarnings("unchecked")
    public void write(FriendlyByteBuf buffer, CustomIngredient ingredient) {
        streamCodec.encode(RegistryFriendlyByteBuf.of(buffer), (T) ingredient.custom());
    }

    @SuppressWarnings("unchecked")
    JsonObject write(ICustomIngredient ingredient) {
        JsonObject json = Codecs.getOrThrow(codec.codec().encodeStart(RegistryOps.create(JsonOps.INSTANCE, Registries.current()), (T) ingredient), JsonParseException::new).getAsJsonObject();
        json.addProperty("type", String.valueOf(CraftingHelper.getID(this)));
        return json;
    }
}
