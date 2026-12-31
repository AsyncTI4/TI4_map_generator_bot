package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Answers.RETURNS_DEEP_STUBS;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;
import ti4.testUtils.BaseTi4Test;

/**
 * An offer is fixed once it is sent. Changing the draft with the same player rescinds the sent offer, so
 * its Accept button never resolves anything but the items the other player was shown.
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
    void acceptingTheLatestOffer_resolvesItOnce() {
        draftTradeGoods(3);
        send();

        accept(1);
        draftTradeGoods(5);
        accept(1);

        assertThat(red.getTg()).isEqualTo(7);
        assertThat(blue.getTg()).isEqualTo(3);
    }

    @Test
    void startingANewDraft_rescindsTheSentOffer() {
        draftTradeGoods(3);
        send();
        startNewDraft();
        draftTradeGoods(5);

        accept(1);

        assertThat(blue.getTg()).isZero();
        assertThat(red.getTransactionItemsWithPlayer(blue)).containsExactly(tradeGoods(5));
        verifyRescindNotices(1);
    }

    @Test
    void newDraftAfterARescindedOffer_canBeSentAndAccepted() {
        draftTradeGoods(3);
        send();
        startNewDraft();
        draftTradeGoods(5);
        send();

        accept(1);
        assertThat(blue.getTg()).isZero();

        accept(latestOfferNumber());
        assertThat(blue.getTg()).isEqualTo(5);
    }

    @Test
    void startingADraftWithNothingPending_sendsNoRescindNotice() {
        startNewDraft();
        startNewDraft();
        draftTradeGoods(3);
        send();
        accept(1);
        startNewDraft();
        send();
        TransactionHelper.rejectOffer(event(), blue, "rejectOffer_red_" + latestOfferNumber(), game);
        startNewDraft();

        verifyRescindNotices(0);
    }

    // A second draft menu can stay open after an offer is sent from the first one.
    @Test
    void addingAnItemFromALeftoverMenu_rescindsTheSentOffer() {
        draftTradeGoods(3);
        send();

        try (MockedStatic<UserSettingsManager> settings = mockStatic(UserSettingsManager.class)) {
            settings.when(() -> UserSettingsManager.get(any())).thenReturn(new UserSettings());
            TransactionHelper.resolveOfferToTransact(game, red, "offerToTransact_TGs_red_blue_5", event());
        }
        accept(1);

        assertThat(blue.getTg()).isZero();
        verifyRescindNotices(1);
    }

    @Test
    void sendingAgainFromALeftoverMenu_returnsBlackMarketDealingsForTheNewOffer() {
        red.setStoredValue("bmd", "y");
        draftTradeGoods(3);
        send();
        send();
        assertThat(game.getStoredValue("pendingOfferFromsolTohacan")).endsWith("_BMD_red");

        TransactionHelper.rescindOffer(event(), red, "rescindOffer_blue_" + latestOfferNumber() + "_BMD_red", game);

        assertThat(game.getStoredValue("pendingOfferFromsolTohacan")).isEmpty();
        assertThat(red.hasStoredValue("bmd")).isTrue();
        verifyRescindNotices(2);
    }

    // The "Ask for Stuff" menu names the other player first, and its delete button does too.
    @Test
    void deletingADraftFromTheAskMenu_leavesTheOtherPlayersOfferAlone() {
        draftTradeGoods(3);
        send();
        blue.addTransactionItem("sendinghacan_receivingsol_Comms_1");

        TransactionHelper.endTransaction(event(), game, blue, "endTransaction_red_blue");
        assertThat(blue.getTransactionItemsWithPlayer(red)).isEmpty();
        accept(1);

        assertThat(blue.getTg()).isEqualTo(3);
    }

    @Test
    void rescindedOffer_cannotBeAccepted() {
        draftTradeGoods(3);
        send();

        TransactionHelper.rescindOffer(event(), red, "rescindOffer_blue_1", game);
        draftTradeGoods(4);
        accept(1);

        assertThat(blue.getTg()).isZero();
        verifyRescindNotices(1);
    }

    @Test
    void leftoverRescindButton_leavesTheNewDraftAlone() {
        draftTradeGoods(3);
        send();
        startNewDraft();
        draftTradeGoods(5);

        TransactionHelper.rescindOffer(event(), red, "rescindOffer_blue_1", game);

        assertThat(red.getTransactionItemsWithPlayer(blue)).containsExactly(tradeGoods(5));
        verifyRescindNotices(1);
    }

    @Test
    void counteringAnOffer_closesItWithoutARescindNotice() {
        draftTradeGoods(3);
        send();

        TransactionHelper.transactWith(event(), blue, "resetOffer_red_1", game);
        startNewDraft();

        verifyRescindNotices(0);
    }

    @Test
    void resettingYourOwnDraft_leavesTheOtherPlayersOfferAcceptable() {
        draftTradeGoods(3);
        send();

        TransactionHelper.transactWith(event(), blue, "resetOffer_red", game);
        accept(1);

        assertThat(blue.getTg()).isEqualTo(3);
    }

    @Test
    void startingANewDraft_returnsBlackMarketDealingsOnce() {
        red.setStoredValue("bmd", "y");
        draftTradeGoods(3);
        send();
        assertThat(red.hasStoredValue("bmd")).isFalse();

        startNewDraft();
        assertThat(red.hasStoredValue("bmd")).isTrue();

        red.removeStoredValue("bmd");
        TransactionHelper.rescindOffer(event(), red, "rescindOffer_blue_1_BMD_red", game);
        TransactionHelper.rejectOffer(event(), blue, "rejectOffer_red_1_BMD_red", game);
        TransactionHelper.transactWith(event(), blue, "resetOffer_red_1_BMD_red", game);
        assertThat(red.hasStoredValue("bmd")).isFalse();
    }

    // Saved games can hold sent offers with only an offer number, and buttons that do not carry it.
    @Test
    void offerWithoutAPendingRecord_isStillAcceptableOrRescindedByANewDraft() {
        draftTradeGoods(3);
        game.setStoredValue("offerFromsolTohacan", "1");
        accept(1);
        assertThat(blue.getTg()).isEqualTo(3);

        game.setStoredValue("offerFromsolTohacan", "7");
        startNewDraft();
        draftTradeGoods(5);
        accept(7);
        assertThat(blue.getTg()).isEqualTo(3);
    }

    @Test
    void rescindButtonWithoutAnOfferNumber_rescindsAndReturnsBlackMarketDealings() {
        draftTradeGoods(3);
        game.setStoredValue("offerFromsolTohacan", "1");

        TransactionHelper.rescindOffer(event(), red, "rescindOffer_blue_BMD_red", game);
        accept(1);

        assertThat(blue.getTg()).isZero();
        assertThat(red.hasStoredValue("bmd")).isTrue();
        verifyRescindNotices(1);
    }

    private void verifyRescindNotices(int count) {
        messageHelper.verify(
                () -> MessageHelper.sendMessageToPlayerCardsInfoThread(eq(blue), rescindNotice()), times(count));
    }

    private static Msg rescindNotice() {
        return argThat(msg -> msg != null && "transaction.rescind.received".equals(msg.key()));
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

    private int latestOfferNumber() {
        return Integer.parseInt(game.getStoredValue("offerFromsolTohacan"));
    }

    private static ButtonInteractionEvent event() {
        return mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
    }
}
