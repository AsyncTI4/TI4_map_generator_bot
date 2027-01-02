package ti4.helpers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.button.ReactionService;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.objectives.DiscardSecretService;
import ti4.service.strategycard.PlayStrategyCardService;
import ti4.testUtils.BaseTi4Test;

/**
 * Drives the real Imperial button handlers through the sequence of presses from a reported game.
 * Seating, clockwise from the Imperial holder: Sardakk, Keleres, Nekro, Xxcha, Yin, Ghost. Only Xxcha
 * holds three secrets, so only Xxcha returns a card to the deck and reshuffles after drawing (LRR 45.4).
 * Xxcha and Ghost press before Keleres and Nekro have answered.
 */
class ImperialSecondaryDrawOrderTest extends BaseTi4Test {

    private static final String IMPERIAL_MESSAGE_ID = "imperial-message";

    private final List<String> transcript = new ArrayList<>();
    private Game game;
    private Player sardakk;
    private Player keleres;
    private Player nekro;
    private Player xxcha;
    private Player yin;
    private Player ghost;
    private ButtonInteractionEvent event;
    private MockedStatic<MessageHelper> messageHelper;
    private MockedStatic<ReactionService> reactionService;
    private MockedStatic<SecretObjectiveInfoService> secretObjectiveInfoService;
    private MockedStatic<ButtonHelper> buttonHelper;
    private MockedStatic<GameManager> gameManager;

    @BeforeEach
    void playImperial() {
        game = new Game();
        game.setName("imperial-draw-order");
        game.setPhaseOfGame("action");
        sardakk = seat("p1", "sardakk", "black", 8);
        keleres = seat("p2", "keleresm", "red", 1);
        nekro = seat("p3", "nekro", "blue", 2);
        xxcha = seat("p4", "xxcha", "green", 3);
        yin = seat("p5", "yin", "purple", 4);
        ghost = seat("p6", "ghost", "yellow", 5);
        game.setSpeaker(sardakk);
        game.setSecretObjectives(Mapper.getShuffledDeck("secret_objectives_pok"));
        for (int i = 0; i < 3; i++) {
            game.drawSecretObjective(xxcha.getUserID());
        }
        game.setSCPlayed(8, true);
        sardakk.addFollowedSC(8);

        event = mock(ButtonInteractionEvent.class);
        Button notFollowing = mock(Button.class);
        when(notFollowing.getLabel()).thenReturn("Not Following");
        when(event.getMessageId()).thenReturn(IMPERIAL_MESSAGE_ID);
        when(event.getButton()).thenReturn(notFollowing);

        messageHelper = mockStatic(MessageHelper.class);
        messageHelper
                .when(() -> MessageHelper.sendMessageToChannel(any(), anyString()))
                .thenAnswer(call -> transcript.add("    bot: " + call.getArgument(1)));
        reactionService = mockStatic(ReactionService.class);
        reactionService
                .when(() -> ReactionService.addReaction(
                        any(ButtonInteractionEvent.class), any(Game.class), any(Player.class), anyString()))
                .thenAnswer(call ->
                        transcript.add("    bot: " + call.<Player>getArgument(2).getFaction() + " "
                                + call.<String>getArgument(3).trim()));
        secretObjectiveInfoService = mockStatic(SecretObjectiveInfoService.class);
        buttonHelper = mockStatic(ButtonHelper.class, CALLS_REAL_METHODS);
        buttonHelper
                .when(() -> ButtonHelper.sendMessageToRightStratThread(any(), any(), anyString(), anyString()))
                .thenAnswer(call -> null);
        buttonHelper
                .when(() -> ButtonHelper.getStratThreadForSc(any(), anyInt()))
                .thenReturn(null);
        buttonHelper
                .when(() -> ButtonHelper.getRightStratThread(any(), anyString()))
                .thenReturn(null);
        // Queued draws are saved before they are announced; the save itself is out of scope here.
        gameManager = mockStatic(GameManager.class);

        PlayStrategyCardService.handleSOQueueing(game, false);
    }

