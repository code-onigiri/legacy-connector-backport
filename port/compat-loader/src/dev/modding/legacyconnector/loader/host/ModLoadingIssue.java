package dev.modding.legacyconnector.loader.host;

import cpw.mods.modlauncher.Launcher;
import cpw.mods.modlauncher.api.IModuleLayerManager.Layer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** A problem to show on the loading screen, as of 1.21.1. {@link CandidateLocator} hands it to the runtime as text. */
public record ModLoadingIssue(Severity severity, String translationKey, List<Object> translationArgs, Throwable cause, Path affectedPath) {
    public enum Severity {
        WARNING, ERROR
    }

    public static ModLoadingIssue warning(String key, Object... args) {
        return new ModLoadingIssue(Severity.WARNING, key, List.of(args), null, null);
    }

    public static ModLoadingIssue error(String key, Object... args) {
        return new ModLoadingIssue(Severity.ERROR, key, List.of(args), null, null);
    }

    public static List<ModLoadingIssue> loadingErrors() {
        if (Launcher.INSTANCE == null) return List.of();
        var fml = Launcher.INSTANCE.findLayerManager().flatMap(manager -> manager.getLayer(Layer.GAME))
                .flatMap(layer -> layer.findModule("fmlcore"));
        if (fml.isEmpty()) return List.of();
        List<ModLoadingIssue> issues = new ArrayList<>();
        try {
            Class<?> loader = Class.forName(fml.get(), "net.minecraftforge.fml.ModLoader");
            Class<?> exception = Class.forName(fml.get(), "net.minecraftforge.fml.ModLoadingException");
            if (loader == null || exception == null) return issues;
            var errors = loader.getDeclaredField("loadingExceptions");
            if (!errors.trySetAccessible()) return issues;
            var key = exception.getMethod("getI18NMessage");
            var args = exception.getMethod("getContext");
            for (Object issue : (List<?>) errors.get(loader.getMethod("get").invoke(null))) {
                issues.add(new ModLoadingIssue(Severity.ERROR, (String) key.invoke(issue),
                        Arrays.asList((Object[]) args.invoke(issue)), ((Throwable) issue).getCause(), null));
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            // Keep the shutdown hook's crash-report fallback when the game loader is unavailable.
        }
        return issues;
    }

    public ModLoadingIssue withCause(Throwable cause) {
        return new ModLoadingIssue(severity, translationKey, translationArgs, cause, affectedPath);
    }

    public ModLoadingIssue withAffectedPath(Path path) {
        return new ModLoadingIssue(severity, translationKey, translationArgs, cause, path);
    }

    /** The message in English: the only key of 1.21.1 in use is the one of a missing dependency, the others are texts themselves. */
    public String text() {
        if (translationKey.equals("fml.modloadingissue.missingdependency")) {
            String range = String.valueOf(translationArgs.get(2));
            String reason = translationArgs.get(4) instanceof Optional<?> o && o.isPresent() ? ". " + o.get() : "";
            return translationArgs.get(1) + " requires " + translationArgs.get(0) + (range.isBlank() || range.equals("null") ? "" : " " + range)
                    + ", which is not installed" + reason;
        }
        String text = translationKey;
        for (int i = 0; i < translationArgs.size(); i++) text = text.replace("{" + i + "}", String.valueOf(translationArgs.get(i)));
        return cause == null ? text : text + " (" + cause + ")";
    }
}
