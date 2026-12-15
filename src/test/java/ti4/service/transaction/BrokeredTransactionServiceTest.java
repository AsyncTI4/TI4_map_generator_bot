package ti4.service.transaction;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.service.transaction.BrokeredTransactionService.BrokeredTransaction;
import ti4.testUtils.BaseTi4Test;

/**
 * The game has no map, so nobody neighbors anybody. Hacan's Guild Ships lets them transact with anyone,
 * which makes them the only player who can broker a transaction between Sol and Jol-Nar. Request tests
 * name their brokers directly, so a chain does not need a table that produces one.
 */
class BrokeredTransactionServiceTest extends BaseTi4Test {

    private Game game;
    private Player sol;
    private Player jolnar;
    private Player hacan;
    private Player arborec;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setPhaseOfGame("action");
        sol = addPlayer("1", "sol", "blue");
        jolnar = addPlayer("2", "jolnar", "purple");
        hacan = addPlayer("3", "hacan", "yellow");
        arborec = addPlayer("4", "arborec", "green");
        hacan.addAbility("guild_ships");
    }

    private Player addPlayer(String userId, String faction, String color) {
        Player player = game.addPlayer(userId, faction + "-user");
        player.setFaction(faction);
        player.setColor(color);
        return player;
    }

    private String answerId(BrokeredTransaction transaction) {
        return "blue_purple_" + transaction.requestId();
    }

    @Test
    void brokersAreThePlayersWhoCanTransactWithBothSides() {
        assertThat(BrokerRoutes.find(game, sol, jolnar)).containsExactly(List.of(hacan));
    }

    @Test
    void neitherSideBrokersTheirOwnTransaction() {
        sol.addAbility("guild_ships");

        assertThat(BrokerRoutes.find(game, sol, jolnar)).containsExactly(List.of(hacan));
    }

    @Test
    void brokeredTransactionsAreOffByDefault() {
        assertThat(BrokeredTransactionService.isEnabled(game)).isFalse();
        assertThat(BrokeredTransactionService.needsBroker(game, sol, jolnar)).isFalse();
    }

    @Test
    void playersWhoCannotTransactNeedABrokerWhenTheOptionIsOn() {
        BrokeredTransactionService.setEnabled(game, true);

        assertThat(BrokeredTransactionService.needsBroker(game, sol, jolnar)).isTrue();
    }

    @Test
    void playersWhoCanTransactDoNotNeedABroker() {
        BrokeredTransactionService.setEnabled(game, true);

        assertThat(BrokeredTransactionService.needsBroker(game, sol, hacan)).isFalse();
    }

    @Test
    void agendaPhaseTransactionsNeverNeedABroker() {
        BrokeredTransactionService.setEnabled(game, true);
        game.setPhaseOfGame("agendawaiting");

        assertThat(BrokeredTransactionService.needsBroker(game, sol, jolnar)).isFalse();
    }

    @Test
    void fogOfWarGamesNeverAskForABroker() {
        // Listing brokers would reveal who neighbors whom.
        BrokeredTransactionService.setEnabled(game, true);
        game.setFowMode(true);

        assertThat(BrokeredTransactionService.needsBroker(game, sol, jolnar)).isFalse();
    }

    @Test
    void turningTheOptionOffClearsIt() {
        BrokeredTransactionService.setEnabled(game, true);
        BrokeredTransactionService.setEnabled(game, false);

        assertThat(BrokeredTransactionService.isEnabled(game)).isFalse();
    }

    @Test
    void onlyTheRequestedBrokerCanAnswer() {
        BrokeredTransaction transaction =
                accepted(BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan)));

        BrokeredTransaction answered =
                BrokeredTransactionService.awaitingAnswerFrom(game, hacan, answerId(transaction));

        assertThat(answered).isNotNull();
        assertThat(answered.sender()).isSameAs(sol);
        assertThat(answered.receiver()).isSameAs(jolnar);
        assertThat(BrokeredTransactionService.awaitingAnswerFrom(game, arborec, answerId(transaction)))
                .isNull();
    }

    @Test
    void anAnswerWithNoPendingRequestIsStale() {
        // An approve button pressed after the sender withdrew is stale.
        assertThat(BrokeredTransactionService.awaitingAnswerFrom(game, hacan, "blue_purple_1"))
                .isNull();
    }

    @Test
    void answersToAnEarlierRequestAreStale() {
        // After a decline the sender may ask the same broker again; the first request's buttons must not answer it.
        BrokeredTransaction first =
                accepted(BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan)));
        BrokeredTransaction second =
                accepted(BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan)));

        assertThat(second.requestId()).isGreaterThan(first.requestId());
        assertThat(BrokeredTransactionService.awaitingAnswerFrom(game, hacan, answerId(first)))
                .isNull();
        assertThat(BrokeredTransactionService.awaitingAnswerFrom(game, hacan, answerId(second)))
                .isNotNull();
    }

    @Test
    void pendingRequestsAreTrackedPerDirection() {
        BrokeredTransaction transaction =
                accepted(BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan)));

        assertThat(BrokeredTransactionService.awaitingAnswerFrom(game, hacan, "purple_blue_" + transaction.requestId()))
                .isNull();
    }

    @Test
    void aChainWaitsForEveryBrokerToApprove() {
        BrokeredTransaction transaction =
                accepted(BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan, arborec)));

        BrokeredTransaction afterHacan = BrokeredTransactionService.recordApproval(game, transaction, hacan);

        assertThat(afterHacan.waitingOn(game)).containsExactly(arborec);
        assertThat(BrokeredTransactionService.awaitingAnswerFrom(game, hacan, answerId(transaction)))
                .as("a broker who approved cannot answer twice")
                .isNull();

        BrokeredTransaction stillPending =
                BrokeredTransactionService.awaitingAnswerFrom(game, arborec, answerId(transaction));
        BrokeredTransaction afterArborec = BrokeredTransactionService.recordApproval(game, stillPending, arborec);

        assertThat(afterArborec.waitingOn(game)).isEmpty();
        assertThat(game.getStoredValue(BrokeredTransactionService.pendingKey(sol, jolnar)))
                .isEmpty();
    }

    @Test
    void brokersCannotAnswerBeforeTheReceiverAccepts() {
        // Jol-Nar sees the offer first; the brokers are asked only after Jol-Nar accepts it.
        BrokeredTransaction transaction = BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan));

        assertThat(BrokeredTransactionService.awaitingAnswerFrom(game, hacan, answerId(transaction)))
                .isNull();

        BrokeredTransactionService.markAccepted(game, transaction);

        assertThat(BrokeredTransactionService.awaitingAnswerFrom(game, hacan, answerId(transaction)))
                .isNotNull();
    }

    @Test
    void droppingAnUnacceptedOfferClearsItsRequest() {
        BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan));

        BrokeredTransactionService.drop(game, sol, jolnar);

        assertThat(game.getStoredValue(BrokeredTransactionService.pendingKey(sol, jolnar)))
                .isEmpty();
    }

    @Test
    void aNoteThatGoesStraightToThePlayAreaCannotBeBrokered() {
        sol.setPromissoryNote("blue_an", 7);
        sol.addTransactionItem("sendingsol_receivingjolnar_PNs_7");

        assertThat(BrokeredTransactionService.noteBoundForPlayArea(game, sol, jolnar))
                .hasValueSatisfying(note -> assertThat(note.getAlias()).isEqualTo("blue_an"));
    }

    @Test
    void aNoteAskedForFromTheReceiverIsCheckedToo() {
        sol.addTransactionItem("sendingjolnar_receivingsol_PNs_purplefin9sftt");

        assertThat(BrokeredTransactionService.noteBoundForPlayArea(game, sol, jolnar))
                .hasValueSatisfying(note -> assertThat(note.getAlias()).isEqualTo("purple_sftt"));
    }

    @Test
    void notesKeptInHandAndUnspecifiedNotesCanBeBrokered() {
        // Trade Convoys goes to the play area only when its holder plays it, so a Broker could pass it on.
        sol.setPromissoryNote("blue_ta", 3);
        sol.addTransactionItem("sendingsol_receivingjolnar_PNs_3");
        sol.addTransactionItem("sendingsol_receivingjolnar_PNs_convoys");
        sol.addTransactionItem("sendingsol_receivingjolnar_PNs_generic1");
        sol.addTransactionItem("sendingsol_receivingjolnar_Comms_3");

        assertThat(BrokeredTransactionService.noteBoundForPlayArea(game, sol, jolnar))
                .isEmpty();
    }

    @Test
    void approvalsSurviveASaveAndReload() {
        BrokeredTransaction transaction =
                accepted(BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan, arborec)));
        BrokeredTransactionService.recordApproval(game, transaction, hacan);

        BrokeredTransaction reloaded = BrokeredTransaction.decode(
                sol, jolnar, game.getStoredValue(BrokeredTransactionService.pendingKey(sol, jolnar)));

        assertThat(reloaded.requestId()).isEqualTo(transaction.requestId());
        assertThat(reloaded.brokerFactions()).containsExactly("hacan", "arborec");
        assertThat(reloaded.approvals()).isEqualTo(Set.of("hacan"));
        assertThat(reloaded.accepted()).isTrue();
    }

    private BrokeredTransaction accepted(BrokeredTransaction transaction) {
        return BrokeredTransactionService.markAccepted(game, transaction);
    }
}
