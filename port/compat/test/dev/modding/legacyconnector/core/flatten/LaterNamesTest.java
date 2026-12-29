package dev.modding.legacyconnector.core.flatten;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Upstream's table of later names is one of 1.21.1; every name in it has to exist in 1.20.1. */
class LaterNamesTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.minecraftforge.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.minecraftforge.api.distmarker.Dist.DEDICATED_SERVER);
        net.minecraftforge.fml.loading.LoadingModList.of(List.of(), List.of(), null);
        SharedConstants.tryDetectVersion();
        // the registries alone: Forge's network, which the whole bootstrap starts too, needs its event transformers
        for (var field : Bootstrap.class.getDeclaredFields()) {
            if (field.getType() != boolean.class) continue;
            field.setAccessible(true);
            field.set(null, true);
        }
        Class.forName("net.minecraft.core.registries.BuiltInRegistries");
        Class.forName("net.minecraft.world.level.block.Blocks");
        Class.forName("net.minecraft.world.item.Items");
    }

    @Test
    void everyLaterNameIsOneOfThisVersion() {
        List<String> missing = new ArrayList<>();
        for (String name : VanillaFlattening.LATER_NAMES.values()) {
            var id = new ResourceLocation(name);
            if (!BuiltInRegistries.ITEM.containsKey(id) && !BuiltInRegistries.BLOCK.containsKey(id)) missing.add(name);
        }
        assertEquals(List.of(), missing);
    }

    @Test
    void tallGrassKeepsItsItem() {
        String name = VanillaFlattening.upgradedItem("minecraft:tallgrass", 1);
        assertEquals("minecraft:grass", name);
        assertTrue(BuiltInRegistries.ITEM.containsKey(new ResourceLocation(name)));
    }
}
