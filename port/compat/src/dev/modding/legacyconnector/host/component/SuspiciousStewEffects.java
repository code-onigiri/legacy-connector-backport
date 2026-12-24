package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.modding.legacyconnector.host.Holders;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.common.ForgeHooks;

public record SuspiciousStewEffects(List<Entry> effects) {
    public static final SuspiciousStewEffects EMPTY = new SuspiciousStewEffects(List.of());
    public static final Codec<SuspiciousStewEffects> CODEC = Entry.CODEC.listOf().xmap(SuspiciousStewEffects::new, SuspiciousStewEffects::effects);

    public SuspiciousStewEffects withEffectAdded(Entry entry) {
        return new SuspiciousStewEffects(Stream.concat(effects.stream(), Stream.of(entry)).toList());
    }

    static SuspiciousStewEffects load(ListTag list) {
        List<Entry> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            MobEffect effect = ForgeHooks.loadMobEffect(c, "forge:effect_id", MobEffect.byId(c.getInt("EffectId")));
            if (effect != null) out.add(new Entry(Holders.effect(effect), c.contains("EffectDuration", Tag.TAG_ANY_NUMERIC) ? c.getInt("EffectDuration") : Entry.USUAL));
        }
        return new SuspiciousStewEffects(out);
    }

    ListTag save() {
        ListTag out = new ListTag();
        for (Entry e : effects) {
            CompoundTag c = new CompoundTag();
            c.putInt("EffectId", MobEffect.getId(e.effect.value()));
            ForgeHooks.saveMobEffect(c, "forge:effect_id", e.effect.value());
            c.putInt("EffectDuration", e.duration);
            out.add(c);
        }
        return out;
    }

    public record Entry(Holder<MobEffect> effect, int duration) {
        static final int USUAL = 160;
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(MobEffectCodecs.EFFECT.fieldOf("id").forGetter(Entry::effect),
                Codec.INT.optionalFieldOf("duration", USUAL).forGetter(Entry::duration)).apply(i, Entry::new));

        public MobEffectInstance createEffectInstance() {
            return new MobEffectInstance(effect.value(), duration);
        }
    }
}
