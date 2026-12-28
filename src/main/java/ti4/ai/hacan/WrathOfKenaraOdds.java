package ti4.ai.hacan;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.brain.DecisionMemo;
import ti4.ai.brain.Reentry;
import ti4.ai.eval.CombatOdds;
import ti4.ai.eval.CombatOdds.Force;
import ti4.ai.eval.DecidingSeat;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class WrathOfKenaraOdds {

    static final String FLAGSHIP = "hacan_flagship";
    private static final String BUDGETING_GUARD = "wrath.of.kenara.budgeting";
    private static final ThreadLocal<Integer> BUDGETING = ThreadLocal.withInitial(() -> 0);

    public static Force applyTo(Player player, Force force) {
        if (!aboard(player, force) || player.getTg() <= 0) return force;
        Game game = player.getGame();
        if (game == null || !AiExperiments.enabled(DecidingSeat.orSelf(game, player), Experiment.WRATH_OF_KENARA_ODDS))
            return force;
        List<Integer> caps = roundCaps(force, budget(game, player));
        return caps.isEmpty() ? force : force.boostingNearMisses(caps);
    }

    static List<Integer> roundCaps(Force force, int budget) {
        double expected = CombatOdds.expectedNearMisses(force.units());
        if (budget <= 0 || expected <= 0) return List.of();
        int spentEachRound = Math.max(1, (int) Math.ceil(expected));
        int dice = force.units().stream()
                .mapToInt(unit -> Math.max(0, unit.dice()))
                .sum();
        List<Integer> caps = new ArrayList<>();
        for (int left = budget; left > 0; left -= spentEachRound) caps.add(Math.min(left, dice));
        return caps;
    }

    static boolean aboard(Player player, Force force) {
        return player.hasUnit(FLAGSHIP) && force.units().stream().anyMatch(unit -> unit.type() == UnitType.Flagship);
    }

    private static int budget(Game game, Player player) {
        return guarded(() -> DecisionMemo.remember(
                () -> WrathOfKenaraRules.spareTradeGoods(game, player, player.getTg()),
                "wrath.of.kenara.budget",
                game,
                player,
                player.getTg(),
                List.copyOf(player.getExhaustedPlanets())));
    }

    static int guarded(IntSupplier budget) {
        if (Reentry.cutsShort(BUDGETING_GUARD, BUDGETING.get() > 0)) return 0;
        BUDGETING.set(BUDGETING.get() + 1);
        Reentry.enter(BUDGETING_GUARD);
        try {
            return budget.getAsInt();
        } finally {
            BUDGETING.set(BUDGETING.get() - 1);
            Reentry.exit(BUDGETING_GUARD);
        }
    }
}
