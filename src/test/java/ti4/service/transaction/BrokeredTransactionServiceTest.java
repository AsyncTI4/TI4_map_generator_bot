package ti4.service.transaction;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.TestGameHarness;
import ti4.service.transaction.BetrayalReplay.Haul;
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
    private Player winnu;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setPhaseOfGame("action");
        sol = addPlayer("1", "sol", "blue");
        jolnar = addPlayer("2", "jolnar", "purple");
        hacan = addPlayer("3", "hacan", "yellow");
        arborec = addPlayer("4", "arborec", "green");
        winnu = addPlayer("5", "winnu", "orange");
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

    @Test
    void aChainSurvivesARealSaveAndReload() {
        // Approvals and Betrays are stored marks on each broker, so a reload must keep both.
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game saved = harness.load();
            List<Player> players = saved.getRealPlayers();
            Player sender = players.get(0);
            Player receiver = players.get(1);
            List<Player> route = List.of(players.get(2), players.get(3), players.get(4));
            BrokeredTransaction transaction = BrokeredTransactionService.markAccepted(
                    saved, BrokeredTransactionService.startRequest(saved, sender, receiver, route));
            BrokeredTransaction approved = BrokeredTransactionService.recordApproval(saved, transaction, route.get(0));
            BrokeredTransactionService.recordBetrayal(saved, approved, route.get(2));

            Game reloaded = harness.saveAndReload(saved);
            BrokeredTransaction loaded = BrokeredTransaction.decode(
                    reloaded.getPlayer(sender.getUserID()),
                    reloaded.getPlayer(receiver.getUserID()),
                    reloaded.getStoredValue(BrokeredTransactionService.pendingKey(sender, receiver)));

            assertThat(loaded.brokerFactions())
                    .containsExactlyElementsOf(
                            route.stream().map(Player::getFaction).toList());
            assertThat(loaded.approvals()).containsExactly(route.get(0).getFaction());
            assertThat(loaded.betrayals()).containsExactly(route.get(2).getFaction());
            assertThat(loaded.accepted()).isTrue();
        }
    }

    @Test
    void onlySidesSendingGoodsCanBeBetrayed() {
        sol.addTransactionItem("sendingsol_receivingjolnar_Comms_3");
        BrokeredTransaction oneWay =
                accepted(BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan)));
        assertThat(BrokeredTransactionService.sidesWithGoods(oneWay)).containsExactly(sol);

        sol.addTransactionItem("sendingjolnar_receivingsol_TGs_2");
        assertThat(BrokeredTransactionService.sidesWithGoods(oneWay)).containsExactly(sol, jolnar);
        assertThat(BrokeredTransactionService.goodsFrom(oneWay, jolnar))
                .containsExactly("sendingjolnar_receivingsol_TGs_2");
    }

    @Test
    void debtAndDealTermsAreNotGoodsABrokerCanKeep() {
        // An offer of only debt or deal terms gets no Betray button.
        sol.addTransactionItem("sendingjolnar_receivingsol_SendDebt_2");
        sol.addTransactionItem("sendingsol_receivingjolnar_details_Iwillvoteforyou");
        BrokeredTransaction transaction =
                accepted(BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan)));

        assertThat(BrokeredTransactionService.sidesWithGoods(transaction)).isEmpty();
    }

    @Test
    void whenSolsTurnComesFirstHacanReceivesFirstAndKeepsSolsGoods() {
        // Sol → Hacan → Arborec → Jol-Nar, both ways, Hacan and Arborec both betray.
        assertThat(BetrayalReplay.firstHauls(
                        List.of(sol, hacan, arborec, jolnar),
                        List.of(hacan, arborec),
                        List.of(sol, jolnar),
                        List.of(sol, jolnar, hacan, arborec)))
                .containsExactly(new Haul(hacan, sol));
    }

    @Test
    void whenJolNarsTurnComesFirstArborecReceivesFirstAndKeepsJolNarsGoods() {
        assertThat(BetrayalReplay.firstHauls(
                        List.of(sol, hacan, arborec, jolnar),
                        List.of(hacan, arborec),
                        List.of(sol, jolnar),
                        List.of(jolnar, sol, hacan, arborec)))
                .containsExactly(new Haul(arborec, jolnar));
    }

    @Test
    void aHandOffCanHappenOnTheBrokersTurnToo() {
        // On Hacan's turn Hacan may transact with Sol, so Sol's goods reach Hacan before Jol-Nar's turn.
        assertThat(BetrayalReplay.firstHauls(
                        List.of(sol, hacan, arborec, jolnar),
                        List.of(hacan, arborec),
                        List.of(sol, jolnar),
                        List.of(hacan, jolnar, sol, arborec)))
                .containsExactly(new Haul(hacan, sol));
    }

    @Test
    void honestBrokersPassGoodsAlongUntilTheyReachTheBetrayer() {
        // On Hacan's turn Sol hands to Hacan and Hacan hands on to Winnu; Winnu passes to Arborec on Winnu's turn.
        assertThat(BetrayalReplay.firstHauls(
                        List.of(sol, hacan, winnu, arborec, jolnar),
                        List.of(arborec),
                        List.of(sol),
                        List.of(hacan, sol, winnu, arborec, jolnar)))
                .containsExactly(new Haul(arborec, sol));
    }

    @Test
    void theBetrayerClosestToTheSenderGetsTheSendersGoods() {
        assertThat(BetrayalReplay.firstHauls(
                        List.of(sol, hacan, winnu, arborec, jolnar),
                        List.of(winnu, arborec),
                        List.of(sol),
                        List.of(arborec, jolnar, winnu, sol, hacan)))
                .containsExactly(new Haul(winnu, sol));
    }

    @Test
    void goodsFromBothSidesReachingABetrayerOnTheSameTurnAreAllKept() {
        // On Hacan's turn both Sol and Jol-Nar hand their goods to Hacan.
        assertThat(BetrayalReplay.firstHauls(
                        List.of(sol, hacan, jolnar), List.of(hacan), List.of(sol, jolnar), List.of(hacan, sol, jolnar)))
                .containsExactlyInAnyOrder(new Haul(hacan, sol), new Haul(hacan, jolnar));
    }

    @Test
    void aBetrayerInTheMiddleKeepsBothSidesWhenBothNeighborsHandOverOnTheirTurn() {
        // Sol's turn: Sol hands to Hacan. Jol-Nar's turn: Jol-Nar hands to Arborec.
        // Winnu's turn: Winnu transacts with both neighbors and receives both sides' goods.
        assertThat(BetrayalReplay.firstHauls(
                        List.of(sol, hacan, winnu, arborec, jolnar),
                        List.of(winnu),
                        List.of(sol, jolnar),
                        List.of(sol, jolnar, winnu, hacan, arborec)))
                .containsExactlyInAnyOrder(new Haul(winnu, sol), new Haul(winnu, jolnar));
    }

    @Test
    void theReplayStartsFromTheActivePlayerInInitiativeOrderAndSkipsPassedPlayers() {
        sol.addSC(1);
        jolnar.addSC(2);
        hacan.addSC(3);
        arborec.addSC(4);
        winnu.addSC(5);
        game.setActivePlayerID(hacan.getUserID());
        jolnar.setPassed(true);

        assertThat(BrokeredTransactionService.turnCycle(game)).containsExactly(hacan, arborec, winnu, sol, jolnar);

        sol.addTransactionItem("sendingsol_receivingjolnar_Comms_3");
        sol.addTransactionItem("sendingjolnar_receivingsol_TGs_2");
        BrokeredTransaction transaction =
                accepted(BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(arborec, hacan)));
        BrokeredTransaction plotted = BrokeredTransactionService.recordBetrayal(
                game, BrokeredTransactionService.recordBetrayal(game, transaction, arborec), hacan);

        // Hacan's turn: Jol-Nar has passed but still hands goods to Hacan on Hacan's turn.
        assertThat(BrokeredTransactionService.firstHauls(game, plotted)).containsExactly(new Haul(hacan, jolnar));
    }

    @Test
    void aBetrayalStaysSecretUntilEveryBrokerAnswers() {
        // Arborec looks like any unanswered broker, and Hacan can still decline and call the offer off.
        BrokeredTransaction transaction =
                accepted(BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan, arborec)));

        BrokeredTransaction plotted = BrokeredTransactionService.recordBetrayal(game, transaction, arborec);

        assertThat(plotted.everyBrokerAnswered()).isFalse();
        assertThat(plotted.waitingOn(game)).containsExactly(hacan, arborec);
        assertThat(BrokeredTransactionService.awaitingAnswerFrom(game, hacan, answerId(transaction)))
                .isNotNull();
    }

    @Test
    void aDeclineHidesEveryBetrayal() {
        BrokeredTransaction transaction =
                accepted(BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan, arborec)));
        BrokeredTransactionService.recordBetrayal(game, transaction, arborec);

        // Declining clears the request, so nothing is left for the Betray to settle on.
        game.removeStoredValue(BrokeredTransactionService.pendingKey(sol, jolnar));

        assertThat(BrokeredTransactionService.awaitingAnswerFrom(game, arborec, answerId(transaction)))
                .isNull();
    }

    @Test
    void theLastAnswerSettlesTheBetrayal() {
        BrokeredTransaction transaction =
                accepted(BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan, arborec)));
        BrokeredTransaction plotted = BrokeredTransactionService.recordBetrayal(game, transaction, arborec);

        BrokeredTransaction answered = BrokeredTransactionService.recordApproval(game, plotted, hacan);

        assertThat(answered.everyBrokerAnswered()).isTrue();
        assertThat(answered.waitingOn(game))
                .as("the betrayer never approves, so the offer cannot complete honestly")
                .containsExactly(arborec);
    }

    @Test
    void aBrokerWhoBetrayedCannotAnswerAgain() {
        BrokeredTransaction transaction =
                accepted(BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan, arborec)));

        BrokeredTransactionService.recordBetrayal(game, transaction, arborec);

        assertThat(BrokeredTransactionService.awaitingAnswerFrom(game, arborec, answerId(transaction)))
                .isNull();
    }

    @Test
    void betrayButtonsFromAnEarlierRequestAreStale() {
        BrokeredTransaction first =
                accepted(BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan)));
        accepted(BrokeredTransactionService.startRequest(game, sol, jolnar, List.of(hacan)));

        assertThat(BrokeredTransactionService.awaitingAnswerFrom(game, hacan, answerId(first)))
                .isNull();
    }

    private BrokeredTransaction accepted(BrokeredTransaction transaction) {
        return BrokeredTransactionService.markAccepted(game, transaction);
    }
}
