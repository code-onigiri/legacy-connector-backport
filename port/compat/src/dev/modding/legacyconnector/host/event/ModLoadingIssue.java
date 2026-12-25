package dev.modding.legacyconnector.host.event;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.fml.ModLoader;
import net.minecraftforge.fml.ModLoadingException;
import net.minecraftforge.forgespi.language.IModInfo;

/** A problem of a mod while it loaded; 1.20.1 has exceptions for them, in a list only the loader reads. */
public record ModLoadingIssue(Severity severity, String translationKey, Throwable cause, IModInfo affectedMod) {
    public enum Severity { WARNING, ERROR }

    @SuppressWarnings("unchecked")
    public static List<ModLoadingIssue> all() {
        List<ModLoadingIssue> out = new ArrayList<>();
        try {
            for (ModLoadingException e : (List<ModLoadingException>) read(ModLoader.class, "loadingExceptions", ModLoader.get()))
                out.add(new ModLoadingIssue(Severity.ERROR, (String) read(ModLoadingException.class, "i18nMessage", e), e.getCause(), (IModInfo) read(ModLoadingException.class, "modInfo", e)));
        } catch (ReflectiveOperationException | RuntimeException e) {
            // another version of the loader: no issues are known
        }
        return out;
    }

    private static Object read(Class<?> owner, String name, Object from) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(from);
    }
}
