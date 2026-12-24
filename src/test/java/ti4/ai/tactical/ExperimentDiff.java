package ti4.ai.tactical;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.game.Game;
import ti4.game.Player;

// What one seat would rank first with an experiment on and with it off, on the same position. The supplier must give a
// fresh game each time, so nothing one ranking leaves behind reaches the other.
public final class ExperimentDiff {

    private static final int SHOWN = 4;

    private record Side(List<TacticalPlan> plans, Game game, Player seat) {
        String top() {
            return plans.isEmpty() ? "none" : name(plans.getFirst());
        }

        String fleet() {
            return plans.isEmpty() ? "" : plans.getFirst().withScore(0).encode();
        }

        double scoreOf(String plan) {
            return plans.stream()
                    .filter(found -> name(found).equals(plan))
                    .mapToDouble(TacticalPlan::score)
                    .findFirst()
                    .orElse(Double.NaN);
        }

        String explain(String plan) {
            String target = plan.substring(plan.indexOf(' ') + 1);
            return TacticalPlanner.explainAttack(game, seat, target)
                    .map(StrikeValue::toString)
                    .orElse("no strike on a player");
        }
    }

    private ExperimentDiff() {}

    public static String compare(Supplier<Game> position, String faction, Experiment experiment) {
        Side on = side(position.get(), faction, EnumSet.noneOf(Experiment.class));
        Side off = side(position.get(), faction, EnumSet.of(experiment));
        boolean same = on.top().equals(off.top());
        boolean sameFleet = same && on.fleet().equals(off.fleet());
        StringBuilder line = new StringBuilder(!same ? "DIFF" : sameFleet ? "SAME" : "FLEET")
                .append(" on=")
                .append(shown(on.plans()))
                .append(" off=")
                .append(shown(off.plans()));
        if (same && !sameFleet) line.append(String.format("%n    on  %s%n    off %s", on.fleet(), off.fleet()));
        if (!same) {
            for (String plan : List.of(off.top(), on.top())) {
                if (!plan.startsWith("ATTACK")) continue;
                line.append(String.format(
                        Locale.ROOT, "%n    %s on %.2f off %.2f", plan, on.scoreOf(plan), off.scoreOf(plan)));
                line.append(System.lineSeparator()).append("      on  ").append(on.explain(plan));
                line.append(System.lineSeparator()).append("      off ").append(off.explain(plan));
            }
        }
        return line.toString();
    }

    private static Side side(Game game, String faction, EnumSet<Experiment> disabled) {
        Player seat = game.getPlayerFromColorOrFaction(faction);
        AiExperiments.disable(seat, disabled);
        return new Side(TacticalPlanner.ranked(game, seat), game, seat);
    }

    private static String name(TacticalPlan plan) {
        return plan.kind() + " " + plan.target();
    }

    private static List<String> shown(List<TacticalPlan> plans) {
        return plans.stream()
                .limit(SHOWN)
                .map(plan -> String.format(Locale.ROOT, "%s %.2f", name(plan), plan.score()))
                .toList();
    }
}
