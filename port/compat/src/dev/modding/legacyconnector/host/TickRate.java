package dev.modding.legacyconnector.host;

import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** 1.21.1's tick rate manager of a server: the length of a tick, a frozen world and its single steps ({@code TickRateMixin}). */
public final class TickRate {
    private static TickRate current;

    private final MinecraftServer server;
    private long millis = 50L;
    private int sprintUntil;
    private boolean frozen, running = true;
    private int steps;

    private TickRate(MinecraftServer server) {
        this.server = server;
    }

    public static synchronized TickRate of(MinecraftServer server) {
        if (current == null || current.server != server) current = new TickRate(server);
        return current;
    }

    public void setTickRate(float rate) {
        millis = Math.max(1L, Math.round(1000.0 / Math.max(1.0F, rate)));
    }

    public boolean requestGameToSprint(int ticks) {
        boolean sprinting = server.getTickCount() < sprintUntil;
        sprintUntil = server.getTickCount() + ticks;
        return !sprinting;
    }

    public boolean isSprinting() {
        return server.getTickCount() < sprintUntil;
    }

    public long nanosecondsPerTick() {
        return millis * 1_000_000L;
    }

    public boolean stopSprinting() {
        boolean sprinting = server.getTickCount() < sprintUntil;
        sprintUntil = 0;
        return sprinting;
    }

    public long millis() {
        return server.getTickCount() < sprintUntil ? 1L : millis;
    }

    public boolean isFrozen() {
        return frozen;
    }

    public void setFrozen(boolean frozen) {
        this.frozen = frozen;
    }

    public boolean isSteppingForward() {
        return steps > 0;
    }

    public boolean stepGameIfPaused(int ticks) {
        if (!frozen) return false;
        steps = ticks;
        return true;
    }

    /** At the start of each server tick. */
    public void beginTick() {
        running = !frozen || steps > 0;
        if (steps > 0) steps--;
    }

    /** One tick of a level: the whole of it, or while the world is frozen only chunk loading and the players. */
    public void tickLevel(ServerLevel level, BooleanSupplier hasTime, Runnable tick) {
        if (running) {
            tick.run();
            return;
        }
        level.getChunkSource().tick(hasTime, false);
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (!player.isPassenger() && !player.isRemoved()) level.guardEntityTick(level::tickNonPassenger, player);
        }
        level.entityManager.tick();
    }
}
