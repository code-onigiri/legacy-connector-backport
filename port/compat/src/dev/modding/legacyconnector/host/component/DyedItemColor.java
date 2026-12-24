package dev.modding.legacyconnector.host.component;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

public record DyedItemColor(int rgb, boolean showInTooltip) {
    public static final int LEATHER_COLOR = 0xFFA06540;
    private static final Codec<DyedItemColor> FULL = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("rgb").forGetter(DyedItemColor::rgb),
            Codec.BOOL.optionalFieldOf("show_in_tooltip", true).forGetter(DyedItemColor::showInTooltip)).apply(i, DyedItemColor::new));
    public static final Codec<DyedItemColor> CODEC = Codec.either(FULL, Codec.INT).xmap(e -> e.map(c -> c, rgb -> new DyedItemColor(rgb, true)), Either::left);

    public static int getOrDefault(ItemStack stack, int fallback) {
        DyedItemColor own = Components.get(stack, DataComponents.DYED_COLOR);
        return own == null ? fallback : 0xFF000000 | own.rgb;
    }

    public DyedItemColor withTooltip(boolean show) {
        return new DyedItemColor(rgb, show);
    }
}
