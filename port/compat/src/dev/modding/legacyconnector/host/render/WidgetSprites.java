package dev.modding.legacyconnector.host.render;

import net.minecraft.resources.ResourceLocation;

/** The sprites of a widget by its state. */
public record WidgetSprites(ResourceLocation enabled, ResourceLocation disabled, ResourceLocation enabledFocused, ResourceLocation disabledFocused) {
    public WidgetSprites(ResourceLocation enabled, ResourceLocation focused) {
        this(enabled, enabled, focused, focused);
    }

    public WidgetSprites(ResourceLocation enabled, ResourceLocation disabled, ResourceLocation focused) {
        this(enabled, disabled, focused, disabled);
    }

    public ResourceLocation get(boolean isEnabled, boolean isFocused) {
        return isEnabled ? isFocused ? enabledFocused : enabled : isFocused ? disabledFocused : disabled;
    }
}
