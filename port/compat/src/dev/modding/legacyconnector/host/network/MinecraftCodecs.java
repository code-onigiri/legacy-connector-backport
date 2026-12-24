package dev.modding.legacyconnector.host.network;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** The codecs 1.21.1 keeps on Minecraft's own classes. */
public final class MinecraftCodecs {
    public static final StreamCodec<ByteBuf, ResourceLocation> RESOURCE_LOCATION = ByteBufCodecs.STRING_UTF8.map(ResourceLocation::new, ResourceLocation::toString);
    public static final StreamCodec<ByteBuf, BlockPos> BLOCK_POS = StreamCodec.of((out, v) -> out.writeLong(v.asLong()), in -> BlockPos.of(in.readLong()));
    /** With the whole tag: the share tag is what Forge sends where the game itself writes a stack. */
    public static final StreamCodec<RegistryFriendlyByteBuf, ItemStack> OPTIONAL_ITEM = StreamCodec.of((out, v) -> out.writeItemStack(v, false), RegistryFriendlyByteBuf::readItem);
    public static final StreamCodec<RegistryFriendlyByteBuf, ItemStack> ITEM = StreamCodec.of((out, v) -> {
        if (v.isEmpty()) throw new EncoderException("Empty ItemStack not allowed");
        OPTIONAL_ITEM.encode(out, v);
    }, in -> {
        ItemStack stack = OPTIONAL_ITEM.decode(in);
        if (stack.isEmpty()) throw new DecoderException("Empty ItemStack not allowed");
        return stack;
    });
    public static final StreamCodec<RegistryFriendlyByteBuf, Ingredient> INGREDIENT = StreamCodec.of((out, v) -> v.toNetwork(out), Ingredient::fromNetwork);

    private MinecraftCodecs() {
    }
}
