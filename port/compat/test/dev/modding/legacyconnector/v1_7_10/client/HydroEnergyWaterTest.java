package dev.modding.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

class HydroEnergyWaterTest {
    @Test
    void theSectionsBetweenTheLevelsAreDrawnAgain() {
        assertArrayEquals(new int[] {4, 4}, HydroEnergyWater.sections(70.5F, 70.2F, -4, 19));
        assertArrayEquals(new int[] {4, 6}, HydroEnergyWater.sections(100, 65, -4, 19));
        assertArrayEquals(new int[] {4, 5}, HydroEnergyWater.sections(80, 80.5F, -4, 19), "level 80 is the top of the block at 79");
    }

    @Test
    void allOfThemWhenTheDamStartsOrStops() {
        assertArrayEquals(new int[] {-4, 19}, HydroEnergyWater.sections(0, 70, -4, 19));
        assertArrayEquals(new int[] {-4, 19}, HydroEnergyWater.sections(70, 0, -4, 19));
    }
}
