package ti4.ai.eval;

import java.util.function.DoubleSupplier;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.brain.Reentry;
import ti4.ai.scoring.WinOdds;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
public class GameHorizon {

    private static final int DEFAULT_VICTORY_POINTS = 10;
    private static final double LEADER_POINTS_PER_ROUND = 2.0;
    private static final int END_GAP = 4;
    private static final int LAST_ROUND_POINT_GAP = 7;
    private static final double BEYOND_HORIZON_ROUND_SHARE = 0.5;
    private static final String STATUS_HOMEWORK_PHASE = "statusHomework";
    private static final String STATUS_SCORING_PHASE = "statusScoring";
    private static final String AGENDA_PHASE_PREFIX = "agenda";
    private static final ThreadLocal<Boolean> PRICING_LAST_ROUND = ThreadLocal.withInitial(() -> false);
    private static final ThreadLocal<Integer> WEIGHING_LAST_ROUND = ThreadLocal.withInitial(() -> 0);
    private static final String WEIGHING_LAST_ROUND_GUARD = "horizon.lastRoundChance";

    public static int goal(Game game) {
        return game.getVp() > 0 ? game.getVp() : DEFAULT_VICTORY_POINTS;
    }

    public static int leaderPoints(Game game) {
        return game.getRealPlayers().stream()
                .mapToInt(Player::getTotalVictoryPoints)
                .max()
                .orElse(0);
    }

    public static int highestOtherPoints(Game game, Player seat) {
        return game.getRealPlayers().stream()
                .filter(other -> other != seat)
                .mapToInt(Player::getTotalVictoryPoints)
                .max()
                .orElse(0);
    }

    public static int lateRound(Game game) {
        return (int) Math.ceil(goal(game) / 2.0);
    }

    public static boolean endInSight(Game game) {
        return game.getRound() >= lateRound(game) || leaderPoints(game) >= goal(game) - END_GAP;
    }

    public static int roundsBeforeEnd(Game game) {
        int pointsToEndInSight = goal(game) - END_GAP - leaderPoints(game);
        int untilPointsDo = (int) Math.ceil(pointsToEndInSight / LEADER_POINTS_PER_ROUND);
        return Math.max(0, Math.min(lateRound(game) - game.getRound(), untilPointsDo));
    }

    public static int roundsLeft(Game game) {
        double pointsToGo = Math.max(0, goal(game) - leaderPoints(game));
        return Math.max(1, (int) Math.ceil(pointsToGo / LEADER_POINTS_PER_ROUND));
    }

    public static double laterRoundsShare(Game game, Player viewer, int laterRounds) {
        if (laterRounds <= 0) return 1;
        return laterRoundsShare(game, laterRounds, lastRoundChance(game, viewer));
    }

    public static double laterRoundsShare(Game game, int laterRounds, double lastRoundChance) {
        if (laterRounds <= 0) return 1;
        int beyond = laterRounds - (roundsLeft(game) - 1);
        return (1 - lastRoundChance) * Math.pow(BEYOND_HORIZON_ROUND_SHARE, Math.max(0, beyond));
    }

    public static double lastRoundChance(Game game, Player viewer) {
        if (viewer == null || game.getVp() <= 0 || statusScoringDone(game)) return 0;
        if (goal(game) - leaderPoints(game) > LAST_ROUND_POINT_GAP) return 0;
        if (Reentry.cutsShort(WEIGHING_LAST_ROUND_GUARD, WEIGHING_LAST_ROUND.get() > 0)) return 0;
        WEIGHING_LAST_ROUND.set(WEIGHING_LAST_ROUND.get() + 1);
        Reentry.enter(WEIGHING_LAST_ROUND_GUARD);
        try {
            double nobodyFinishes = 1;
            for (Player player : game.getRealPlayers()) {
                nobodyFinishes *= 1 - WinOdds.reachesGoal(game, viewer, player);
            }
            return 1 - nobodyFinishes;
        } finally {
            WEIGHING_LAST_ROUND.set(WEIGHING_LAST_ROUND.get() - 1);
            Reentry.exit(WEIGHING_LAST_ROUND_GUARD);
        }
    }

    public static boolean likelyLastRound(Game game, Player viewer) {
        return lastRoundChance(game, viewer) >= WinOdds.MAJORITY;
    }

    public static boolean lastRoundScoring(Game game, Player viewer) {
        if (viewer == null || !AiExperiments.enabled(viewer, AiExperiments.Experiment.LAST_ROUND_SCORING)) return false;
        if (PRICING_LAST_ROUND.get()) return false;
        PRICING_LAST_ROUND.set(true);
        try {
            return likelyLastRound(game, viewer);
        } finally {
            PRICING_LAST_ROUND.set(false);
        }
    }

    public static double statusPhaseChance(Game game, Player viewer) {
        if (viewer == null || game.getVp() <= 0 || actionPhaseOver(game)) return 1;
        double nobodyFinishes = 1;
        for (Player rival : game.getRealPlayers()) {
            if (rival == viewer || rival.isNeutral() || rival.isEliminated()) continue;
            nobodyFinishes *= 1 - WinOdds.of(game, viewer, rival).duringAction();
        }
        return nobodyFinishes;
    }

    public static double statusPointShare(Game game, Player viewer) {
        if (!lastRoundScoring(game, viewer)) return 1;
        PRICING_LAST_ROUND.set(true);
        try {
            return statusPhaseChance(game, viewer);
        } finally {
            PRICING_LAST_ROUND.set(false);
        }
    }

    public static double applyFutureBonus(Game game, Player viewer, DoubleSupplier bonus) {
        if (gatesFuture(viewer) && likelyLastRound(game, viewer)) return 0;
        return bonus.getAsDouble();
    }

    public static double applyFutureBonus(Game game, Player viewer, double bonus) {
        return applyFutureBonus(game, viewer, () -> bonus);
    }

    private static boolean gatesFuture(Player viewer) {
        return viewer != null && AiExperiments.enabled(viewer, AiExperiments.Experiment.LAST_ROUND_FUTURE);
    }

    private static boolean actionPhaseOver(Game game) {
        return STATUS_SCORING_PHASE.equalsIgnoreCase(game.getPhaseOfGame()) || statusScoringDone(game);
    }

    private static boolean statusScoringDone(Game game) {
        String phase = game.getPhaseOfGame();
        if (phase == null) return false;
        return STATUS_HOMEWORK_PHASE.equalsIgnoreCase(phase)
                || phase.toLowerCase().startsWith(AGENDA_PHASE_PREFIX);
    }
}
