package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.modding.legacyconnector.host.Holders;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/** An effect in the form of 1.21.1, without the weaker one hidden behind it. */
final class MobEffectCodecs {
    static final Codec<Holder<MobEffect>> EFFECT = BuiltInRegistries.MOB_EFFECT.holderByNameCodec();
    static final Codec<MobEffectInstance> INSTANCE = RecordCodecBuilder.create(i -> i.group(EFFECT.fieldOf("id").forGetter(e -> Holders.effect(e.getEffect())),
            Codec.intRange(0, 255).optionalFieldOf("amplifier", 0).forGetter(MobEffectInstance::getAmplifier), Codec.INT.optionalFieldOf("duration", 0).forGetter(MobEffectInstance::getDuration),
            Codec.BOOL.optionalFieldOf("ambient", false).forGetter(MobEffectInstance::isAmbient), Codec.BOOL.optionalFieldOf("show_particles", true).forGetter(MobEffectInstance::isVisible),
            Codec.BOOL.optionalFieldOf("show_icon").forGetter(e -> Optional.of(e.showIcon())))
            .apply(i, (effect, amplifier, duration, ambient, particles, icon) -> new MobEffectInstance(effect.value(), duration, amplifier, ambient, particles, icon.orElse(particles))));

    private MobEffectCodecs() {
    }
}
