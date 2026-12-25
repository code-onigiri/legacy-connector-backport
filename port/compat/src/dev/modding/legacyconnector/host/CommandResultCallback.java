package dev.modding.legacyconnector.host;

import net.minecraft.commands.CommandSourceStack;

@FunctionalInterface
public interface CommandResultCallback {
    void onResult(boolean success, int result);

    static CommandSourceStack on(CommandSourceStack source, CommandResultCallback callback) {
        return source.withCallback((context, success, result) -> callback.onResult(success, result));
    }
}
