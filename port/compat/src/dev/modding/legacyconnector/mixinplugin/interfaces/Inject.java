package dev.modding.legacyconnector.mixinplugin.interfaces;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Stands in for Mixin's own annotation of this name in mixins on an interface. The Mixin of Forge 1.20.1 (0.8.5) refuses injectors there, so
 * {@link InterfaceInjectors} applies these. The conversion changes the import.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.CLASS)
public @interface Inject {
    String[] method();

    /** {@code HEAD} and {@code RETURN} only. */
    At[] at();

    boolean cancellable() default false;

    int require() default 1;
}
