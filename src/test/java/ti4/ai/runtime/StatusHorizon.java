package ti4.ai.runtime;

import ti4.discord.interactions.routing.ComponentIdEnvelope;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.StatusHelper;

// The horizon of a status-phase lookahead: the moment every seat has scored (or declined to score) its public and
// secret objectives in round R's status phase, before the next public objective is revealed. The engine only reveals
// on a separate press (reveal_stage_1/2, reveal_stage_<n>position_<k>, or reveal_stage_none when nothing is left to
// reveal), so a playout refuses those presses (revealsObjective) and stops once a refused reveal meets a settled table.
// Anything later in the round counts as an overshoot: the playout would have seen an objective the deciding seat
// cannot know yet.
final class StatusHorizon {

    private static final String REVEAL = "reveal_stage_";
    private static final String QUEUED = "Queued";

    private StatusHorizon() {}

    // Matches on the handler id, so the speaker-owned position buttons (FFCC_<faction>_reveal_stage_1position_<k>)
    // are caught as well as the plain ones.
    static boolean revealsObjective(String customId) {
        if (customId == null) return false;
        String handler = ComponentIdEnvelope.decode(customId).handlerId();
        return (handler != null && handler.startsWith(REVEAL)) || customId.startsWith(REVEAL);
    }

    // Round R's scoring is over: status scoring phase, every seat has an answer for both its public and its secret
    // objective (a score or "None", not "Queued"), both forced-order queues are empty and nothing has been revealed.
    static boolean settled(Game game, int round) {
        if (game.getRound() != round || !StatusHelper.isStatusScoring(game)) return false;
        if (revealed(game, round)) return false;
        if (hasQueue(game, "queueToScorePOs") || hasQueue(game, "queueToScoreSOs")) return false;
        for (Player player : game.getRealPlayers()) {
            if (!answered(game, player, round, "PO") || !answered(game, player, round, "SO")) return false;
        }
        return true;
    }

    // The playout went past the horizon: a later round, a later step of round R, or an objective revealed in R.
    static boolean overshot(Game game, int round) {
        if (game.getRound() > round) return true;
        if (game.getRound() < round) return false;
        if (revealed(game, round)) return true;
        String phase = game.getPhaseOfGame();
        return phase != null
                && ("statusHomework".equalsIgnoreCase(phase)
                        || phase.toLowerCase(java.util.Locale.ROOT).startsWith("agenda"));
    }

    static boolean revealed(Game game, int round) {
        return !game.getStoredValue("revealedPOInRound" + round).isEmpty();
    }

    private static boolean hasQueue(Game game, String key) {
        return game.getStoredValue(key).contains("*");
    }

    private static boolean answered(Game game, Player player, int round, String kind) {
        String answer = game.getStoredValue(player.getFaction() + "round" + round + kind);
        return !answer.isEmpty() && !QUEUED.equalsIgnoreCase(answer);
    }
}
