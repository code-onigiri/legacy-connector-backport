package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPattern;

public record BannerPatternLayers(List<Layer> layers) {
    public static final BannerPatternLayers EMPTY = new BannerPatternLayers(List.of());
    public static final Codec<BannerPatternLayers> CODEC = Layer.CODEC.listOf().xmap(BannerPatternLayers::new, BannerPatternLayers::layers);

    public BannerPatternLayers removeLast() {
        return new BannerPatternLayers(List.copyOf(layers.subList(0, layers.size() - 1)));
    }

    /** The patterns of a banner; the list of 1.20.1 starts with the plain cloth. */
    public static BannerPatternLayers of(BannerBlockEntity banner) {
        return new BannerPatternLayers(banner.getPatterns().stream().skip(1).map(p -> new Layer(p.getFirst(), p.getSecond())).toList());
    }

    static BannerPatternLayers load(ListTag list) {
        List<Layer> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            Holder<BannerPattern> pattern = BannerPattern.byHash(list.getCompound(i).getString("Pattern"));
            if (pattern != null) out.add(new Layer(pattern, DyeColor.byId(list.getCompound(i).getInt("Color"))));
        }
        return new BannerPatternLayers(out);
    }

    ListTag save() {
        ListTag out = new ListTag();
        for (Layer layer : layers) {
            CompoundTag c = new CompoundTag();
            c.putString("Pattern", layer.pattern.value().getHashname());
            c.putInt("Color", layer.color.getId());
            out.add(c);
        }
        return out;
    }

    public record Layer(Holder<BannerPattern> pattern, DyeColor color) {
        public static final Codec<Layer> CODEC = RecordCodecBuilder.create(i -> i.group(BuiltInRegistries.BANNER_PATTERN.holderByNameCodec().fieldOf("pattern").forGetter(Layer::pattern),
                DyeColor.CODEC.fieldOf("color").forGetter(Layer::color)).apply(i, Layer::new));
    }

    public static final class Builder {
        private final List<Layer> layers = new ArrayList<>();

        public Builder addIfRegistered(HolderGetter<BannerPattern> patterns, ResourceKey<BannerPattern> pattern, DyeColor color) {
            patterns.get(pattern).ifPresent(p -> add(p, color));
            return this;
        }

        public Builder add(Holder<BannerPattern> pattern, DyeColor color) {
            return add(new Layer(pattern, color));
        }

        public Builder add(Layer layer) {
            layers.add(layer);
            return this;
        }

        public Builder addAll(BannerPatternLayers other) {
            layers.addAll(other.layers);
            return this;
        }

        public BannerPatternLayers build() {
            return new BannerPatternLayers(List.copyOf(layers));
        }
    }
}
