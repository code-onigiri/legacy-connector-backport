package dev.modding.legacyconnector.host;

import net.minecraft.client.Minecraft;

/** Frame timing as 1.21.1 hands it out; 1.20.1 passes the partial tick as a bare float. */
public interface DeltaTracker {
    DeltaTracker ZERO = of(0);
    DeltaTracker ONE = of(1);

    float getGameTimeDeltaTicks();

    float getGameTimeDeltaPartialTick(boolean runsNormally);

    float getRealtimeDeltaTicks();

    static DeltaTracker of(float partialTick) {
        return new DeltaTracker() {
            @Override
            public float getGameTimeDeltaTicks() {
                return partialTick;
            }

            @Override
            public float getGameTimeDeltaPartialTick(boolean runsNormally) {
                return partialTick;
            }

            @Override
            public float getRealtimeDeltaTicks() {
                return partialTick;
            }
        };
    }

    /** 1.20.1 has no /tick freeze, so the game time runs with the real time. */
    static DeltaTracker of(Minecraft minecraft) {
        return new DeltaTracker() {
            @Override
            public float getGameTimeDeltaTicks() {
                return minecraft.getDeltaFrameTime();
            }

            @Override
            public float getGameTimeDeltaPartialTick(boolean runsNormally) {
                return minecraft.getPartialTick();
            }

            @Override
            public float getRealtimeDeltaTicks() {
                return minecraft.getDeltaFrameTime();
            }
        };
    }
}
