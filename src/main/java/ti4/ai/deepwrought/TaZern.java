package ti4.ai.deepwrought;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.FreeTechnology;
import ti4.ai.component.Worth;
import ti4.ai.strategy.ResearchPolicy;
import ti4.ai.strategy.StrategyCardRules;
import ti4.game.Game;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;

@UtilityClass
class TaZern {

    private static final int PROPAGATION_TOKENS = 3;
    private static final String PURGED_KEY = "taZernPurged";

    static ComponentAbility ability() {
        return ComponentAbility.hero("Ta Zern", "deepwroughthero", TaZern::bestPurge);
    }

    static List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("purge the technology whose loss helps it most", "dwsHeroPurge_")
                        .when(context -> !context.memory().has(PURGED_KEY))
                        .scoredBy((context, alias) -> 100 + purge(context, alias))
                        .then((context, alias) -> context.memory().put(PURGED_KEY, alias)),
                ButtonChoice.of("research a replacement for the purged technology", "acquireATech")
                        .when(TaZern::lostATechnology)
                        .scoredBy((context, argument) -> argument.isEmpty() ? 1 : 0)
                        .then((context, argument) -> FreeTechnology.expect(context)));
    }

    static double bestPurge(AiTurnContext context) {
        Set<String> owned = new HashSet<>();
        context.game().getRealPlayers().forEach(player -> owned.addAll(player.getTechs()));
        return owned.stream()
                .filter(TaZern::mayBePurged)
                .mapToDouble(alias -> purge(context, alias))
                .max()
                .orElse(0);
    }

    static double purge(AiTurnContext context, String alias) {
        Game game = context.game();
        Player seat = context.seat();
        double held = ResearchPolicy.heldValue(alias);
        double exchange = seat.hasTech(alias) ? ResearchPolicy.freeResearchWorth(game, seat) - held : 0;
        return exchange
                + Worth.rivals(
                        game,
                        seat,
                        (other, weight) -> other.hasTech(alias) ? weight * (held - replacement(game, other)) : 0);
    }

    private static double replacement(Game game, Player other) {
        return StrategyCardRules.cannotResearch(other)
                ? PROPAGATION_TOKENS * Worth.TOKEN
                : ResearchPolicy.publicResearchWorth(game, other);
    }

    private static boolean mayBePurged(String alias) {
        TechnologyModel tech = Mapper.getTech(alias);
        return tech != null && !tech.isUnitUpgrade();
    }

    private static boolean lostATechnology(AiTurnContext context) {
        return !context.seat().getPurgedTechs().isEmpty() && !StrategyCardRules.cannotResearch(context.seat());
    }
}
