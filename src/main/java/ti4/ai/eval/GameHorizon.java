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

    private static final String LAST_ROUND_GUARD = "gameHorizon.lastRoundChance";
    private static final ThreadLocal<Boolean> JUDGING_LAST_ROUND = ThreadLocal.withInitial(() -> false);

    private static final int DEFAULT_VICTORY_POINTS = 10;
    private static final double LEADER_POINTS_PER_ROUND = 2.0;
    private static final int END_GAP = 4;
    private static final int LAST_ROUND_POINT_GAP = 7;
    private static final String STATUS_HOMEWORK_PHASE = "statusHomework";
    private static final String AGENDA_PHASE_PREFIX = "agenda";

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

    public static double lastRoundChance(Game game, Player viewer) {
        if (viewer == null || game.getVp() <= 0 || statusScoringDone(game)) return 0;
        if (goal(game) - leaderPoints(game) > LAST_ROUND_POINT_GAP) return 0;
        if (Reentry.cutsShort(LAST_ROUND_GUARD, JUDGING_LAST_ROUND.get())) return 0;
        JUDGING_LAST_ROUND.set(true);
        Reentry.enter(LAST_ROUND_GUARD);
        try {
            double nobodyFinishes = 1;
            for (Player player : game.getRealPlayers()) {
                nobodyFinishes *= 1 - WinOdds.reachesGoal(game, viewer, player);
            }
            return 1 - nobodyFinishes;
        } finally {
            JUDGING_LAST_ROUND.set(false);
            Reentry.exit(LAST_ROUND_GUARD);
        }
    }

    public static boolean likelyLastRound(Game game, Player viewer) {
        return lastRoundChance(game, viewer) >= WinOdds.MAJORITY;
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

    private static boolean statusScoringDone(Game game) {
        String phase = game.getPhaseOfGame();
        if (phase == null) return false;
        return STATUS_HOMEWORK_PHASE.equalsIgnoreCase(phase)
                || phase.toLowerCase().startsWith(AGENDA_PHASE_PREFIX);
    }
}
