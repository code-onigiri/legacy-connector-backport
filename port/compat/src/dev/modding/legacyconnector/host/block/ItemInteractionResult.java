package dev.modding.legacyconnector.host.block;

import net.minecraft.world.InteractionResult;

/** What a click with an item on a block came to. 1.20.1 asks a block once for both kinds of click and only knows {@link InteractionResult}. */
public enum ItemInteractionResult {
    SUCCESS, CONSUME, CONSUME_PARTIAL, PASS_TO_DEFAULT_BLOCK_INTERACTION, SKIP_DEFAULT_BLOCK_INTERACTION, FAIL;

    public static ItemInteractionResult sidedSuccess(boolean client) {
        return client ? SUCCESS : CONSUME;
    }

    /** What the block of 1.20.1 answered; it has done its interaction without an item already. */
    public static ItemInteractionResult of(InteractionResult r) {
        return switch (r) {
            case SUCCESS -> SUCCESS;
            case CONSUME -> CONSUME;
            case CONSUME_PARTIAL -> CONSUME_PARTIAL;
            case FAIL -> FAIL;
            default -> PASS_TO_DEFAULT_BLOCK_INTERACTION;
        };
    }

    public InteractionResult result() {
        return switch (this) {
            case SUCCESS -> InteractionResult.SUCCESS;
            case CONSUME -> InteractionResult.CONSUME;
            case CONSUME_PARTIAL -> InteractionResult.CONSUME_PARTIAL;
            case FAIL -> InteractionResult.FAIL;
            default -> InteractionResult.PASS;
        };
    }

    public boolean consumesAction() {
        return result().consumesAction();
    }
}
