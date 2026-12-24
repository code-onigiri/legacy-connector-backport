package dev.modding.legacyconnector.host.component;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;

public record PotionContents(Optional<Holder<Potion>> potion, Optional<Integer> customColor, List<MobEffectInstance> customEffects) {
    public static final PotionContents EMPTY = new PotionContents(Optional.empty(), Optional.empty(), List.of());
    private static final int NO_COLOR = 0xFF385DC6;
    private static final Codec<Holder<Potion>> POTION = BuiltInRegistries.POTION.holderByNameCodec();
    private static final Codec<PotionContents> FULL = RecordCodecBuilder.create(i -> i.group(POTION.optionalFieldOf("potion").forGetter(PotionContents::potion),
            Codec.INT.optionalFieldOf("custom_color").forGetter(PotionContents::customColor),
            MobEffectCodecs.INSTANCE.listOf().optionalFieldOf("custom_effects", List.of()).forGetter(PotionContents::customEffects)).apply(i, PotionContents::new));
    public static final Codec<PotionContents> CODEC = Codec.either(FULL, POTION).xmap(e -> e.map(c -> c, PotionContents::new), Either::left);

    public PotionContents(Holder<Potion> potion) {
        this(Optional.of(potion), Optional.empty(), List.of());
    }

    public static ItemStack createItemStack(Item item, Holder<Potion> potion) {
        ItemStack out = new ItemStack(item);
        Components.set(out, DataComponents.POTION_CONTENTS, new PotionContents(potion));
        return out;
    }

    public boolean is(Holder<Potion> potion) {
        return this.potion.isPresent() && this.potion.get().value() == potion.value() && customEffects.isEmpty();
    }

    public Iterable<MobEffectInstance> getAllEffects() {
        List<MobEffectInstance> out = new ArrayList<>();
        potion.ifPresent(p -> out.addAll(p.value().getEffects()));
        out.addAll(customEffects);
        return out;
    }

    public void forEachEffect(Consumer<MobEffectInstance> to) {
        potion.ifPresent(p -> p.value().getEffects().forEach(e -> to.accept(new MobEffectInstance(e))));
        customEffects.forEach(e -> to.accept(new MobEffectInstance(e)));
    }

    public PotionContents withPotion(Holder<Potion> potion) {
        return new PotionContents(Optional.of(potion), customColor, customEffects);
    }

    public PotionContents withEffectAdded(MobEffectInstance effect) {
        return new PotionContents(potion, customColor, Stream.concat(customEffects.stream(), Stream.of(effect)).toList());
    }

    public void applyTo(AreaEffectCloud cloud) {
        cloud.setPotion(potion.isPresent() ? potion.get().value() : Potions.EMPTY);
        customEffects.forEach(e -> cloud.addEffect(new MobEffectInstance(e)));
        customColor.ifPresent(cloud::setFixedColor);
    }

    public boolean hasEffects() {
        return !customEffects.isEmpty() || potion.isPresent() && !potion.get().value().getEffects().isEmpty();
    }

    public int getColor() {
        return customColor.isPresent() ? customColor.get() : getColor(getAllEffects());
    }

    public static int getColor(Holder<Potion> potion) {
        return getColor(potion.value().getEffects());
    }

    public static int getColor(Iterable<MobEffectInstance> effects) {
        return getColorOptional(effects).orElse(NO_COLOR);
    }

    /** Opaque, as in 1.21.1; empty when no effect shows. */
    public static OptionalInt getColorOptional(Iterable<MobEffectInstance> effects) {
        List<MobEffectInstance> visible = new ArrayList<>();
        for (MobEffectInstance e : effects) if (e.isVisible()) visible.add(e);
        return visible.isEmpty() ? OptionalInt.empty() : OptionalInt.of(0xFF000000 | PotionUtils.getColor(visible));
    }

    public void addPotionTooltip(Consumer<Component> to, float durationFactor, float tickRate) {
        addPotionTooltip(getAllEffects(), to, durationFactor, tickRate);
    }

    public static void addPotionTooltip(Iterable<MobEffectInstance> effects, Consumer<Component> to, float durationFactor, float tickRate) {
        List<MobEffectInstance> list = new ArrayList<>();
        effects.forEach(list::add);
        List<Component> lines = new ArrayList<>();
        PotionUtils.addPotionTooltip(list, lines, durationFactor * 20 / tickRate);
        lines.forEach(to);
    }
}
