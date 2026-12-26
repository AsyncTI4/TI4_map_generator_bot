package ti4.service.objectives;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Helper;
import ti4.message.GameMessageManager;
import ti4.message.MessageHelper;
import ti4.service.info.ListPlayerInfoService;
import ti4.testUtils.BaseTi4Test;

class ScoreForOthersServiceTest extends BaseTi4Test {

    private static final String QUALIFIED = "corner";
    private static final String NOT_QUALIFIED = "develop";

    private Game game;
    private Player actor;
    private Player away;
    private MockedStatic<MessageHelper> messageHelper;
    private MockedStatic<GameMessageManager> gameMessages;
    private MockedStatic<ListPlayerInfoService> progress;
    private MockedStatic<Helper> helper;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("score-for-others-test");
        game.setPhaseOfGame("statusScoring");
        actor = addPlayer("actor-id", "sol", "blue", 1);
        away = addPlayer("away-id", "jolnar", "green", 2);
        game.getRevealedPublicObjectives().put(QUALIFIED, 1);
        game.getRevealedPublicObjectives().put(NOT_QUALIFIED, 2);

        messageHelper = mockStatic(MessageHelper.class);
        gameMessages = mockStatic(GameMessageManager.class);
        gameMessages.when(() -> GameMessageManager.getAll(anyString(), any())).thenReturn(List.of());
        progress = mockStatic(ListPlayerInfoService.class);
        progress.when(() -> ListPlayerInfoService.getObjectiveThreshold(anyString(), any()))
                .thenReturn(4);
        progress.when(() -> ListPlayerInfoService.getPlayerProgressOnObjective(eq(QUALIFIED), any(), any(Player.class)))
                .thenReturn(4);
        helper = mockStatic(Helper.class, CALLS_REAL_METHODS);
        helper.when(() -> Helper.canPlayerScorePOs(any(), any())).thenReturn(true);
        helper.when(() -> Helper.checkEndGame(any(), any())).thenReturn(false);
    }

    @AfterEach
    void tearDown() {
        helper.close();
        progress.close();
        gameMessages.close();
        messageHelper.close();
    }

    private Player addPlayer(String userId, String faction, String color, int strategyCard) {
        Player player = game.addPlayer(userId, faction);
        player.setFaction(faction);
        player.setColor(color);
        player.addSC(strategyCard);
        return player;
    }

    private int indexOf(String objective) {
        return game.getRevealedPublicObjectives().get(objective);
    }

    private static List<String> ids(List<Button> buttons) {
        return buttons.stream().map(Button::getCustomId).toList();
    }

    @Test
    void offersOnlyOtherPlayers() {
        assertThat(ids(ScoreForOthersService.getPlayerButtons(game, actor)))
                .containsExactly("scoreForOthersPlayer_jolnar");
    }

    @Test
    void offersOnlyQualifiedObjectives() {
        assertThat(ids(ScoreForOthersService.getObjectiveButtons(game, away)))
                .containsExactly("scoreForOthersObjective_" + indexOf(QUALIFIED) + "_jolnar");
    }

    @Test
    void hidesObjectivesScoredInAnEarlierRound() {
        game.getScoredPublicObjectives()
                .computeIfAbsent(QUALIFIED, id -> new ArrayList<>())
                .add(away.getUserID());

        assertThat(ScoreForOthersService.getObjectiveButtons(game, away)).isEmpty();
        assertThat(ScoreForOthersService.getPlayerButtons(game, actor)).isEmpty();
    }

    // Covers scored, queued and "No Public Objective Scored" alike: the player already made their choice.
    @Test
    void hidesPlayersWhoAlreadyDecidedThisRound() {
        game.setStoredValue("jolnarround" + game.getRound() + "PO", "None");

        assertThat(ScoreForOthersService.getPlayerButtons(game, actor)).isEmpty();
    }

    @Test
    void hidesPlayersWhoCannotScorePublics() {
        helper.when(() -> Helper.canPlayerScorePOs(game, away)).thenReturn(false);

        assertThat(ScoreForOthersService.getPlayerButtons(game, actor)).isEmpty();
    }

    // Who qualifies for what is hidden information in Fog of War.
    @Test
    void offersNothingInFogOrOutsideStatusScoring() {
        game.setFowMode(true);
        assertThat(ScoreForOthersService.getPlayerButtons(game, actor)).isEmpty();
        game.setFowMode(false);
        game.setPhaseOfGame("statusHomework");
        assertThat(ScoreForOthersService.getPlayerButtons(game, actor)).isEmpty();
    }

    @Test
    void scoresForTheTargetAndOnlyOnce() {
        assertThat(ScoreForOthersService.score(game, actor, away, indexOf(QUALIFIED)))
                .isTrue();

        assertThat(game.getScoredPublicObjectives().get(QUALIFIED)).containsExactly(away.getUserID());
        assertThat(ScoreForOthersService.score(game, actor, away, indexOf(QUALIFIED)))
                .isFalse();
        assertThat(game.getScoredPublicObjectives().get(QUALIFIED)).containsExactly(away.getUserID());
    }

    @Test
    void refusesAnObjectiveTheTargetDoesNotQualifyFor() {
        assertThat(ScoreForOthersService.score(game, actor, away, indexOf(NOT_QUALIFIED)))
                .isFalse();
        assertThat(game.getScoredPublicObjectives().getOrDefault(NOT_QUALIFIED, List.of()))
                .isEmpty();
    }

    // Forced scoring order: the away player waits for the earlier initiative instead of jumping the queue.
    @Test
    void queuesTheTargetWhenScoringOrderIsForced() {
        game.setStoredValue("forcedScoringOrder", "true");
        game.setStoredValue("potentialScorePOBlockers", "sol*jolnar*");
        game.setStoredValue("potentialScoreSOBlockers", "sol*jolnar*");

        assertThat(ScoreForOthersService.score(game, actor, away, indexOf(QUALIFIED)))
                .isTrue();

        assertThat(game.getStoredValue("jolnarround" + game.getRound() + "PO")).isEqualTo("Queued");
        assertThat(game.getStoredValue("queueToScorePOs")).contains("jolnar*");
        assertThat(game.getScoredPublicObjectives().getOrDefault(QUALIFIED, List.of()))
                .isEmpty();
    }
}
