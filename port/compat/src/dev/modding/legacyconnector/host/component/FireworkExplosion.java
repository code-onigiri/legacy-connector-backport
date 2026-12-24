package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StringRepresentable;

public record FireworkExplosion(Shape shape, IntList colors, IntList fadeColors, boolean hasTrail, boolean hasTwinkle) {
    public static final FireworkExplosion DEFAULT = new FireworkExplosion(Shape.SMALL_BALL, IntList.of(), IntList.of(), false, false);
    public static final Codec<IntList> COLOR_LIST_CODEC = Codec.INT.listOf().xmap(IntArrayList::new, list -> list);
    public static final Codec<FireworkExplosion> CODEC = RecordCodecBuilder.create(i -> i.group(Shape.CODEC.fieldOf("shape").forGetter(FireworkExplosion::shape),
            COLOR_LIST_CODEC.optionalFieldOf("colors", IntList.of()).forGetter(FireworkExplosion::colors),
            COLOR_LIST_CODEC.optionalFieldOf("fade_colors", IntList.of()).forGetter(FireworkExplosion::fadeColors),
            Codec.BOOL.optionalFieldOf("has_trail", false).forGetter(FireworkExplosion::hasTrail),
            Codec.BOOL.optionalFieldOf("has_twinkle", false).forGetter(FireworkExplosion::hasTwinkle)).apply(i, FireworkExplosion::new));

    public FireworkExplosion withFadeColors(IntList colors) {
        return new FireworkExplosion(shape, this.colors, colors, hasTrail, hasTwinkle);
    }

    static FireworkExplosion load(CompoundTag tag) {
        return new FireworkExplosion(Shape.byId(tag.getByte("Type")), new IntArrayList(tag.getIntArray("Colors")), new IntArrayList(tag.getIntArray("FadeColors")),
                tag.getBoolean("Trail"), tag.getBoolean("Flicker"));
    }

    CompoundTag save() {
        CompoundTag out = new CompoundTag();
        out.putByte("Type", (byte) shape.getId());
        if (!colors.isEmpty()) out.putIntArray("Colors", colors.toIntArray());
        if (!fadeColors.isEmpty()) out.putIntArray("FadeColors", fadeColors.toIntArray());
        if (hasTrail) out.putBoolean("Trail", true);
        if (hasTwinkle) out.putBoolean("Flicker", true);
        return out;
    }

    public enum Shape implements StringRepresentable {
        SMALL_BALL, LARGE_BALL, STAR, CREEPER, BURST;

        public static final Codec<Shape> CODEC = StringRepresentable.fromEnum(Shape::values);

        public int getId() {
            return ordinal();
        }

        public static Shape byId(int id) {
            return id < 0 || id >= values().length ? SMALL_BALL : values()[id];
        }

        public MutableComponent getName() {
            return Component.translatable("item.minecraft.firework_star.shape." + getSerializedName());
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
