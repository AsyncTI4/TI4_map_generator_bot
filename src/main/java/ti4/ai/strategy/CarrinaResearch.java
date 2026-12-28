package ti4.ai.strategy;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts.Match;
import ti4.ai.deepwrought.DoctorCarrina;
import ti4.game.Game;
import ti4.game.Player;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.service.tech.ListTechService;

@UtilityClass
class CarrinaResearch {

    static final double MIN_GAIN = 1.5;
    private static final String OTHER_TECHNOLOGIES = "acquireATechWithSC_second";
    private static final String TARGET_KEY = "carrinaResearch|";

    static Optional<String> target(AiTurnContext context) {
        return context.memory().get(TARGET_KEY + context.turnKey());
    }

    static void finish(AiTurnContext context) {
        if (target(context).isEmpty()) return;
        context.memory().remove(TARGET_KEY + context.turnKey());
        DoctorCarrina.request(context.game(), context.seat());
    }

    static Optional<AiDecision> openFullList(AiTurnContext context, Match offered, String best) {
        if (target(context).isPresent()) return Optional.empty();
        Optional<String> better = better(context.game(), context.seat(), best);
        if (better.isEmpty()) return Optional.empty();
        return offered.prompt().enabledHandler(OTHER_TECHNOLOGIES).map(button -> {
            context.memory().put(TARGET_KEY + context.turnKey(), better.get());
            return AiDecision.press(
                    offered.prompt(), button, "look for " + better.get() + ", which Doctor Carrina makes researchable");
        });
    }

    static Optional<String> better(Game game, Player seat, String best) {
        if (!DoctorCarrina.helps(game, seat)) return Optional.empty();
        double bar = ResearchPolicy.researchValue(game, seat, best) + MIN_GAIN;
        List<String> researchable = technologies(game, seat, true);
        return technologies(game, seat, false).stream()
                .filter(alias -> !researchable.contains(alias))
                .filter(alias -> PrerequisiteSkips.oneShort(game, seat, alias))
                .filter(alias -> ResearchPolicy.researchValue(game, seat, alias) >= bar)
                .max(Comparator.comparingDouble((String alias) -> ResearchPolicy.researchValue(game, seat, alias))
                        .thenComparing(Comparator.naturalOrder()));
    }

    private static List<String> technologies(Game game, Player seat, boolean researchableOnly) {
        return Stream.of(TechnologyType.values())
                .flatMap(type ->
                        ListTechService.getAllTechOfAType(
                                game, type.toString().toLowerCase(), seat, false, researchableOnly)
                                .stream())
                .map(TechnologyModel::getAlias)
                .distinct()
                .toList();
    }
}
