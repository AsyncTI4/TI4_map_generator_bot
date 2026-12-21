package ti4.service.strategycard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

class ImperialDrawQueueTest extends BaseTi4Test {

    private Game game;
    private Player sardakk;
    private Player keleres;
    private Player nekro;
    private Player xxcha;
    private Player yin;
    private Player ghost;
    private List<Player> followOrder;

    // Seating, clockwise from the Imperial holder: Sardakk, Keleres, Nekro, Xxcha, Yin, Ghost.
    // Only Xxcha holds a full hand of secrets, so only Xxcha reshuffles the deck after drawing (LRR 45.4).
    @BeforeEach
    void playImperial() {
        game = new Game();
        game.setName("testGame");
        sardakk = createPlayer("p1", "sardakk", "black", Set.of(8));
        keleres = createPlayer("p2", "keleresm", "red", Set.of(1));
        nekro = createPlayer("p3", "nekro", "blue", Set.of(2));
        xxcha = createPlayer("p4", "xxcha", "green", Set.of(3));
        yin = createPlayer("p5", "yin", "purple", Set.of(4));
        ghost = createPlayer("p6", "ghost", "yellow", Set.of(5));
        game.setSpeaker(sardakk);
        xxcha.setSecret("so1");
        xxcha.setSecret("so2");
        xxcha.setSecret("so3");

        PlayStrategyCardService.handleSOQueueing(game, false);
        followOrder = PlayStrategyCardService.getPlayersInFollowOrder(game, sardakk);
    }

    @Test
    void followOrderStartsAtTheHolderAndRunsClockwise() {
        assertEquals(List.of(sardakk, keleres, nekro, xxcha, yin, ghost), followOrder);
    }

    @Test
    void onlyTheFullHandPlayerMustDiscardAfterDrawing() {
        assertTrue(ImperialDrawQueue.mustDiscardAfterDrawing(game, xxcha));
        assertFalse(ImperialDrawQueue.mustDiscardAfterDrawing(game, keleres));
    }

    // LRR 45.3: secondaries resolve clockwise. Xxcha's discard goes back into the deck, so nobody seated
    // before Xxcha may still have a draw pending when Xxcha draws.
    @Test
    void fullHandPlayerWaitsForEachEarlierPlayerWhoHasNotResponded() {
        assertEquals(Optional.of(sardakk), ImperialDrawQueue.playerHoldingUp(game, followOrder, xxcha));

        ImperialDrawQueue.recordResponse(game, sardakk);
        assertEquals(Optional.of(keleres), ImperialDrawQueue.playerHoldingUp(game, followOrder, xxcha));

        ImperialDrawQueue.recordResponse(game, keleres);
        assertEquals(Optional.of(nekro), ImperialDrawQueue.playerHoldingUp(game, followOrder, xxcha));

        ImperialDrawQueue.recordResponse(game, nekro);
        assertEquals(Optional.empty(), ImperialDrawQueue.playerHoldingUp(game, followOrder, xxcha));
    }

    @Test
    void fullHandPlayerDoesNotWaitForLaterPlayers() {
        ImperialDrawQueue.recordResponse(game, sardakk);
        ImperialDrawQueue.recordResponse(game, keleres);
        ImperialDrawQueue.recordResponse(game, nekro);

        assertTrue(ImperialDrawQueue.isAwaitingResponseFrom(game, yin));
        assertTrue(ImperialDrawQueue.isAwaitingResponseFrom(game, ghost));
        assertEquals(Optional.empty(), ImperialDrawQueue.playerHoldingUp(game, followOrder, xxcha));
    }

    // A draw that is not followed by a reshuffle deals the same card whichever seat takes it first,
    // so players with room in hand draw without waiting on each other.
    @Test
    void playerWithRoomDrawsBeforeEarlierPlayersWithRoomRespond() {
        assertEquals(Optional.empty(), ImperialDrawQueue.playerHoldingUp(game, followOrder, nekro));
    }

    @Test
    void playerWithRoomWaitsForAnEarlierPlayerWhoMustDiscard() {
        assertEquals(Optional.of(xxcha), ImperialDrawQueue.playerHoldingUp(game, followOrder, ghost));
    }

    // Ghost is held up by Xxcha, but Xxcha has already pressed and is queued behind Keleres. Keleres is
    // the only seat whose answer moves the queue, so Keleres is the one to name.
    @Test
    void waitingPlayerIsPointedAtTheSeatHoldingUpTheQueuedPlayerAheadOfThem() {
        ImperialDrawQueue.recordResponse(game, sardakk);
        game.setStoredValue("queueToDrawSOs", "xxcha*");

        assertEquals(Optional.of(xxcha), ImperialDrawQueue.playerHoldingUp(game, followOrder, ghost));
        assertEquals(Optional.of(keleres), ImperialDrawQueue.playerToWaitOn(game, followOrder, ghost));
    }

    @Test
    void waitingPlayerIsPointedAtAFullHandPlayerWhoHasNotPressedYet() {
        assertEquals(Optional.of(xxcha), ImperialDrawQueue.playerToWaitOn(game, followOrder, ghost));
    }

    // Xxcha has drawn and still owes a discard, so Xxcha is the seat to act.
    @Test
    void waitingPlayerIsPointedAtAFullHandPlayerWhoHasDrawnAndNotDiscarded() {
        ImperialDrawQueue.recordResponse(game, sardakk);
        ImperialDrawQueue.recordResponse(game, keleres);
        ImperialDrawQueue.recordResponse(game, nekro);
        ImperialDrawQueue.recordResponse(game, xxcha);

        assertEquals(Optional.of(xxcha), ImperialDrawQueue.playerToWaitOn(game, followOrder, ghost));
    }

    @Test
    void nobodyIsNamedWhenTheDrawIsNotHeldUp() {
        assertEquals(Optional.empty(), ImperialDrawQueue.playerToWaitOn(game, followOrder, nekro));
    }

    // LRR Imperial note VIII: a player with three scored secrets shuffles a drawn fourth straight back,
    // so nobody needs to wait for them.
    @Test
    void playerWhoCannotKeepADrawnSecretIsNotAwaited() {
        keleres.setSecretScored("so4");
        keleres.setSecretScored("so5");
        keleres.setSecretScored("so6");

        PlayStrategyCardService.handleSOQueueing(game, false);

        assertFalse(ImperialDrawQueue.isAwaitingResponseFrom(game, keleres));
        assertTrue(ImperialDrawQueue.isAwaitingResponseFrom(game, nekro));
    }

    @Test
    void replayingImperialAwaitsEveryoneAgain() {
        ImperialDrawQueue.recordResponse(game, keleres);

        PlayStrategyCardService.handleSOQueueing(game, false);

        assertTrue(ImperialDrawQueue.isAwaitingResponseFrom(game, keleres));
    }

    private Player createPlayer(String userId, String faction, String color, Set<Integer> stratCards) {
        var player = game.addPlayer(userId, color);
        player.setFaction(faction);
        player.setColor(color);
        player.setSCs(stratCards);
        return player;
    }
}
