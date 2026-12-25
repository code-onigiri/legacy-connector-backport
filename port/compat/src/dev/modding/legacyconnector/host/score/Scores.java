package dev.modding.legacyconnector.host.score;

import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Score;
import net.minecraft.world.scores.Scoreboard;

/** Questions the scoreboard of 1.21.1 answers without making a score. */
public final class Scores {
    private Scores() {
    }

    public static Score info(Scoreboard board, String holder, Objective objective) {
        return board.hasPlayerScore(holder, objective) ? board.getOrCreatePlayerScore(holder, objective) : null;
    }

    public static Score info(Scoreboard board, Entity holder, Objective objective) {
        return info(board, holder.getScoreboardName(), objective);
    }

    public static Object2IntMap<Objective> of(Scoreboard board, String holder) {
        Object2IntMap<Objective> out = new Object2IntLinkedOpenHashMap<>();
        board.getPlayerScores(holder).forEach((objective, score) -> out.put(objective, score.getScore()));
        return out;
    }
}
