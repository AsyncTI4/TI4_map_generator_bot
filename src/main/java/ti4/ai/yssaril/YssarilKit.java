package ti4.ai.yssaril;

import java.util.List;
import java.util.Map;
import ti4.ai.actioncards.ActionCardValue;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.ComponentAbility.Net;
import ti4.ai.component.FactionKit;
import ti4.ai.component.Worth;
import ti4.game.Player;

public final class YssarilKit implements FactionKit {

    private static final double WORTH_TAKING = 1.5;
    private static final double SCALE = 100;

    @Override
    public List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("discard its least useful card", "ac_discard_from_hand_")
                        .when(context -> context.seat().hasAbility("scheming")
                                || context.seat().hasAbility("stall_tactics"))
                        .scoredBy(YssarilKit::discard),
                ButtonChoice.of("show its least useful card to Kyver", "yssarilHeroInitialOffering_")
                        .scoredBy(YssarilKit::discard),
                ButtonChoice.of("resolve Kyver, Blade and Key", "takeAC_", "yssarilHeroRejection_")
                        .scoredBy(YssarilKit::take),
                ButtonChoice.of("look at the fullest hand", "getACFrom_")
                        .when(context -> context.seat().hasTech("mi"))
                        .scoredBy((context, faction) -> Worth.player(context.game(), faction)
                                .map(player ->
                                        player.getAcCount() + Worth.rival(context.game(), context.seat(), player))
                                .orElse(0.0)));
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(
                ComponentAbility.ability(
                        "Stall Tactics",
                        "stallTactics",
                        context -> context.seat().hasAbility("stall_tactics")
                                && context.seat().getAcCount() > 0,
                        YssarilKit::stall),
                ComponentAbility.technology(
                        "Mageon Implants", "mi", context -> Net.free(handsInPlay(context) > 0 ? Worth.CARD + 0.5 : 0)),
                ComponentAbility.hero(
                        "Kyver, Blade and Key", "yssarilhero", context -> handsInPlay(context) * (Worth.CARD + 0.3)));
    }

    private static long handsInPlay(AiTurnContext context) {
        return context.game().getRealPlayers().stream()
                .filter(player -> player != context.seat() && player.getAcCount() > 0)
                .count();
    }

    private static Net stall(AiTurnContext context) {
        double cheapest = context.seat().getActionCards().keySet().stream()
                .mapToDouble(card -> ActionCardValue.keepValue(context.game(), context.seat(), card))
                .min()
                .orElse(Worth.CARD);
        double mech = context.seat().hasUnit("yssaril_mech") ? 1.6 : 0;
        return new Net(mech + 0.01, Math.max(0, cheapest));
    }

    private static double discard(AiTurnContext context, String argument) {
        String number = argument.replaceAll("\\D.*", "");
        for (Map.Entry<String, Integer> card : context.seat().getActionCards().entrySet()) {
            if (String.valueOf(card.getValue()).equals(number)) {
                return Math.max(0.01, SCALE - ActionCardValue.keepValue(context.game(), context.seat(), card.getKey()));
            }
        }
        return 0;
    }

    private static double take(AiTurnContext context, String argument) {
        List<String> tokens = Worth.tokens(argument);
        if (tokens.size() < 2) return WORTH_TAKING;
        Player victim = context.game().getPlayerFromColorOrFaction(tokens.get(1));
        if (victim == null) return 0;
        return victim.getActionCards().entrySet().stream()
                .filter(card -> String.valueOf(card.getValue()).equals(tokens.getFirst()))
                .mapToDouble(card -> 0.01 + ActionCardValue.keepValue(context.game(), context.seat(), card.getKey()))
                .findFirst()
                .orElse(0);
    }
}
