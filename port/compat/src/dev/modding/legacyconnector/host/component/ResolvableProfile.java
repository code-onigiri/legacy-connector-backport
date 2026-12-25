package dev.modding.legacyconnector.host.component;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.ExtraCodecs;

public record ResolvableProfile(Optional<String> name, Optional<UUID> id, PropertyMap properties) {
    private static final Codec<ResolvableProfile> FULL = RecordCodecBuilder.create(i -> i.group(playerName().optionalFieldOf("name").forGetter(ResolvableProfile::name),
            UUIDUtil.CODEC.optionalFieldOf("id").forGetter(ResolvableProfile::id),
            ExtraCodecs.PROPERTY_MAP.optionalFieldOf("properties", new PropertyMap()).forGetter(ResolvableProfile::properties)).apply(i, ResolvableProfile::new));
    public static final Codec<ResolvableProfile> CODEC = Codec.either(FULL, playerName()).xmap(e -> e.map(p -> p,
            name -> new ResolvableProfile(Optional.of(name), Optional.empty(), new PropertyMap())), Either::left);

    public ResolvableProfile(GameProfile profile) {
        this(Optional.ofNullable(profile.getName()).filter(n -> !n.isEmpty()), Optional.ofNullable(profile.getId()), profile.getProperties());
    }

    public static ResolvableProfile of(GameProfile profile) {
        return profile == null ? null : new ResolvableProfile(profile);
    }

    public static GameProfile profile(ResolvableProfile profile) {
        return profile == null ? null : profile.gameProfile();
    }

    private static Codec<String> playerName() {
        return ExtraCodecs.validate(ExtraCodecs.sizeLimitedString(0, 16), name -> name.chars().allMatch(c -> c > 32 && c < 127) ? DataResult.success(name)
                : DataResult.error(() -> "Player name contained disallowed characters: '" + name + "'"));
    }

    /** With a random id where there is none, as the profile of 1.20.1 needs an id or a name. */
    public GameProfile gameProfile() {
        GameProfile out = new GameProfile(id.orElse(name.isEmpty() ? net.minecraft.Util.NIL_UUID : null), name.orElse(null));
        out.getProperties().putAll(properties);
        return out;
    }

    public boolean isResolved() {
        return !properties.isEmpty() || id.isPresent() == name.isPresent();
    }

    static ResolvableProfile load(Tag tag) {
        if (!(tag instanceof CompoundTag c)) return new ResolvableProfile(Optional.of(tag.getAsString()).filter(n -> !n.isEmpty()), Optional.empty(), new PropertyMap());
        PropertyMap properties = new PropertyMap();
        CompoundTag all = c.getCompound("Properties");
        for (String key : all.getAllKeys()) {
            ListTag list = all.getList(key, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag p = list.getCompound(i);
                properties.put(key, new Property(key, p.getString("Value"), p.contains("Signature", Tag.TAG_STRING) ? p.getString("Signature") : null));
            }
        }
        return new ResolvableProfile(Optional.of(c.getString("Name")).filter(n -> !n.isEmpty()), c.hasUUID("Id") ? Optional.of(c.getUUID("Id")) : Optional.empty(), properties);
    }

    CompoundTag save() {
        CompoundTag out = new CompoundTag();
        name.ifPresent(n -> out.putString("Name", n));
        id.ifPresent(i -> out.putUUID("Id", i));
        CompoundTag all = new CompoundTag();
        for (String key : properties.keySet()) {
            ListTag list = new ListTag();
            for (Property p : properties.get(key)) {
                CompoundTag c = new CompoundTag();
                c.putString("Value", p.getValue());
                if (p.hasSignature()) c.putString("Signature", p.getSignature());
                list.add(c);
            }
            all.put(key, list);
        }
        if (!all.isEmpty()) out.put("Properties", all);
        return out;
    }

    /** The properties of this authlib only equal themselves. */
    @Override
    public boolean equals(Object o) {
        return o instanceof ResolvableProfile p && save().equals(p.save());
    }

    @Override
    public int hashCode() {
        return save().hashCode();
    }
}
