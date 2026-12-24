package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import net.minecraft.world.item.ItemStack;

/** The lock of a container; a value, unlike the class of 1.20.1. */
public record LockCode(String key) {
    public static final LockCode NO_LOCK = new LockCode("");
    public static final Codec<LockCode> CODEC = Codec.STRING.xmap(LockCode::new, LockCode::key);

    public boolean unlocksWith(ItemStack stack) {
        return key.isEmpty() || !stack.isEmpty() && stack.hasCustomHoverName() && key.equals(stack.getHoverName().getString());
    }
}
