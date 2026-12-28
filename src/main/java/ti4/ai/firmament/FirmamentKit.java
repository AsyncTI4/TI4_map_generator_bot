package ti4.ai.firmament;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.ComponentAbility.Net;
import ti4.ai.component.FactionKit;
import ti4.ai.component.Worth;
import ti4.ai.secrets.SecretPhase;
import ti4.ai.secrets.SecretValue;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.model.SecretObjectiveModel;

public final class FirmamentKit implements FactionKit {

    static final String PLOT = "addFactionTokenToPlot_";
    private static final String TARGET = "plotTarget";
    private static final double FUTURE_PLOTS_PER_ROUND = 2.5;
    private static final double HERO_GAIN = 5.5;
    private static final int SPARE_GOODS = 2;
    private static final int LATE_ROUND = 5;
    private static final Map<String, Double> PLOT_VALUES =
            Map.of("enervate", 5.0, "siphon", 4.0, "extract", 3.5, "assail", 2.0, "seethe", 1.5);

    @Override
    public List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("plot with another player's secret objective", "scoreOtherPlayersSecrets")
                        .when(Common.ability("plotsplots"))
                        .when(FirmamentKit::isScoring)
                        .when(context -> secretsToPlot(context) > 0),
                ButtonChoice.of("score another player's secret objective", "scoreOtherPsSO_")
                        .when(FirmamentKit::isScoring)
                        .scoredBy((context, secret) ->
                                canPlot(context, secret) ? Common.strongestRival(context, ownerOf(context, secret)) : 0)
                        .otherwise(ButtonChoice.DELETE)
                        .then((context, secret) -> context.memory().put(TARGET, ownerOf(context, secret))),
                ButtonChoice.of("choose the plot to play", PLOT)
                        .when(FirmamentKit::isPlotting)
                        .scoredBy((context, argument) ->
                                argument.contains("_") ? token(context, argument) : freshPlot(context, argument))
                        .then((context, argument) -> {
                            if (argument.contains("_")) context.memory().remove(TARGET);
                        }),
                ButtonChoice.of("put trade goods on The Sowing", "theSowingAddTg_")
                        .when(Common.breakthrough("firmamentbt"))
                        .scoredBy((context, amount) -> plotsInPlay(context) == 0
                                        || context.seat().getTg() - Worth.number(amount, 3) < SPARE_GOODS
                                ? 0
                                : Worth.number(amount, 0))
                        .otherwise(ButtonChoice.DELETE));
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(
                ComponentAbility.hero("Sharsiss", "firmamenthero", context -> isLate(context) ? 0.0 : HERO_GAIN),
                ComponentAbility.ability(
                        "Puppets of the Blade",
                        "puppetsoftheblade",
                        context -> context.seat().hasAbility("puppetsoftheblade") && plotsInPlay(context) > 0,
                        context -> new Net(revealValue(context), futurePlots(context))));
    }

    private static boolean isScoring(AiTurnContext context) {
        return context.game().getPhaseOfGame().toLowerCase().startsWith("status");
    }

    private static double futurePlots(AiTurnContext context) {
        return FUTURE_PLOTS_PER_ROUND * Math.max(0, LATE_ROUND - context.game().getRound());
    }

    private static boolean isLate(AiTurnContext context) {
        return context.game().getRound() >= LATE_ROUND;
    }

    private static boolean isPlotting(AiTurnContext context) {
        return context.memory().has(TARGET)
                || Common.resolving("componentActionRes_leader_firmamenthero").test(context);
    }

    private static long secretsToPlot(AiTurnContext context) {
        return context.game().getRealPlayers().stream()
                .filter(other -> other != context.seat())
                .flatMap(other -> other.getSecretsScored().keySet().stream())
                .filter(secret -> canPlot(context, secret))
                .count();
    }

    static boolean canPlot(AiTurnContext context, String secret) {
        SecretObjectiveModel model = Mapper.getSecretObjective(secret);
        return model != null
                && SecretPhase.of(secret) == SecretPhase.STATUS
                && !context.game().getRevealedPublicObjectives().containsKey("(Plotted) " + model.getName())
                && plotsInPlay(context) < context.seat().getPlotCards().size()
                && SecretValue.meetsThreshold(context.game(), context.seat(), secret);
    }

    private static String ownerOf(AiTurnContext context, String secret) {
        return context.game().getRealPlayers().stream()
                .filter(other -> other != context.seat())
                .filter(other -> other.getSecretsScored().containsKey(secret))
                .map(Player::getFaction)
                .findFirst()
                .orElse("");
    }

    private static double freshPlot(AiTurnContext context, String plot) {
        return puppets(context.seat(), plot).isEmpty() ? PLOT_VALUES.getOrDefault(plot, 1.0) : 0;
    }

    private static double token(AiTurnContext context, String argument) {
        String faction = StringUtils.substringAfter(argument, "_");
        return context.memory()
                .get(TARGET)
                .map(target -> target.equals(faction) ? 1.0 : 0.0)
                .orElseGet(() -> Common.strongestRival(context, faction));
    }

    private static List<String> puppets(Player seat, String plot) {
        return Objects.requireNonNullElse(seat.getPuppetedFactionsForPlot(plot), List.of());
    }

    private static long plotsInPlay(AiTurnContext context) {
        return context.seat().getPlotCards().keySet().stream()
                .filter(plot -> !puppets(context.seat(), plot).isEmpty())
                .count();
    }

    static double revealValue(AiTurnContext context) {
        double plots = context.seat().getPlotCards().keySet().stream()
                .filter(plot -> !puppets(context.seat(), plot).isEmpty())
                .mapToDouble(plot -> PLOT_VALUES.getOrDefault(plot, 1.0))
                .sum();
        return plots + context.seat().getBreakthroughTGs("firmamentbt");
    }
}
