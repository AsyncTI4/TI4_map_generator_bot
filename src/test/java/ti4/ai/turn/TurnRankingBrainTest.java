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

// The whole brain with TURN_RANKING switched on for the seat: the turn action comes from the ranking. Second actions
// are
// a separate flag, NO_SECOND_ACTIONS (the user's choice for the ranked turn until actions carry urgency).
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

    // Fleet Logistics would allow a second action against Sol's infantry next door. NO_SECOND_ACTIONS is its own flag:
    // with it the turn ends after the first action, ranked or not; without it the second action is taken as before,
    // also when the first action was ranked.
    @Test
    void noSecondActionsIsItsOwnFlag() {
        AiPrompt turn = turn();
        AiPrompt end = fleetLogisticsAttackAfterTheFirstAction();
        Set<String> firstActionTaken =
                Set.of(AiTurnContext.pressKey(turn, turn.buttons().getFirst()));

        assertThat(pressedId(brain.decide(test.context(firstActionTaken, turn, end))))
                .as("ranked, second actions allowed")
                .isEqualTo("FFCC_nekro_doAnotherAction");

        AiExperiments.enable(test.nekro, EnumSet.of(Experiment.TURN_RANKING, Experiment.NO_SECOND_ACTIONS));
        assertThat(pressedId(brain.decide(test.context(firstActionTaken, turn, end))))
                .as("ranked, no second actions")
                .isEqualTo("FFCC_nekro_endOfTurnAbilities");

        AiExperiments.enable(test.nekro, EnumSet.of(Experiment.NO_SECOND_ACTIONS));
        assertThat(pressedId(brain.decide(test.context(firstActionTaken, turn, end))))
                .as("cascade, no second actions")
                .isEqualTo("FFCC_nekro_endOfTurnAbilities");
    }

    private AiPrompt fleetLogisticsAttackAfterTheFirstAction() {
        test.nekro.addTech("fl");
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
        test.units(home, "space", test.nekro, UnitType.Dreadnought, 1);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 5);
        Tile lodor = test.place("26", AiTestGame.neighbourOf(AiTestGame.HOME));
        test.sol.addPlanet("lodor");
        test.units(lodor, "lodor", test.sol, UnitType.Infantry, 1);
        return prompt("end", PromptSource.PUBLIC, NOW, "FFCC_nekro_endOfTurnAbilities", "FFCC_nekro_doAnotherAction");
    }

    private static AiPrompt turn() {
        return prompt("turn", PromptSource.PUBLIC, NOW, "FFCC_nekro_tacticalAction", "FFCC_nekro_componentAction");
    }
}
