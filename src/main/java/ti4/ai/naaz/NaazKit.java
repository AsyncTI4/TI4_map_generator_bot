package ti4.ai.naaz;

import java.util.List;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.ComponentAbility.Net;
import ti4.ai.component.FactionKit;
import ti4.ai.component.FreeTokens;
import ti4.ai.component.Worth;
import ti4.ai.eval.RelicValue;

public final class NaazKit implements FactionKit {

    private static final String FABRICATION = "componentActionRes_ability_fabrication";
    private static final double FRAGMENT_VALUE = 1.75;
    private static final double SECONDARY_VALUE = 2.5;

    @Override
    public List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("explore with both trait cards of Distant Suns", "distant_suns_accept_")
                        .when(Common.ability("distant_suns")),
                ButtonChoice.of("explore with Garv and Gunn", "exhaustAgent_naazagent_")
                        .when(Common.agentHolder("naazagent"))
                        .scoredBy(Common::onSelf),
                ButtonChoice.of(
                                "purge a fragment for a command token",
                                "purge_Frags_CRF_1",
                                "purge_Frags_IRF_1",
                                "purge_Frags_HRF_1",
                                "purge_Frags_URF_1")
                        .when(Common.resolving(FABRICATION))
                        .scoredBy(NaazKit::sparestFragment),
                ButtonChoice.of("gain the command token of Fabrication", "gain_CC")
                        .when(Common.resolving(FABRICATION))
                        .then((context, argument) -> FreeTokens.expect(context, 1)),
                ButtonChoice.of("take the best bonus of Perfect Synthesis", "non_sc_draw_so", "draw2 AC", "sc_refresh")
                        .when(Common.resolving("componentActionRes_leader_naazhero"))
                        .upTo(2));
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(
                ComponentAbility.ability(
                        "Fabrication",
                        "fabrication",
                        context -> context.seat().hasAbility("fabrication")
                                && !context.seat().getFragments().isEmpty(),
                        context -> new Net(Worth.TOKEN, FRAGMENT_VALUE)),
                ComponentAbility.hero(
                        "Perfect Synthesis",
                        "naazhero",
                        context -> RelicValue.draw(context.game(), context.seat()) + 2 * SECONDARY_VALUE));
    }

    private static double sparestFragment(AiTurnContext context, String argument) {
        return 1;
    }
}
