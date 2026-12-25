package dev.modding.legacyconnector.loader.host;

import com.google.gson.JsonObject;
import dev.modding.legacyconnector.loader.LegacyJar;
import dev.modding.legacyconnector.loader.LegacyVersion;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** What the loader does otherwise because the game is Forge 1.20.1. */
public final class Hosted {
    private Hosted() {
    }

    /** Null for the versions the runtime on 1.20.1 has no layer for: Beta 1.7.3, and 1.13 to 1.20.1, which Forge itself reads. */
    public static LegacyJar known(LegacyJar jar) {
        LegacyVersion family = jar == null || jar.version == null ? null : jar.version.family();
        return family == LegacyVersion.V1_20_1 || family == LegacyVersion.VB1_7_3 ? null : jar;
    }

    /** The {@code pack.mcmeta} without which Forge reports missing metadata for a translated jar. */
    public static byte[] packMeta(LegacyJar jar) {
        JsonObject pack = new JsonObject();
        pack.addProperty("description", "Legacy Connector resources for " + jar.fileName());
        pack.addProperty("pack_format", 15);
        pack.addProperty("forge:server_data_pack_format", 12);
        JsonObject root = new JsonObject();
        root.add("pack", pack);
        return root.toString().getBytes(StandardCharsets.UTF_8);
    }

    /** Puts the mod's event bus and its container on the stack; 1.20.1 hands neither to the constructor of a mod. */
    public static void busAndContainer(MethodVisitor mv) {
        String java = "net/minecraftforge/fml/javafmlmod/FMLJavaModLoadingContext", loading = "net/minecraftforge/fml/ModLoadingContext";
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, java, "get", "()L" + java + ";", false);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, java, "getModEventBus", "()Lnet/minecraftforge/eventbus/api/IEventBus;", false);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, loading, "get", "()L" + loading + ";", false);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, loading, "getActiveContainer", "()Lnet/minecraftforge/fml/ModContainer;", false);
    }

    /** Forge's jar in a production launch: {@code <libraryDirectory>/net/minecraftforge/forge/<mc>-<forge>/forge-<mc>-<forge>-universal.jar}. */
    public static Path forgeJar() {
        try {
            String dir = System.getProperty("libraryDirectory");
            if (dir == null) return null;
            String version = net.minecraftforge.fml.loading.FMLLoader.versionInfo().mcAndForgeVersion();
            Path jar = Path.of(dir, "net", "minecraftforge", "forge", version, "forge-" + version + "-universal.jar");
            return Files.isRegularFile(jar) ? jar : null;
        } catch (LinkageError | RuntimeException e) {
            return null;
        }
    }
}
