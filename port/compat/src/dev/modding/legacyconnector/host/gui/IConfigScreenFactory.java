package dev.modding.legacyconnector.host.gui;

import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModContainer;

/** NeoForge's extension point for a mod's config screen; 1.20.1 has a record with a function instead. */
@FunctionalInterface
public interface IConfigScreenFactory {
    Screen createScreen(ModContainer container, Screen modListScreen);

    static void register(ModContainer container, IConfigScreenFactory factory) {
        container.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> factory.createScreen(container, parent)));
    }
}
