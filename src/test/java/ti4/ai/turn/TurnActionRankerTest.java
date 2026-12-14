package ti4.ai.turn;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.strategy.CardValueScale;
import ti4.ai.strategy.StrategyCardOptions;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

class TurnActionRankerTest extends BaseTi4Test {

    private AiTestGame test;
    private Tile home;
    private String neighbour;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.game.setRound(3);
        home = test.nekroHome();
        neighbour = AiTestGame.neighbourOf(AiTestGame.HOME);
        test.aiIsActive("action");
        test.nekro.setTacticalCC(3);
        test.nekro.setStrategicCC(2);
    }

    // The classic opening expansion: a carrier takes infantry to a free neighbouring planet. The ranker lists it as a
    // tactical option and charges it the tactic token it spends.
    @Test
    void aTacticalPlanIsChargedItsTacticToken() {
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 2);
        test.place("26", neighbour);
        AiTurnContext context = test.context();

        List<TurnOption> ranked = TurnActionRanker.rank(context, List.of());

        TurnOption tactical = ranked.stream()
                .filter(option -> option.kind() == TurnKind.TACTICAL)
                .findFirst()
                .orElseThrow();
        assertThat(tactical.spend())
                .isGreaterThanOrEqualTo(CardValueScale.HELD_TOKEN)
                .isEqualTo(StrategyCardOptions.tacticTokenCost(test.game, test.nekro));
        assertThat(tactical.key()).isEqualTo(tactical.gain() - tactical.spend());
    }

    // Ranking must not leave a remembered tactical plan (or any other memory) behind: the plan is only remembered
    // when the chosen option is taken.
    @Test
    void rankingLeavesNoPlanInMemory() {
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 2);
        test.place("26", neighbour);
        AiTurnContext context = test.context();
        TurnActionRanker.rank(context, List.of());
        Map<String, String> afterFirst = context.memory().snapshot();

        TurnActionRanker.rank(context, List.of());

        assertThat(context.memory().snapshot()).isEqualTo(afterFirst);
        assertThat(afterFirst.keySet()).noneMatch(key -> key.startsWith("tacticalPlan|"));
    }

    @Test
    void forcedOptionsComeFirstThenTheHighestValue() {
        List<TurnOption> options = new ArrayList<>(List.of(
                option(TurnKind.TACTICAL, "attack", 9, 2.4, false),
                option(TurnKind.STRATEGIC, "Leadership", 4, 0, false),
                option(TurnKind.COMPONENT, "card", 1, 0.5, true),
                option(TurnKind.COMPONENT, "relic", 7, 0, false)));

        options.sort(TurnOption.BEST_FIRST);

        assertThat(options).extracting(TurnOption::name).containsExactly("card", "relic", "attack", "Leadership");
    }

    // The act test counts the stall once: while others still act, a move worth more than minus a stall is taken; when
    // the seat is the last to act, only a move worth more than nothing is.
    @Test
    void aMoveMustBeatEndingTheTurn() {
        TurnOption weak = option(TurnKind.TACTICAL, "weak", 1.2, 2.4, false);

        assertThat(TurnActionChooser.clearsTheBar(weak, 1.5)).isTrue();
        assertThat(TurnActionChooser.clearsTheBar(weak, 0)).isFalse();
        assertThat(TurnActionChooser.clearsTheBar(option(TurnKind.COMPONENT, "urgent", 0, 3, true), 0))
                .isTrue();
    }

    private static TurnOption option(TurnKind kind, String name, double gain, double spend, boolean must) {
        return new TurnOption(kind, name, gain, spend, must, (context, prompts) -> Optional.empty());
    }
}