    @AfterEach
    void closeMocks() {
        gameManager.close();
        buttonHelper.close();
        secretObjectiveInfoService.close();
        reactionService.close();
        messageHelper.close();
    }

    @Test
    void fullHandPlayerDrawsOnlyAfterEveryEarlierSeatHasAnswered() {
        pressDraw(sardakk);
        pressDraw(xxcha);
        pressDraw(ghost);
        String discardedBeforeKeleresDrew = discardIfOverLimit(xxcha);
        pressNotFollowing(nekro);

        note("Keleres is about to draw. Xxcha secrets drawn from Imperial so far: "
                + (secretsHeld(xxcha) - 3 + (discardedBeforeKeleresDrew == null ? 0 : 1))
                + ". Xxcha discard already shuffled into the deck: "
                + (discardedBeforeKeleresDrew != null));
        pressDraw(keleres);
        discardIfOverLimit(xxcha);
        pressNotFollowing(yin);

        assertFalse(
                discardedBeforeKeleresDrew != null,
                "Xxcha returned a secret to the deck before Keleres, who sits earlier, had drawn:\n"
                        + String.join("\n", transcript));
        assertEquals(1, secretsHeld(sardakk));
        assertEquals(1, secretsHeld(keleres));
        assertEquals(0, secretsHeld(nekro));
        assertEquals(3, secretsHeld(xxcha));
        assertEquals(0, secretsHeld(yin));
        assertEquals(1, secretsHeld(ghost));
    }

    // Xxcha is queued behind Keleres. Naming Xxcha to Ghost would point at a player who can do nothing
    // but wait.
    @Test
    void queuedPlayerIsToldWhoTheQueueIsActuallyWaitingOn() {
        pressDraw(sardakk);
        pressDraw(xxcha);
        int linesBeforeGhostPressed = transcript.size();
        pressDraw(ghost);

        String toldToGhost = String.join("\n", transcript.subList(linesBeforeGhostPressed, transcript.size()));
        assertTrue(toldToGhost.contains(keleres.getRepresentationUnfogged()), toldToGhost);
        assertFalse(toldToGhost.contains(xxcha.getRepresentationUnfogged()), toldToGhost);
        assertFalse(toldToGhost.contains("discard"), toldToGhost);
    }

    private void pressDraw(Player player) {
        transcript.add("> " + player.getFaction() + " presses [Draw Secret Objective]");
        ButtonHelperSCs.scDrawSO(game, player, event);
        recordHands();
    }

    private void pressNotFollowing(Player player) {
        transcript.add("> " + player.getFaction() + " presses [Not Following]");
        ButtonHelperSCs.scNoFollow(game, player, event, "sc_no_follow_8");
        recordHands();
    }

    private String discardIfOverLimit(Player player) {
        if (secretsHeld(player) <= player.getMaxSOCount()) {
            return null;
        }
        var discarded = player.getSecrets().entrySet().iterator().next();
        transcript.add("> " + player.getFaction() + " discards a secret objective, which is shuffled into the deck");
        DiscardSecretService.discardSO(player, discarded.getValue(), game);
        recordHands();
        return discarded.getKey();
    }

    private void note(String text) {
        transcript.add("    ---- " + text);
    }

    private void recordHands() {
        transcript.add("    secrets in hand: keleres " + secretsHeld(keleres) + ", xxcha " + secretsHeld(xxcha)
                + ", ghost " + secretsHeld(ghost));
    }

    private static int secretsHeld(Player player) {
        return player.getSecrets().size();
    }

    private Player seat(String userId, String faction, String color, int strategyCard) {
        Player player = game.addPlayer(userId, faction);
        player.setFaction(faction);
        player.setColor(color);
        player.setSCs(Set.of(strategyCard));
        player.setStrategicCC(2);
        return player;
    }
}
