package ti4.ai.scoring;

import java.util.List;
import java.util.OptionalInt;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.brain.DecisionMemo;
import ti4.ai.brain.StrategyCard;
import ti4.ai.eval.DecidingSeat;
import ti4.ai.eval.FractureCampaign;
import ti4.ai.secrets.SecretOdds;
import ti4.ai.secrets.SecretValue;
import ti4.ai.tactical.StyxTake;
import ti4.ai.trace.Thinking;
import ti4.ai.yin.DannelPlan;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Helper;

@UtilityClass
public class WinRace {

    private static final String ACTION_PHASE = "action";
    private static final int IMMEDIATELY = -1;
    static final int DURING_ACTION_PHASE = 0;
    private static final int LEADERSHIP_TOKENS = 3;
    private static final int MECATOL_POINT = 1;
    private static final int STYX_POINT = 1;

    public static List<Player> winnersBefore(Game game, Player seat) {
        if (game.isFowMode() || game.getVp() <= 0 || !ACTION_PHASE.equalsIgnoreCase(game.getPhaseOfGame())) {
            return List.of();
        }
        return DecisionMemo.remember(() -> computeWinnersBefore(game, seat), "win.race", seat, game.getRound());
    }

    public static OptionalInt seatFinish(Game game, Player seat) {
        return weighsFeasibility(seat) ? finish(game, seat, ownSecret(game, seat)) : finish(game, seat);
    }

    private static List<Player> computeWinnersBefore(Game game, Player seat) {
        try (Thinking.Span timing = Thinking.measure("winRace.winners")) {
            boolean feasible = weighsFeasibility(seat);
            OptionalInt mine = seatFinish(game, seat);
            return game.getRealPlayers().stream()
                    .filter(other -> other != seat && !other.isEliminated())
                    .filter(other ->
                            feasible ? likelyFirst(game, seat, other, mine) : finishesFirst(finish(game, other), mine))
                    .toList();
        }
    }

    private static boolean likelyFirst(Game game, Player seat, Player rival, OptionalInt mine) {
        return WinOdds.finishesBefore(game, seat, rival, mine) >= WinOdds.MAJORITY;
    }

    static int statusFinish(Player player) {
        return 1 + player.getInitiative();
    }

    private static Boost ownSecret(Game game, Player seat) {
        boolean knowsHand = DecidingSeat.knowsHandOf(seat);
        int secret =
                knowsHand && SecretValue.bestScorableStatusSecret(game, seat).isPresent() ? 1 : 0;
        return new Boost(0, 0, 0, false, secret);
    }

    public static boolean winsWithReserve(Game game, Player seat, String reservedId) {
        OptionalInt mine = finish(game, seat, ownSecret(game, seat), reservedId);
        return winnersBefore(game, seat).stream().noneMatch(rival -> likelyFirst(game, seat, rival, mine));
    }

    private static boolean finishesFirst(OptionalInt theirs, OptionalInt mine) {
        return theirs.isPresent() && (mine.isEmpty() || theirs.getAsInt() < mine.getAsInt());
    }

    public record Boost(
            int immediatePoints, int actionPoints, int extraPublic, boolean takesMecatol, int statusSecret) {

        public static final Boost NONE = new Boost(0, 0, 0, false, 0);

        public Boost(int immediatePoints, int actionPoints, int extraPublic, boolean takesMecatol) {
            this(immediatePoints, actionPoints, extraPublic, takesMecatol, 0);
        }
    }

    static OptionalInt finish(Game game, Player player) {
        return finish(game, player, Boost.NONE);
    }

    public static OptionalInt finish(Game game, Player player, Boost boost) {
        return finish(game, player, boost, null);
    }

    private static OptionalInt finish(Game game, Player player, Boost boost, String reservedId) {
        boolean byWindow = PublicScoringPlan.scoresByWindow(DecidingSeat.orSelf(game, player));
        OptionalInt finish = finish(game, player, boost, reservedId, byWindow);
        if (ScoringWindowsShadow.watching()) {
            boolean differs = !finish.equals(finish(game, player, boost, reservedId, !byWindow));
            ScoringWindowsShadow.compared("WinRace.finish", differs);
        }
        return finish;
    }

