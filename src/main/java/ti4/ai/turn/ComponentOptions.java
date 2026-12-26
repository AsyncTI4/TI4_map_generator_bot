package ti4.ai.turn;

import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.FactionKits;
import ti4.ai.explore.RelicActionRules;
import ti4.ai.perception.AiPrompt;
import ti4.ai.promissory.ConvoysRules;
import ti4.ai.sol.OrbitalDropRules;
import ti4.ai.sol.SolHeroRules;
import ti4.ai.tactical.SlingRelayRules;
import ti4.ai.tech.TechRules;
import ti4.ai.winnu.LazaxGateFolding;
import ti4.ai.winnu.MathisMathinusRules;
import ti4.ai.xxcha.XxchaAgentRules;
import ti4.ai.xxcha.XxekirGromRules;
import ti4.ai.yin.DannelRules;

@UtilityClass
public class ComponentOptions {

    private static final List<BiFunction<AiTurnContext, List<AiPrompt>, Optional<ComponentChoice>>> RULES = List.of(
            SlingRelayRules::option,
            RelicActionRules::option,
            ConvoysRules::option,
            TechRules::option,
            MathisMathinusRules::option,
            LazaxGateFolding::option,
            XxekirGromRules::option,
            XxchaAgentRules::option,
            SolHeroRules::option,
            DannelRules::option,
            OrbitalDropRules::option);

    public static List<TurnOption> at(AiTurnContext context, List<AiPrompt> thisTurn) {
        return Stream.concat(
                        RULES.stream()
                                .map(rule -> rule.apply(context, thisTurn))
                                .flatMap(Optional::stream),
                        FactionKits.options(context, thisTurn).stream())
                .map(ComponentChoice::toOption)
                .toList();
    }
}
