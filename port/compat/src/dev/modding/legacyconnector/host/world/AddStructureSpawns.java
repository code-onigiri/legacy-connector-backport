package dev.modding.legacyconnector.host.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.common.world.ModifiableStructureInfo;
import net.minecraftforge.common.world.StructureModifier;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/** Adds mobs to those that spawn in structures. NeoForge has this kind of structure modifier; Forge 1.20.1 only has the one that does nothing. */
public record AddStructureSpawns(HolderSet<Structure> structures, List<SpawnerData> spawners) implements StructureModifier {
    public static final Codec<AddStructureSpawns> CODEC = RecordCodecBuilder.create(i -> i.group(
            RegistryCodecs.homogeneousList(Registries.STRUCTURE, Structure.DIRECT_CODEC).fieldOf("structures").forGetter(AddStructureSpawns::structures),
            Codec.either(SpawnerData.CODEC.listOf(), SpawnerData.CODEC).xmap(e -> e.map(l -> l, List::of),
                    l -> l.size() == 1 ? com.mojang.datafixers.util.Either.<List<SpawnerData>, SpawnerData>right(l.get(0)) : com.mojang.datafixers.util.Either.left(l))
                    .fieldOf("spawners").forGetter(AddStructureSpawns::spawners)).apply(i, AddStructureSpawns::new));

    public static void register(RegisterEvent event) {
        event.register(ForgeRegistries.Keys.STRUCTURE_MODIFIER_SERIALIZERS, new ResourceLocation("legacyconnector", "add_spawns"), () -> CODEC);
    }

    @Override
    public void modify(Holder<Structure> structure, Phase phase, ModifiableStructureInfo.StructureInfo.Builder builder) {
        if (phase != Phase.ADD || !structures.contains(structure)) return;
        for (SpawnerData s : spawners) builder.getStructureSettings().getOrAddSpawnOverrides(s.type.getCategory()).addSpawn(s);
    }

    @Override
    public Codec<? extends StructureModifier> codec() {
        return CODEC;
    }
}
