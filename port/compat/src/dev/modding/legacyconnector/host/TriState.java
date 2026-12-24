package dev.modding.legacyconnector.host;

import net.minecraftforge.eventbus.api.Event;

/** NeoForge's three-valued answer; Forge 1.20.1 uses {@link Event.Result} for it. */
public enum TriState {
    TRUE, DEFAULT, FALSE;

    public boolean isTrue() {
        return this == TRUE;
    }

    public boolean isDefault() {
        return this == DEFAULT;
    }

    public boolean isFalse() {
        return this == FALSE;
    }

    public Event.Result result() {
        return switch (this) {
            case TRUE -> Event.Result.ALLOW;
            case DEFAULT -> Event.Result.DEFAULT;
            case FALSE -> Event.Result.DENY;
        };
    }

    public static TriState of(boolean value) {
        return value ? TRUE : FALSE;
    }

    public static TriState of(Event.Result result) {
        return switch (result) {
            case ALLOW -> TRUE;
            case DEFAULT -> DEFAULT;
            case DENY -> FALSE;
        };
    }
}
