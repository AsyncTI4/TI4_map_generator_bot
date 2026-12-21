package ti4.service.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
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
import ti4.helpers.DisasterWatchHelper;
import ti4.helpers.TransactionHelper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

/**
 * A Broker request belongs to one sent offer, so it ends whenever that offer does. The game has no map: only
 * Hacan's Guild Ships let anyone transact, which makes them the one Broker between Sol and Jol-Nar.
 */
class BrokeredOfferLifecycleTest extends BaseTi4Test {

    private Game game;
    private Player sol;
    private Player hacan;
    private Player jolnar;
    private MockedStatic<MessageHelper> messageHelper;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("test-brokered-lifecycle");
        game.setPhaseOfGame("action");
        sol = addPlayer("1", "sol", "blue");
        hacan = addPlayer("2", "hacan", "yellow");
        jolnar = addPlayer("3", "jolnar", "purple");
        hacan.addAbility("guild_ships");
        sol.setTg(5);
        BrokeredTransactionService.setEnabled(game, true);
        messageHelper = mockStatic(MessageHelper.class);
    }

    @AfterEach
    void tearDown() {
        messageHelper.close();
    }

    @Test
    void anApprovedOfferIsFinishedAndNeverAnnouncedAsRescinded() {
        sendThroughHacan();
        accept();

        approve(1);
        startNewDraft();

        assertThat(jolnar.getTg()).isEqualTo(2);
        verifyRescindNotices(0);
    }

    @Test
    void aBetrayedOfferIsFinishedAndNeverAnnouncedAsRescinded() {
        sendThroughHacan();
        accept();

        try (MockedStatic<DisasterWatchHelper> _ = mockStatic(DisasterWatchHelper.class)) {
            BrokeredTransactionService.betray(event(), game, hacan, "betrayBrokeredTransaction_blue_purple_1");
        }
        startNewDraft();

        assertThat(hacan.getTg()).isEqualTo(2);
        assertThat(jolnar.getTg()).isZero();
        assertThat(pendingRequest()).isEmpty();
        verifyRescindNotices(0);
    }

    @Test
    void changingTheDraftWhileBrokersAreAskedEndsTheirRequest() {
        sendThroughHacan();
        accept();

        startNewDraft();
        sol.addTransactionItem("sendingsol_receivingjolnar_TGs_5");
        approve(1);

        assertThat(jolnar.getTg()).isZero();
        assertThat(pendingRequest()).isEmpty();
        verifyRescindNotices(1);
    }

    @Test
    void aDeclinedOfferCanGoOutAgainWithoutARescindNotice() {
        sendThroughHacan();
        accept();
        BrokeredTransactionService.decline(event(), game, hacan, "declineBrokeredTransaction_blue_purple_1");

        BrokeredTransactionService.requestBrokers(event(), game, sol, "brokerTransactionVia_purple_yellow");
        accept();
        approve(2);

        assertThat(jolnar.getTg()).isEqualTo(2);
        verifyRescindNotices(0);
    }

    @Test
    void aDeclineReturnsBlackMarketDealingsForTheNextOffer() {
        sol.setStoredValue("bmd", "y");
        sendThroughHacan();
        assertThat(sol.hasStoredValue("bmd")).isFalse();
        accept();

        BrokeredTransactionService.decline(event(), game, hacan, "declineBrokeredTransaction_blue_purple_1");

        assertThat(sol.hasStoredValue("bmd")).isTrue();
    }

    @Test
    void sendingDirectlyFromALeftoverChoiceEndsTheBrokerRequest() {
        sendThroughHacan();

        BrokeredTransactionService.sendDirectly(event(), game, sol, "sendOfferDirectly_purple");
        accept();

        assertThat(jolnar.getTg()).isEqualTo(2);
        assertThat(pendingRequest()).isEmpty();
    }

    private void sendThroughHacan() {
        sol.addTransactionItem("sendingsol_receivingjolnar_TGs_2");
        TransactionHelper.sendOffer(game, sol, "sendOffer_purple", event());
        assertThat(pendingRequest()).isEmpty();
        BrokeredTransactionService.requestBrokers(event(), game, sol, "brokerTransactionVia_purple_yellow");
        assertThat(pendingRequest()).isNotEmpty();
    }

    private void accept() {
        String offerNumber = game.getStoredValue("offerFromsolTojolnar");
        TransactionHelper.acceptOffer(event(), game, jolnar, "acceptOffer_blue_" + offerNumber);
    }

    private void approve(int requestId) {
        BrokeredTransactionService.approve(event(), game, hacan, "approveBrokeredTransaction_blue_purple_" + requestId);
    }

    private void startNewDraft() {
        TransactionHelper.startTransaction(game, sol, jolnar, null, false);
    }

    private String pendingRequest() {
        return game.getStoredValue(BrokeredTransactionService.pendingKey(sol, jolnar));
    }

    private void verifyRescindNotices(int count) {
        messageHelper.verify(
                () -> MessageHelper.sendMessageToPlayerCardsInfoThread(
                        any(Player.class),
                        argThat((Msg msg) -> msg != null && "transaction.rescind.received".equals(msg.key()))),
                times(count));
    }

    private ButtonInteractionEvent event() {
        return mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
    }

    private Player addPlayer(String userId, String faction, String color) {
        Player player = game.addPlayer(userId, faction);
        player.setFaction(faction);
        player.setColor(color);
        return player;
    }
}
