package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.kalora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.spring.service.gameevent.GameSubEvent;
import ti4.testUtils.BaseTi4Test;

/**
 * Shared Treasure: "Both you and the Kalora player consider yourself as first to score an objective if no player
 * other than each other has scored that objective." An earlier score by the partner must not block the payout
 * when the other one scores the same objective during a later status phase.
 */
class KaloraStatusScoringTest extends BaseTi4Test {

    private static final String OBJECTIVE = "corner";

    private Game game;
    private Player kalora;
    private Player holder;
    private Player other;
    private MockedStatic<MessageHelper> messageHelper;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("kalora-status-test");
        kalora = addPlayer("kalora-id", "kalora", "red", 5);
        kalora.addAbility("primordial");
        kalora.addOwnedPromissoryNoteByID("bapnkalo");
        holder = addPlayer("holder-id", "sol", "blue", 3);
        holder.addPromissoryNoteToPlayArea("bapnkalo");
        other = addPlayer("other-id", "jolnar", "green", 7);
        messageHelper = mockStatic(MessageHelper.class);
    }

    @AfterEach
    void tearDown() {
        messageHelper.close();
    }

    private Player addPlayer(String userId, String faction, String color, int strategyCard) {
        Player player = game.addPlayer(userId, faction);
        player.setFaction(faction);
        player.setColor(color);
        player.addSC(strategyCard);
        player.setTg(0);
        return player;
    }

    private void scoredInEarlierRound(Player player) {
        game.getScoredPublicObjectives()
                .computeIfAbsent(OBJECTIVE, id -> new ArrayList<>())
                .add(player.getUserID());
    }

    private void scoreThisStatusPhase(Player... scorers) {
        List<GameSubEvent> events = new ArrayList<>();
        for (Player scorer : scorers) {
            game.getScoredPublicObjectives()
                    .computeIfAbsent(OBJECTIVE, id -> new ArrayList<>())
                    .add(scorer.getUserID());
            events.add(new GameSubEvent.ObjectiveScored(scorer.getFaction(), OBJECTIVE, "PUBLIC"));
        }
        KaloraAbilityHandler.resolveStatusPhaseScoring(game, events);
    }

    @Test
    void holderIsPaidWhenOnlyKaloraScoredEarlier() {
        scoredInEarlierRound(kalora);

        scoreThisStatusPhase(holder);

        assertThat(holder.getTg()).isEqualTo(2);
        assertThat(kalora.getTg()).isZero();
    }

    // The other player scores in the same status phase, but with a later initiative than Kalora.
    @Test
    void kaloraIsPaidWhenOnlyTheHolderScoredEarlierAndALaterInitiativePlayerAlsoScores() {
        scoredInEarlierRound(holder);

        scoreThisStatusPhase(kalora, other);

        assertThat(kalora.getTg()).isEqualTo(2);
        assertThat(other.getTg()).isZero();
    }

    @Test
    void holderIsNotPaidWhenAnotherPlayerScoredEarlier() {
        scoredInEarlierRound(other);

        scoreThisStatusPhase(holder);

        assertThat(holder.getTg()).isZero();
    }
}
