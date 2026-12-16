package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Answers.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

/**
 * An offer is fixed once it is sent. Whatever the offerer does next with the same player (start a new
 * transaction, add items to it, rescind) must not change what the other player's Accept button does.
 */
class TransactionHelperSentOfferTest extends BaseTi4Test {

    private Game game;
    private Player red;
    private Player blue;
    private MockedStatic<MessageHelper> messageHelper;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("test-sent-offer");
        red = addPlayer("red-user", "sol", "red");
        blue = addPlayer("blue-user", "hacan", "blue");
        red.setTg(10);
        blue.setTg(0);
        messageHelper = mockStatic(MessageHelper.class);
    }

    @AfterEach
    void tearDown() {
        messageHelper.close();
    }

    @Test
    void acceptingASentOffer_ignoresTheUnsentDraft() {
        draftTradeGoods(3);
        send();
        startNewDraft();
        draftTradeGoods(5);

        accept(1);

        assertThat(red.getTg()).isEqualTo(7);
        assertThat(blue.getTg()).isEqualTo(3);
    }

    @Test
    void acceptingASentOffer_keepsTheUnsentDraft() {
        draftTradeGoods(3);
        send();
        startNewDraft();
        draftTradeGoods(5);

        accept(1);

        assertThat(red.getTransactionItemsWithPlayer(blue)).containsExactly(tradeGoods(5));
    }

    @Test
    void acceptingAnEmptySentOffer_ignoresTheUnsentDraft() {
        send();
        startNewDraft();
        draftTradeGoods(5);

        accept(1);

        assertThat(blue.getTg()).isZero();
        assertThat(red.getTransactionItemsWithPlayer(blue)).containsExactly(tradeGoods(5));
    }

    @Test
    void fogCoverCheck_readsTheSentOffer() {
        game.setFowMode(true);
        draftTradeGoods(3);
        send();
        startNewDraft();
        draftTradeGoods(50);

        accept(1);

        assertThat(blue.getTg()).isEqualTo(3);
    }

    @Test
    void fogRefusal_leavesTheSentOfferAcceptable() {
        game.setFowMode(true);
        draftTradeGoods(3);
        send();
        red.setTg(0);
        accept(1);
        assertThat(blue.getTg()).isZero();

        red.setTg(3);
        accept(1);

        assertThat(blue.getTg()).isEqualTo(3);
    }

    @Test
    void sendingASecondOffer_replacesTheFirst() {
        draftTradeGoods(3);
        send();
        startNewDraft();
        draftTradeGoods(5);
        send();

        accept(1);
        assertThat(blue.getTg()).isZero();

        accept(2);
        assertThat(blue.getTg()).isEqualTo(5);
    }

    @Test
    void rescindedOffer_cannotBeAcceptedAndLeavesTheDraftAlone() {
        draftTradeGoods(3);
        send();
        startNewDraft();
        draftTradeGoods(5);

        TransactionHelper.rescindOffer(event(), red, "rescindOffer_blue", game);
        accept(1);

        assertThat(blue.getTg()).isZero();
        assertThat(red.getTransactionItemsWithPlayer(blue)).containsExactly(tradeGoods(5));
    }

    @Test
    void acceptedOffer_cannotBeAcceptedAgain() {
        draftTradeGoods(3);
        send();
        startNewDraft();
        draftTradeGoods(5);

        accept(1);
        accept(1);

        assertThat(blue.getTg()).isEqualTo(3);
    }

    // Saved games can hold offers that were sent without a stored copy of their items.
    @Test
    void offerWithoutAStoredCopy_usesTheOfferersItems() {
        draftTradeGoods(3);
        game.setStoredValue("offerFromsolTohacan", "1");

        accept(1);

        assertThat(blue.getTg()).isEqualTo(3);
        assertThat(red.getTransactionItemsWithPlayer(blue)).isEmpty();
    }

    private Player addPlayer(String userId, String faction, String color) {
        Player player = game.addPlayer(userId, faction);
        player.setFaction(faction);
        player.setColor(color);
        return player;
    }

    private static String tradeGoods(int amount) {
        return "sendingsol_receivinghacan_TGs_" + amount;
    }

    private void draftTradeGoods(int amount) {
        red.addTransactionItem(tradeGoods(amount));
    }

    private void startNewDraft() {
        TransactionHelper.startTransaction(game, red, blue, null, false);
    }

    private void send() {
        TransactionHelper.sendOffer(game, red, "sendOffer_blue", event());
    }

    private void accept(int offerNumber) {
        TransactionHelper.acceptOffer(event(), game, blue, "acceptOffer_red_" + offerNumber);
    }

    private static ButtonInteractionEvent event() {
        return mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
    }
}
