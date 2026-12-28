package ti4.ai.tactical;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.GameHorizon;
import ti4.ai.tactical.IncomingForces.Horizon;
import ti4.ai.tactical.IncomingForces.IncomingForce;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitType;

final class LaterStrike {

    private static final double DEFENDER_REINFORCES = 0.5;

    static final ToDoubleFunction<StrikeEstimate> SPACE_WON = StrikeEstimate::spaceWin;
    static final ToDoubleFunction<StrikeEstimate> GROUND_WON = LaterStrike::groundWon;

    private record Outlook(StrikeEstimate unreinforced, StrikeEstimate reinforced) {
        double chance(ToDoubleFunction<StrikeEstimate> success) {
            return DEFENDER_REINFORCES * success.applyAsDouble(reinforced)
                    + (1 - DEFENDER_REINFORCES) * success.applyAsDouble(unreinforced);
        }
    }

    private final Game game;
    private final Player seat;
    private final DefenseOutlook defense;
    private final Map<String, Outlook> outlooks = new HashMap<>();

    LaterStrike(Game game, Player seat, DefenseOutlook defense) {
        this.game = game;
        this.seat = seat;
        this.defense = defense;
    }

    double secretValue(Strike strike, double successNow, double secret, ToDoubleFunction<StrikeEstimate> success) {
        double now = successNow * secret;
        if (now <= 0 || successNow >= 1) return now;
        double anotherRound = GameHorizon.laterRoundsShare(game, seat, 1);
        if (anotherRound <= 0) return now;
        double chanceBurned = Math.max(
                0, waiting(strike).chance(success) - afterLosing(strike).chance(success));
        return Math.max(0, now - (1 - successNow) * anotherRound * chanceBurned * secret);
    }

    static double groundWon(StrikeEstimate estimate) {
        return estimate.spaceWin()
                * estimate.groundWins().values().stream()
                        .mapToDouble(Double::doubleValue)
                        .average()
                        .orElse(0);
    }

    private Outlook waiting(Strike strike) {
        IncomingForce own = ownNextRound(strike);
        return outlook(
                strike,
                atLeast(arrivingShips(strike, own), strike.ships()),
                atLeast(own.ground(), strike.cargo()),
                own.damaged());
    }

    private Outlook afterLosing(Strike strike) {
        IncomingForce own = ownNextRound(strike);
        return outlook(
                strike,
                without(arrivingShips(strike, own), strike.ships()),
                without(own.ground(), strike.cargo()),
                Map.of());
    }

    private IncomingForce ownNextRound(Strike strike) {
        return defense.force(seat, strike.target(), Horizon.NEXT_ROUND);
    }

    private Map<UnitType, Integer> arrivingShips(Strike strike, IncomingForce own) {
        return without(own.ships(), BoardView.ships(BoardView.space(strike.target()), seat));
    }

    private Outlook outlook(
            Strike strike,
            Map<UnitType, Integer> ships,
            Map<UnitType, Integer> ground,
            Map<UnitType, Integer> damaged) {
        String key = strike.target().getPosition() + "#" + strike.opponent().getFaction() + "#" + strike.rules() + "#"
                + ships + "#" + ground + "#" + damaged;
        Outlook known = outlooks.get(key);
        if (known != null) return known;
        UnitHolder space = BoardView.space(strike.target());
        IncomingForce theirs = defense.force(strike.opponent(), strike.target(), Horizon.NEXT_ROUND);
        Outlook found = new Outlook(
                estimate(strike, ships, ground, damaged, Map.of(), Map.of()),
                estimate(
                        strike,
                        ships,
                        ground,
                        damaged,
                        without(theirs.ships(), BoardView.ships(space, strike.opponent())),
                        without(theirs.ground(), groundInSpace(space, strike.opponent()))));
        outlooks.put(key, found);
        return found;
    }

    private StrikeEstimate estimate(
            Strike strike,
            Map<UnitType, Integer> ships,
            Map<UnitType, Integer> ground,
            Map<UnitType, Integer> damaged,
            Map<UnitType, Integer> extraShips,
            Map<UnitType, Integer> extraGround) {
        Strike later = new Strike(
                strike.target(),
                strike.opponent(),
                List.of(),
                List.of(),
                ships,
                damaged,
                ground,
                extraShips,
                extraGround,
                strike.rules(),
                Map.of());
        return StrikeEvaluator.estimate(game, seat, later);
    }

    private static Map<UnitType, Integer> groundInSpace(UnitHolder space, Player player) {
        Map<UnitType, Integer> waiting = new EnumMap<>(UnitType.class);
        BoardView.GROUND_FORCES.forEach(type -> waiting.put(type, BoardView.count(space, player, type)));
        return waiting;
    }

    private static Map<UnitType, Integer> atLeast(Map<UnitType, Integer> force, Map<UnitType, Integer> floor) {
        Map<UnitType, Integer> combined = new EnumMap<>(UnitType.class);
        combined.putAll(force);
        floor.forEach((type, count) -> combined.merge(type, count, Math::max));
        return combined;
    }

    private static Map<UnitType, Integer> without(Map<UnitType, Integer> force, Map<UnitType, Integer> gone) {
        Map<UnitType, Integer> left = new EnumMap<>(UnitType.class);
        force.forEach((type, count) -> {
            int remaining = count - gone.getOrDefault(type, 0);
            if (remaining > 0) left.put(type, remaining);
        });
        return left;
    }
}
