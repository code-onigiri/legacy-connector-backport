package lcsub;

import static org.junit.Assert.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class MixinAdaptersTest {
    private static final String MIXIN = "org.kylebeep.legacyconnector.mixin.CameraHook1122r8AMixin";
    private static final String OPERATION = "com.llamalad7.mixinextras.injector.wrapoperation.Operation";
    private static final String WRAP = "com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation";
    private static final String AT = "org.spongepowered.asm.mixin.injection.At";
    private static final String INPUT = """
            package org.kylebeep.legacyconnector.mixin;
            import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
            import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
            import com.llamalad7.mixinextras.sugar.Local;
            import net.minecraft.client.Camera;
            import net.minecraft.world.entity.Entity;
            import org.spongepowered.asm.mixin.Mixin;
            import org.spongepowered.asm.mixin.injection.At;
            @Mixin(Camera.class)
            public abstract class CameraHook1122r8AMixin {
                @WrapOperation(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;move(FFF)V", ordinal = 0), require = 0)
                private void legacyconnector$coremodCameraOffset(Camera camera, float zoom, float dy, float dx, Operation<Void> original,
                        @Local(argsOnly = true) Entity entity, @Local(argsOnly = true, ordinal = 1) boolean mirrored, @Local(argsOnly = true) float partialTick) {
                    float[] move = CoremodSitesR8A1122.cameraMove(entity, partialTick, mirrored, zoom, dy, dx);
                    if (move != null) {
                        original.call(camera, move[0], move[1], move[2]);
                        return;
                    }
                    original.call(camera, zoom, dy, dx);
                }
                private void anotherHandler(Camera camera, float zoom, float dy, float dx, Operation<Void> original) {
                    original.call(camera, zoom, dy, dx);
                }
            }
            """;

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private Path src;

    @Before
    public void upstreamTypes() throws IOException {
        src = tmp.newFolder().toPath();
        stub("net.minecraft.client.Camera", "class Camera {}");
        stub("net.minecraft.client.OtherCamera", "class OtherCamera {}");
        stub("net.minecraft.world.entity.Entity", "class Entity {}");
        stub("org.spongepowered.asm.mixin.Mixin", "@interface Mixin { Class<?>[] value(); }");
        stub(AT, "@interface At { String value(); String target(); int ordinal(); }");
        stub(WRAP, "@interface WrapOperation { String method(); " + AT + " at(); int require(); }");
        stub(OPERATION, "interface Operation<R> { R call(Object... args); }");
        stub("com.llamalad7.mixinextras.sugar.Local", "@interface Local { boolean argsOnly(); int ordinal() default 0; }");
        stub("org.kylebeep.legacyconnector.mixin.CoremodSitesR8A1122",
                "class CoremodSitesR8A1122 { public static float[] cameraMove(net.minecraft.world.entity.Entity e, float f, boolean b, float x, float y, float z) { return null; } }");
    }

    @Test
    public void widensHandlerButNotSiblingAndBoxesDoublesForOperation() throws IOException {
        String changed = rewrite(MIXIN, INPUT.replace("float dx, Operation", "float dx, /* keep */ Operation"));
        assertTrue(changed.contains("Camera;move(DDD)V"));
        assertTrue(changed.contains("Camera camera, double zoom, double dy, double dx, /* keep */ Operation<Void> original"));
        assertTrue(changed.contains("cameraMove(entity, partialTick, mirrored, (float) zoom, (float) dy, (float) dx)"));
        assertTrue(changed.contains("original.call(camera, (double) move[0], (double) move[1], (double) move[2])"));
        assertTrue(changed.contains("private void anotherHandler(Camera camera, float zoom, float dy, float dx, /* keep */ Operation<Void> original)"));
    }

    @Test
    public void ignoresDifferentMixinOwnerOrInjectorShape() throws IOException {
        String unrelated = INPUT.replace("CameraHook1122r8AMixin", "UnrelatedMixin");
        assertEquals(unrelated, rewrite(MIXIN.replace("CameraHook1122r8AMixin", "UnrelatedMixin"), unrelated));
        untouched(INPUT.replace("@Mixin(Camera.class)", "@Mixin(net.minecraft.client.OtherCamera.class)"));
        untouched(INPUT.replace("move(FFF)V", "move(FFD)V"));
        untouched(INPUT.replace("ordinal = 0", "ordinal = 1"));
        untouched(INPUT.replace("method = \"setup\"", "method = \"tick\""));
    }

    @Test
    public void ignoresDifferentHandlerOrOperationShape() throws IOException {
        untouched(INPUT.replace("legacyconnector$coremodCameraOffset", "legacyconnector$otherCameraOffset"));
        untouched(INPUT.replace("Operation<Void>", "Operation<Integer>"));
        untouched(INPUT.replace("original.call(camera, move[0], move[1], move[2])", "original.call(camera, move[0], move[2], move[1])"));
        untouched(INPUT.replace("original.call(camera, move[0], move[1], move[2]);", "original.call(camera, move[0], move[1], move[2]); original.call(camera, zoom, dy, dx);"));
        untouched(INPUT.replace("float[] move", "float unexpected = zoom; float[] move"));
        stub("org.kylebeep.legacyconnector.mixin.Operation", "interface Operation<R> { R call(Object... args); }");
        untouched(INPUT.replace("import " + OPERATION + ";", ""));
    }

    private void untouched(String input) throws IOException {
        assertEquals(input, rewrite(MIXIN, input));
    }

    private void stub(String qualified, String declaration) throws IOException {
        write(qualified, "package " + qualified.substring(0, qualified.lastIndexOf('.')) + "; public " + declaration);
    }

    private Path write(String qualified, String input) throws IOException {
        Path file = src.resolve(qualified.replace('.', '/') + ".java");
        Files.createDirectories(file.getParent());
        Files.writeString(file, input);
        return file;
    }

    private String rewrite(String qualified, String input) throws IOException {
        Path file = write(qualified, input);
        TypedRewriter pass = new TypedRewriter(new TypedRules(), MixinAdapters.read(Path.of("../port/rules/mixin-adapters.txt")),
                name -> name, name -> false, name -> false);
        Path errors = src.resolve("errors.txt");
        Map<Path, String> changed = pass.rewrite(java.util.List.of(file), src, "", errors);
        assertEquals(Files.readString(errors), 0, pass.errors);
        return changed.getOrDefault(file, input);
    }
}
