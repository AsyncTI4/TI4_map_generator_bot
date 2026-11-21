package ti4.ai.turn;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.pressedId;
import static ti4.ai.AiTestGame.prompt;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.StandardBrain;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// The whole brain with TURN_RANKING switched on for the seat: the turn action comes from the ranking, and no second
// action is taken (the user's decision until actions carry urgency).
class TurnRankingBrainTest extends BaseTi4Test {

    private final StandardBrain brain = new StandardBrain();
    private AiTestGame test;
    private Tile home;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.game.setRound(3);
        home = test.nekroHome();
        test.aiIsActive("action");
        test.nekro.setTacticalCC(3);
        test.nekro.setStrategicCC(2);
        AiExperiments.enable(test.nekro, EnumSet.of(Experiment.TURN_RANKING));
    }

    @Test
    void startsTheBestRankedTacticalAction() {
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 2);
        test.place("26", AiTestGame.neighbourOf(AiTestGame.HOME));

        AiDecision decision = brain.decide(test.context(turn()));

        assertThat(pressedId(decision)).isEqualTo("FFCC_nekro_tacticalAction");
        assertThat(((AiDecision.Press) decision).reason()).contains("[ranked turn: tactical");
    }

    // With nothing to activate, playing the strategy card is the best move and is taken at once.
    @Test
    void playsTheStrategyCardWhenItIsTheBestMove() {
        test.nekro.addSC(1);
        AiPrompt turn = prompt(
                "turn",
                PromptSource.PUBLIC,
                NOW,
                "FFCC_nekro_tacticalAction",
                "FFCC_nekro_componentAction",
                "FFCC_nekro_strategicAction_1");

        assertThat(pressedId(brain.decide(test.context(turn)))).isEqualTo("FFCC_nekro_strategicAction_1");
    }

    // Fleet Logistics would allow a second action against Sol's infantry next door, but the ranked turn ends after the
    // first action.
    @Test
    void takesNoSecondActionWithFleetLogistics() {
        test.nekro.addTech("fl");
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
        test.units(home, "space", test.nekro, UnitType.Dreadnought, 1);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 5);
        Tile lodor = test.place("26", AiTestGame.neighbourOf(AiTestGame.HOME));
        test.sol.addPlanet("lodor");
        test.units(lodor, "lodor", test.sol, UnitType.Infantry, 1);
        AiPrompt turn = turn();
        AiPrompt end =
                prompt("end", PromptSource.PUBLIC, NOW, "FFCC_nekro_endOfTurnAbilities", "FFCC_nekro_doAnotherAction");
        Set<String> firstActionTaken =
                Set.of(AiTurnContext.pressKey(turn, turn.buttons().getFirst()));

        AiDecision decision = brain.decide(test.context(firstActionTaken, turn, end));

        assertThat(pressedId(decision)).isEqualTo("FFCC_nekro_endOfTurnAbilities");
        // The cascade, on the same board, takes the second action for the attack.
        AiExperiments.disable(test.nekro, EnumSet.of(Experiment.TURN_RANKING));
        test.nekro.removeStoredValue(AiExperiments.ENABLED_KEY);
        assertThat(pressedId(brain.decide(test.context(firstActionTaken, turn, end))))
                .isEqualTo("FFCC_nekro_doAnotherAction");
    }

    private static AiPrompt turn() {
        return prompt("turn", PromptSource.PUBLIC, NOW, "FFCC_nekro_tacticalAction", "FFCC_nekro_componentAction");
    }
}
