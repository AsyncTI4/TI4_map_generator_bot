package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

/**
 * The accepted-transaction summary in each player's cards-info thread names the cards that changed hands.
 * Offer items refer to a card by its number in the sender's hand, and that number stops resolving once the
 * card has moved, so the summary text must describe the hands as they were before the transfer.
 */
class TransactionHelperAcceptedSummaryTest extends BaseTi4Test {

    private Game game;
    private Player red;
    private Player blue;
    private MockedStatic<MessageHelper> messageHelper;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("test-accepted-summary");
        red = addPlayer("red-user", "sol", "red");
        blue = addPlayer("blue-user", "hacan", "blue");
        messageHelper = mockStatic(MessageHelper.class);
    }

    @AfterEach
    void tearDown() {
        messageHelper.close();
    }

    @Test
    void swappedPromissoryNotes_areNamedForBothPlayers() {
        giveOwnNote(red, "red_ta", 11);
        giveOwnNote(blue, "blue_cf", 22);
        offer(red, blue, "PNs", "11");
        offer(blue, red, "PNs", "22");

        accept();

        assertThat(red.getPromissoryNotes()).containsKey("blue_cf").doesNotContainKey("red_ta");
        assertThat(blue.getPromissoryNotes()).containsKey("red_ta").doesNotContainKey("blue_cf");
        assertThat(acceptedOffers())
                .hasSize(2)
                .allSatisfy(offer -> assertThat(offer)
                        .contains("Red _" + Mapper.getPromissoryNote("red_ta").getName() + "_")
                        .contains("Blue _" + Mapper.getPromissoryNote("blue_cf").getName() + "_")
                        .doesNotContain("null"));
    }

    @Test
    void sentActionCard_isNamedForBothPlayers() {
        red.setActionCard("sabo1", 33);
        offer(red, blue, "ACs", "33");

        accept();

        assertThat(blue.getActionCards()).containsKey("sabo1");
        assertThat(acceptedOffers())
                .hasSize(2)
                .allSatisfy(offer -> assertThat(offer)
                        .contains("_" + Mapper.getActionCard("sabo1").getName() + "_"));
    }

    private Player addPlayer(String userId, String faction, String color) {
        Player player = game.addPlayer(userId, faction);
        player.setFaction(faction);
        player.setColor(color);
        return player;
    }

    private void giveOwnNote(Player owner, String noteId, int number) {
        owner.addOwnedPromissoryNoteByID(noteId);
        owner.setPromissoryNote(noteId, number);
    }

    // Offers are always stored on the offerer, in "sending<faction>_receiving<faction>_<thing>_<detail>" form.
    private void offer(Player sender, Player receiver, String thing, String detail) {
        red.addTransactionItem(
                "sending" + sender.getFaction() + "_receiving" + receiver.getFaction() + "_" + thing + "_" + detail);
    }

    private void accept() {
        TransactionHelper.acceptTransactionOffer(red, blue, game, mock(ButtonInteractionEvent.class));
    }

    private List<String> acceptedOffers() {
        ArgumentCaptor<Msg> sent = ArgumentCaptor.forClass(Msg.class);
        messageHelper.verify(
                () -> MessageHelper.sendMessageToChannel(any(), sent.capture(), any(SupportedLanguage.class)),
                atLeast(2));
        return sent.getAllValues().stream()
                .filter(msg -> "transaction.accept.privateSummary".equals(msg.key()))
                .map(msg -> msg.args().get("offer").toString())
                .toList();
    }
}
