package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.util.ExtraCodecs;

public record Fireworks(int flightDuration, List<FireworkExplosion> explosions) {
    public static final int MAX_EXPLOSIONS = 256;
    public static final Codec<Fireworks> CODEC = RecordCodecBuilder.create(i -> i.group(ExtraCodecs.intRange(0, 255).optionalFieldOf("flight_duration", 0).forGetter(Fireworks::flightDuration),
            FireworkExplosion.CODEC.listOf().optionalFieldOf("explosions", List.of()).forGetter(Fireworks::explosions)).apply(i, Fireworks::new));

    public Fireworks {
        if (explosions.size() > MAX_EXPLOSIONS) throw new IllegalArgumentException("Got " + explosions.size() + " explosions, but maximum is " + MAX_EXPLOSIONS);
    }

    /** The tag of a rocket's explosions. */
    public static net.minecraft.nbt.CompoundTag tag(List<FireworkExplosion> explosions) {
        var list = new net.minecraft.nbt.ListTag();
        for (FireworkExplosion e : explosions) list.add(e.save());
        var out = new net.minecraft.nbt.CompoundTag();
        out.put("Explosions", list);
        return out;
    }
}
