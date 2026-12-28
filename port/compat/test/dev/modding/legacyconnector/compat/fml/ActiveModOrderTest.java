package dev.modding.legacyconnector.compat.fml;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.function.Function;

import legacyconnector.v1_7_10.cpw.mods.fml.common.DummyModContainer;
import legacyconnector.v1_7_10.cpw.mods.fml.common.LoadController;
import legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer;
import org.junit.jupiter.api.Test;

class ActiveModOrderTest {
    private final ModContainer gregtech = new DummyModContainer();
    private final ModContainer bartworks = new DummyModContainer();
    private final ModContainer tectech = new DummyModContainer();

    @Test
    void keepsLoadOrderUntilAModReplacesTheList() {
        var mods = List.of(gregtech, bartworks);
        assertEquals(mods, new LoadController().mcc$order(mods, Function.identity()));
    }

    @Test
    void followsAListWrittenByReflectionAndLeavesUnlistedEntriesInPlace() throws Exception {
        var controller = new LoadController();
        var field = LoadController.class.getDeclaredField("activeModList");
        field.setAccessible(true);
        field.set(controller, List.of(bartworks, tectech, gregtech));
        var otherVersion = new DummyModContainer();

        assertEquals(List.of(bartworks, otherVersion, tectech, gregtech),
                controller.mcc$order(List.of(gregtech, otherVersion, bartworks, tectech), Function.identity()));
        assertEquals(List.of(bartworks, tectech, gregtech), controller.getActiveModList());
    }
}
