package ti4.service.button;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

// LRR 81.2b: the game ends if there are no unrevealed public objectives when the speaker must reveal one.
// Only the set-aside objectives count, not the rest of the deck they were dealt from.
class StatusPhaseObjectivesRunOutTest extends BaseTi4Test {

    private static final String END_GAME = "endGameMostPoints";
    private static final String REMATCH = "rematch";
    private static final String REVEAL_STAGE_2 = "reveal_stage_2";

    @Test
    void fourFourFourGameEndsInRoundSevenInsteadOfRevealingAFifthStageTwo() {
        Game game = statusPhase(7, 4, 4);
        revealSetAside(game, 4, 4);

        // The leftover deck is what the fifth stage 2 used to be drawn from
        assertThat(game.getPublicObjectives2DeckSize()).isPositive();
        assertThat(offeredButtonIds(game)).containsExactly(END_GAME, REMATCH);
    }

    @Test
    void fourFourFourGameStillRevealsItsLastStageTwoInRoundSix() {
        Game game = statusPhase(6, 4, 4);
        revealSetAside(game, 4, 3);

        assertThat(offeredButtonIds(game)).containsExactly(REVEAL_STAGE_2);
    }

    @Test
    void standardGameStillRevealsItsLastStageTwoInRoundEight() {
        Game game = statusPhase(8, 5, 5);
        revealSetAside(game, 5, 4);

        assertThat(offeredButtonIds(game)).containsExactly(REVEAL_STAGE_2);
    }

    @Test
    void standardGameEndsInRoundNine() {
        Game game = statusPhase(9, 5, 5);
        revealSetAside(game, 5, 5);

        assertThat(offeredButtonIds(game)).containsExactly(END_GAME, REMATCH);
    }

    @Test
    void roundNineWithAnObjectiveLeftOffersBothRevealAndEndGame() {
        Game game = statusPhase(9, 5, 5);
        revealSetAside(game, 5, 4);

        assertThat(offeredButtonIds(game)).containsExactly(REVEAL_STAGE_2, END_GAME, REMATCH);
    }

    @Test
    void fogGameKeepsTheRevealButtonAndMayContinueWithoutIt() {
        Game game = statusPhase(7, 4, 4);
        game.setFowMode(true);
        revealSetAside(game, 4, 4);

        assertThat(offeredButtonIds(game)).containsExactly(REVEAL_STAGE_2, "reveal_stage_none");
    }

    private static Game statusPhase(int round, int stageOnes, int stageTwos) {
        Game game = new Game();
        game.newGameSetup();
        game.setUpPeekableObjectives(stageOnes, 1);
        game.setUpPeekableObjectives(stageTwos, 2);
        game.setRound(round);
        game.setPhaseOfGame("statusScoring");
        return game;
    }

    private static void revealSetAside(Game game, int stageOnes, int stageTwos) {
        for (int i = 0; i < stageOnes; i++) game.revealStage1();
        for (int i = 0; i < stageTwos; i++) game.revealStage2();
    }

    private static List<String> offeredButtonIds(Game game) {
        List<String> ids = new ArrayList<>();
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            messages.when(() -> MessageHelper.sendMessageToChannelWithButtons(any(), anyString(), any()))
                    .thenAnswer(call -> {
                        List<Button> buttons = call.getArgument(2);
                        buttons.forEach(button -> ids.add(button.getCustomId()));
                        return null;
                    });
            ReactionCheckService.respondAllHaveScored(game);
        }
        return ids;
    }
}