    private static OptionalInt finish(Game game, Player player, Boost boost, String reservedId, boolean byWindow) {
        int missing = game.getVp() - player.getTotalVictoryPoints() - boost.immediatePoints();
        if (missing <= 0) return OptionalInt.of(boost.immediatePoints() > 0 ? IMMEDIATELY : DURING_ACTION_PHASE);
        PublicScoringPlan.Ready ready = PublicScoringPlan.forRace(readyPublics(game, player, reservedId), byWindow);
        if (boost.extraPublic() > 0) ready = ready.withFree(boost.extraPublic());
        boolean imperial = ScoringStakes.holdsUnplayedImperial(game, player);
        boolean mecatol = player.controlsMecatol(true) || boost.takesMecatol();
        int actionBonus = boost.actionPoints() + (imperial && mecatol ? MECATOL_POINT : 0);
        int statusBonus = Math.min(1, boost.statusSecret());
        List<PublicScoringPlan.Finish> finishes = PublicScoringPlan.finishes(
                projectedWallet(game, player), ready, PublicScoringPlan.windows(game, player, byWindow));
        if (finishes.stream().anyMatch(publics -> actionBonus + publics.duringAction() >= missing)) {
            return OptionalInt.of(DURING_ACTION_PHASE);
        }
        boolean byStatus =
                finishes.stream().anyMatch(publics -> actionBonus + publics.total() + statusBonus >= missing);
        return byStatus ? OptionalInt.of(statusFinish(player)) : OptionalInt.empty();
    }

    public static Boost feared(Game game, Player viewer, Player rival, int immediatePoints) {
        int actionPoints = weighsFeasibility(viewer)
                ? styxTakePoint(game, viewer, rival)
                : (int) Math.round(SecretOdds.chanceReady(game, viewer, rival)) + styxPoint(game, rival);
        return new Boost(immediatePoints, actionPoints, 0, ScoringPaths.imperialAwaitsMecatol(game, rival));
    }

    private static int styxPoint(Game game, Player rival) {
        return FractureCampaign.dock(game, rival).isPresent() ? STYX_POINT : 0;
    }

    public static int styxTakePoint(Game game, Player viewer, Player player) {
        double take = Math.max(StyxTake.thisRound(game, player), heroStyxTake(game, viewer, player));
        return take >= WinOdds.MAJORITY ? STYX_POINT : 0;
    }

    static double heroStyxTake(Game game, Player viewer, Player rival) {
        if (!AiExperiments.enabled(viewer, AiExperiments.Experiment.YIN_STYX)) return 0;
        double win = DecisionMemo.remember(
                () -> DannelPlan.styxLandingWin(game, rival), "styx.hero", rival, game.getRound());
        return win >= WinOdds.MAJORITY ? win : 0;
    }

    public static boolean weighsFeasibility(Player seat) {
        return AiExperiments.enabled(seat, AiExperiments.Experiment.WIN_THREAT_FEASIBLE);
    }

    public static boolean canWinThisRound(Game game, Player viewer, Player player) {
        return DecisionMemo.remember(
                () -> weighsFeasibility(viewer)
                        ? WinOdds.reachesGoal(game, viewer, player) >= WinOdds.MAJORITY
                        : finish(game, player, feared(game, viewer, player, 0)).isPresent(),
                "win.canWinThisRound",
                viewer,
                player,
                game.getRound());
    }

    public static boolean finishesBefore(OptionalInt mine, OptionalInt theirs) {
        return mine.isPresent() && (theirs.isEmpty() || mine.getAsInt() < theirs.getAsInt());
    }

    private static PublicScoringPlan.Ready readyPublics(Game game, Player player, String reservedId) {
        PublicScoringPlan.Ready ready = PublicScoringPlan.ready(game, player, projectedWallet(game, player));
        if (reservedId == null || !Helper.canPlayerScorePOs(game, player)) return ready;
        PublicScoringPlan.Ready unreserved = new PublicScoringPlan.Ready(ready.free(), List.of());
        if (ObjectivePolicy.hasScored(game, player, reservedId)) return unreserved;
        return unreserved.withFree(ObjectivePolicy.victoryPoints(reservedId));
    }

    static Wallet projectedWallet(Game game, Player player) {
        Wallet now = Wallet.of(game, player);
        int gained = holdsUnplayedLeadership(game, player) ? LEADERSHIP_TOKENS : 0;
        return new Wallet(
                now.planets(),
                now.tradeGoods(),
                now.tacticTokens(),
                now.strategyTokens() + gained,
                now.tradeGoodValue(),
                now.pooling());
    }

    private static boolean holdsUnplayedLeadership(Game game, Player player) {
        return player.getSCs().stream()
                .anyMatch(card -> StrategyCard.of(game, card) == StrategyCard.LEADERSHIP
                        && !game.getPlayedSCs().contains(card));
    }
}
