package dev.modding.legacyconnector.host.jei;

import net.minecraft.client.gui.screens.Screen;

/** The properties of a screen under their names in JEI 19. */
public interface IGuiProperties extends mezz.jei.api.gui.handlers.IGuiProperties {
    Class<? extends Screen> screenClass();

    int guiLeft();

    int guiTop();

    int guiXSize();

    int guiYSize();

    int screenWidth();

    int screenHeight();

    @Override
    default Class<? extends Screen> getScreenClass() {
        return screenClass();
    }

    @Override
    default int getGuiLeft() {
        return guiLeft();
    }

    @Override
    default int getGuiTop() {
        return guiTop();
    }

    @Override
    default int getGuiXSize() {
        return guiXSize();
    }

    @Override
    default int getGuiYSize() {
        return guiYSize();
    }

    @Override
    default int getScreenWidth() {
        return screenWidth();
    }

    @Override
    default int getScreenHeight() {
        return screenHeight();
    }
}
