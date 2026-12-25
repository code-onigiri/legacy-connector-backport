package dev.modding.legacyconnector.host.event;

import dev.modding.legacyconnector.host.world.DimensionTransition;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;

/** 1.21.1 asks where a player appears again. Forge 1.20.1 has no such question, so nobody posts this. */
public final class PlayerRespawnPositionEvent extends PlayerEvent {
    private final boolean fromEndFight;
    private final DimensionTransition original;
    private DimensionTransition transition;

    public PlayerRespawnPositionEvent(Player player, DimensionTransition transition, boolean fromEndFight) {
        super(player);
        this.original = transition;
        this.transition = transition;
        this.fromEndFight = fromEndFight;
    }

    public DimensionTransition getDimensionTransition() {
        return transition;
    }

    public void setDimensionTransition(DimensionTransition transition) {
        this.transition = transition;
    }

    public DimensionTransition getOriginalDimensionTransition() {
        return original;
    }

    public boolean isFromEndFight() {
        return fromEndFight;
    }
}
