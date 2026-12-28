package ti4.ai.ralnel;

import java.util.List;
import ti4.ai.actioncards.ActionCardValue;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.ComponentAbility.Net;
import ti4.ai.component.FactionKit;
import ti4.ai.component.FreeTokens;
import ti4.helpers.ActionCardHelper.ACStatus;
import ti4.model.Mapper;

public final class RalnelKit implements FactionKit {

    private static final double AGENT_GAIN = 1.5;
    private static final double PDS_VALUE = 2.0;

    @Override
    public List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("give away the least useful card", "handleRalNelAgent_")
                        .when(Common.agentHolder("ralnelagent"))
                        .scoredBy((context, argument) -> 100 - keep(context, argument)),
                ButtonChoice.of("give it to the weakest rival", "handleRalNelAgentPt2_")
                        .scoredBy(Common::weakestRival),
                ButtonChoice.of("return to the round with Director Nel", "resolvePreassignment_ralnelHero")
                        .when(Common.unlocked("ralnelhero")),
                ButtonChoice.of("gain the command tokens of Director Nel", "gain_CC")
                        .when(context -> context.seat().hasAbility("miniaturization"))
                        .then((context, argument) -> FreeTokens.expect(context, 2)),
                ButtonChoice.of("draw the action card of Director Nel", "drawActionCards_1")
                        .when(context -> context.seat().hasAbility("miniaturization")),
                ButtonChoice.of("land a structure", "miniLanding_")
                        .scoredBy(Common::structureSite)
                        .repeated(),
                ButtonChoice.of("place a PDS with Nanomachines", "nanomachines_pds")
                        .when(context -> context.seat().hasTech("nanomachines")),
                ButtonChoice.of("open Data Skimmer", "dataSkimmer_page0").when(RalnelKit::hasSkimmedCards),
                ButtonChoice.of("take the best card from Data Skimmer", "dataSkimmer_draw")
                        .when(Common.breakthrough("ralnelbt"))
                        .scoredBy((context, number) -> context.game().getDiscardActionCards().entrySet().stream()
                                .filter(card -> String.valueOf(card.getValue()).equals(number))
                                .mapToDouble(card -> 0.1
                                        + keep(
                                                context,
                                                Mapper.getActionCard(card.getKey())
                                                        .getAlias()))
                                .findFirst()
                                .orElse(0)));
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(
                ComponentAbility.agent("Kan Kip Rel", "ralnelagent", context -> Net.free(AGENT_GAIN)),
                ComponentAbility.technology("Nanomachines", "nanomachines", context -> Net.free(PDS_VALUE)));
    }

    private static boolean hasSkimmedCards(AiTurnContext context) {
        return context.seat().hasUnlockedBreakthrough("ralnelbt")
                && context.game().getDiscardACStatus().containsValue(ACStatus.ralnelbt);
    }

    private static double keep(AiTurnContext context, String alias) {
        return ActionCardValue.keepValue(context.game(), context.seat(), alias);
    }
}
