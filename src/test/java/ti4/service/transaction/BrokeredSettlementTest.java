package ti4.service.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.service.actioncard.LieInWaitService;
import ti4.service.transaction.BrokeredSettlement.RelayedItem;
import ti4.service.transaction.BrokeredSettlement.Step;
import ti4.testUtils.BaseTi4Test;

/**
 * A brokered offer settles as the chain of transactions it stands for: Sol → Hacan → Arborec → Jol-Nar.
 * Offer items live on the offerer (Sol) in "sending<faction>_receiving<faction>_<thing>_<detail>" form.
 */
class BrokeredSettlementTest extends BaseTi4Test {

    private Game game;
    private Player sol;
    private Player hacan;
    private Player arborec;
    private Player jolnar;
    private MockedStatic<MessageHelper> messageHelper;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("test-brokered-settlement");
        game.setPhaseOfGame("action");
        sol = addPlayer("1", "sol", "blue");
        hacan = addPlayer("2", "hacan", "yellow");
        arborec = addPlayer("3", "arborec", "green");
        jolnar = addPlayer("4", "jolnar", "purple");
        messageHelper = mockStatic(MessageHelper.class);
    }

    @AfterEach
    void tearDown() {
        messageHelper.close();
    }

    @Test
    void commoditiesReachTheReceiverAsTradeGoodsAndBrokersEndEven() {
        sol.setCommodities(3);
        offer(sol, jolnar, "Comms", "3");

        settle();

        assertThat(sol.getCommodities()).isZero();
        assertThat(jolnar.getTg()).isEqualTo(3);
        assertThat(jolnar.getCommodities()).isZero();
        assertThat(hacan.getTg()).isZero();
        assertThat(arborec.getTg()).isZero();
    }

    @Test
    void aWashThroughTheChainEndsLikeAWashBetweenNeighbors() {
        sol.setCommodities(3);
        jolnar.setCommodities(2);
        offer(sol, jolnar, "Comms", "3");
        offer(jolnar, sol, "Comms", "2");

        settle();

        assertThat(sol.getTg()).isEqualTo(2);
        assertThat(jolnar.getTg()).isEqualTo(3);
        assertThat(List.of(sol.getCommodities(), jolnar.getCommodities(), hacan.getTg(), arborec.getTg()))
                .containsOnly(0);
    }

    @Test
    void cardsArePassedOnByWhateverNumberEachHolderGivesThem() {
        sol.setPromissoryNote("blue_ta", 11);
        sol.setActionCard("sabo1", 33);
        offer(sol, jolnar, "PNs", "11");
        offer(sol, jolnar, "ACs", "33");

        settle();

        assertThat(jolnar.getPromissoryNotes()).containsKey("blue_ta");
        assertThat(jolnar.getActionCards()).containsKey("sabo1");
        assertThat(hacan.getPromissoryNotes()).doesNotContainKey("blue_ta");
        assertThat(arborec.getActionCards()).doesNotContainKey("sabo1");
        assertThat(sol.getPromissoryNotes()).doesNotContainKey("blue_ta");
    }

    @Test
    void debtPassesStraightBetweenSenderAndReceiver() {
        offer(sol, jolnar, "SendDebt", "2");

        settle();

        assertThat(jolnar.getDebtTokenCount("blue")).isEqualTo(2);
        assertThat(hacan.getDebtTokenCount("blue")).isZero();
        assertThat(arborec.getDebtTokenCount("yellow")).isZero();
    }

    @Test
    void aBrokersOwnDraftWithTheirNeighborSurvivesTheSettlement() {
        sol.setTg(1);
        offer(sol, jolnar, "TGs", "1");
        String hacansDraft = "sendinghacan_receivingarborec_TGs_5";
        hacan.addTransactionItem(hacansDraft);

        settle();

        assertThat(jolnar.getTg()).isEqualTo(1);
        assertThat(hacan.getTransactionItems()).containsExactly(hacansDraft);
    }

    @Test
    void theOfferIsClearedOnceSettled() {
        sol.setTg(1);
        offer(sol, jolnar, "TGs", "1");

        settle();

        assertThat(sol.getTransactionItemsWithPlayer(jolnar)).isEmpty();
    }

    @Test
    void eachStepResolvesItsOwnTransactionForLieInWait() {
        sol.setTg(1);
        offer(sol, jolnar, "TGs", "1");

        try (MockedStatic<LieInWaitService> lieInWait = mockStatic(LieInWaitService.class)) {
            settle();

            lieInWait.verify(() -> LieInWaitService.check(sol, hacan, game));
            lieInWait.verify(() -> LieInWaitService.check(hacan, arborec, game));
            lieInWait.verify(() -> LieInWaitService.check(arborec, jolnar, game));
            lieInWait.verify(() -> LieInWaitService.check(any(), any(), any()), times(3));
            lieInWait.verify(() -> LieInWaitService.check(sol, jolnar, game), never());
        }
    }

    @Test
    void aOneWayOfferIsOneTransactionPerStep() {
        List<Step> steps = BrokeredSettlement.steps(chain(), List.of(item(sol)), List.of());

        assertThat(steps).extracting(Step::giver).containsExactly(sol, hacan, arborec);
        assertThat(steps).extracting(Step::taker).containsExactly(hacan, arborec, jolnar);
    }

    @Test
    void aTwoWayOfferSwapsAtTheReceiverThenTravelsBack() {
        // The receiver's side cannot leave before it is accepted, so it joins the last step and then walks back.
        List<Step> steps = BrokeredSettlement.steps(chain(), List.of(item(sol)), List.of(item(jolnar)));

        assertThat(steps).extracting(Step::giver).containsExactly(sol, hacan, arborec, hacan, sol);
        assertThat(steps).extracting(Step::taker).containsExactly(hacan, arborec, jolnar, arborec, hacan);
        assertThat(steps.get(2).back()).isNotEmpty();
    }

    @Test
    void onlyGoodsAChainCanPassOnAreRelayable() {
        offer(sol, jolnar, "TGs", "2");
        offer(sol, jolnar, "SendDebt", "1");
        offer(sol, jolnar, "details", "pay later");
        assertThat(BrokeredSettlement.canRelay(sol, jolnar)).isTrue();

        offer(sol, jolnar, "Planets", "mr");
        assertThat(BrokeredSettlement.canRelay(sol, jolnar)).isFalse();
    }

    @Test
    void unnamedCardsAreNotRelayable() {
        offer(sol, jolnar, "PNs", "generic1");

        assertThat(BrokeredSettlement.canRelay(sol, jolnar)).isFalse();
    }

    @Test
    void aBetrayerKeepsWhatReachesThemAsTradeGoodsAndTheRelayStopsThere() {
        sol.setCommodities(3);
        offer(sol, jolnar, "Comms", "3");

        settleBetrayed(Map.of(sol, arborec));

        assertThat(arborec.getTg()).isEqualTo(3);
        assertThat(List.of(sol.getCommodities(), hacan.getTg(), jolnar.getTg())).containsOnly(0);
    }

    @Test
    void goodsNobodyKeptStayHome() {
        sol.setTg(2);
        jolnar.setTg(5);
        offer(sol, jolnar, "TGs", "2");
        offer(jolnar, sol, "TGs", "5");

        settleBetrayed(Map.of(sol, hacan));

        assertThat(hacan.getTg()).isEqualTo(2);
        assertThat(jolnar.getTg()).isEqualTo(5);
        assertThat(sol.getTg()).isZero();
        assertThat(arborec.getTg()).isZero();
    }

    @Test
    void aBetrayerCanKeepBothSidesGoods() {
        sol.setTg(2);
        jolnar.setTg(5);
        offer(sol, jolnar, "TGs", "2");
        offer(jolnar, sol, "TGs", "5");

        settleBetrayed(Map.of(sol, hacan, jolnar, hacan));

        assertThat(hacan.getTg()).isEqualTo(7);
        assertThat(List.of(sol.getTg(), arborec.getTg(), jolnar.getTg())).containsOnly(0);
    }

    @Test
    void debtIsNeverAppliedWhenABetrayalLands() {
        // The deal did not complete, so the debt it promised does not change hands.
        sol.setTg(1);
        offer(sol, jolnar, "TGs", "1");
        offer(sol, jolnar, "SendDebt", "2");

        settleBetrayed(Map.of(sol, hacan));

        assertThat(jolnar.getDebtTokenCount("blue")).isZero();
        assertThat(sol.getTransactionItemsWithPlayer(jolnar)).isEmpty();
    }

    @Test
    void onlyTheStepsBringingGoodsToEachKeeperRun() {
        List<Step> steps = BrokeredSettlement.stepsToKeepers(
                chain(), List.of(item(sol)), List.of(item(jolnar)), Optional.of(arborec), Optional.of(hacan));

        assertThat(steps)
                .extracting(
                        step -> step.giver().getFaction() + ">" + step.taker().getFaction())
                .containsExactly("sol>hacan", "hacan>arborec", "arborec>jolnar", "hacan>arborec");
    }

    private Player addPlayer(String userId, String faction, String color) {
        Player player = game.addPlayer(userId, faction);
        player.setFaction(faction);
        player.setColor(color);
        return player;
    }

    private void offer(Player from, Player to, String thing, String detail) {
        sol.addTransactionItem(
                "sending" + from.getFaction() + "_receiving" + to.getFaction() + "_" + thing + "_" + detail);
    }

    private List<Player> chain() {
        return List.of(sol, hacan, arborec, jolnar);
    }

    private RelayedItem item(Player origin) {
        return new RelayedItem(origin, "TGs", "1");
    }

    private void settleBetrayed(Map<Player, Player> keeperBySide) {
        BrokeredSettlement.settleBetrayed(
                game, sol, List.of(hacan, arborec), jolnar, keeperBySide, mock(ButtonInteractionEvent.class));
    }

    private void settle() {
        BrokeredSettlement.settle(game, sol, List.of(hacan, arborec), jolnar, mock(ButtonInteractionEvent.class));
    }
}
