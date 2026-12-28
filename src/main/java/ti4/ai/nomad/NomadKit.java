package ti4.ai.nomad;

import java.util.ArrayList;
import java.util.List;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.FactionKit;
import ti4.ai.component.KitLeaders;
import ti4.ai.component.Worth;

public final class NomadKit implements FactionKit {

    private static final String ARTUNO = "nomadagentartuno";
    private static final String MERCER = "nomadagentmercer";
    private static final String THUNDARIAN = "nomadagentthundarian";
    private static final int ARTUNO_GOODS = 2;

    @Override
    public List<ButtonChoice> choices() {
        List<ButtonChoice> choices = new ArrayList<>(KitLeaders.whenOn(FieldMarshalMercer.choices()));
        choices.add(KitLeaders.whenOn(TheThundarian.choice()));
        choices.addAll(List.of(
                ButtonChoice.of("store trade goods with Artuno the Betrayer", "exhaustAgent_nomadagentartuno_")
                        .when(Common.agentHolder("nomadagentartuno"))
                        .scoredBy((context, amount) -> Worth.number(amount, 0) >= ARTUNO_GOODS ? 1 : 0),
                ButtonChoice.of("start Thunder's Paradox to ready Artuno", "startThundersParadox")
                        .when(Common.breakthrough("nomadbt"))
                        .when(context -> isExhausted(context, ARTUNO) && spareAgent(context)),
                ButtonChoice.of("exhaust a spare agent", "useThundersParadox_step2_")
                        .scoredBy((context, agent) -> switch (agent) {
                            case MERCER -> 2;
                            case THUNDARIAN -> 1;
                            default -> 0;
                        }),
                ButtonChoice.of("ready its own agent", "useThundersParadox_step3_")
                        .scoredBy(Common::onSelf),
                ButtonChoice.of("ready Artuno the Betrayer", "useThundersParadox_step4_")
                        .scoredBy((context, argument) -> argument.endsWith(ARTUNO) ? 1 : 0),
                ButtonChoice.of("ready Artuno with Temporal Command Suite", "exhaustTCS_")
                        .scoredBy((context, argument) -> argument.equals(ARTUNO + "_" + context.faction()) ? 1 : 0)));
        return choices;
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(KitLeaders.whenOn(AhkSylSiven.ability()));
    }

    private static boolean isExhausted(AiTurnContext context, String agent) {
        return context.seat().hasLeader(agent) && !context.seat().hasUnexhaustedLeader(agent);
    }

    private static boolean spareAgent(AiTurnContext context) {
        return context.seat().hasUnexhaustedLeader(MERCER) || context.seat().hasUnexhaustedLeader(THUNDARIAN);
    }
}
