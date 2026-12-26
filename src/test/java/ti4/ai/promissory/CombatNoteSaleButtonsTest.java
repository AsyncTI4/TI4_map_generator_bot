package ti4.ai.promissory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.ai.AiTestGame;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.TransactionHelper;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

// A buyer pressing Buy gets War Funding and pays Letnev one trade good in a single transaction; the services that
// touch Discord are replaced by stand-ins that record the items and apply them. The handler re-checks that the offer
// still belongs to this combat (game round, active player, combat round) and that the sale is still a legal
// transaction (LRR 94: active player, neighbours) before running it.
class CombatNoteSaleButtonsTest extends BaseTi4Test {

    private static final String POSITION = "401";
    private static final String NEXT_DOOR = "402";
    private static final String SPACE = "space";

    private AiTestGame test;
    private Game game;
    private Player letnev;
    private Player buyer;
    private Tile nextDoor;
    private final List<String> order = new ArrayList<>();
    private MockedStatic<MessageHelper> messages;
    private MockedStatic<ButtonHelper> buttons;
    private MockedStatic<TransactionHelper> transactions;
    private ButtonInteractionEvent event;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.aiIsActive("action");
        game = test.game;
        letnev = test.addSeat(AiTestGame.SECOND_AI_ID, "letnev", "green");
        letnev.addOwnedPromissoryNoteByID("war_funding");
        letnev.setPromissoryNote("war_funding", 9);
        letnev.setTg(0);
        buyer = test.nekro;
        buyer.setTg(2);
        Tile tile = test.place("26", POSITION);
        test.units(tile, SPACE, buyer, UnitType.Dreadnought, 3);
        test.units(tile, SPACE, test.sol, UnitType.Dreadnought, 3);
        nextDoor = test.place("27", NEXT_DOOR);
        test.units(nextDoor, SPACE, letnev, UnitType.Cruiser, 1);
        game.setActiveSystem(POSITION);
        // Both sides rolled round 1 and the buyer missed two dice.
        game.setStoredValue("combatRoundTrackernekro" + POSITION + SPACE, "1");
        game.setStoredValue("combatRoundTrackersol" + POSITION + SPACE, "1");
        game.setStoredValue("warFundingRollsnekro", ";2_5_dreadnought");
        event = mock(ButtonInteractionEvent.class);
        messages = mockStatic(MessageHelper.class);
        buttons = mockStatic(ButtonHelper.class);
        transactions = mockStatic(TransactionHelper.class);
        transactions
                .when(() -> TransactionHelper.acceptTransactionOffer(any(), any(), any(), any()))
                .thenAnswer(invocation -> {
                    order.addAll(letnev.getTransactionItemsWithPlayer(buyer));
                    letnev.removePromissoryNote("war_funding");
                    buyer.setPromissoryNote("war_funding");
                    buyer.setTg(buyer.getTg() - 1);
                    letnev.setTg(letnev.getTg() + 1);
                    letnev.clearTransactionItemsWithPlayer(buyer);
                    return null;
                });
    }

    @AfterEach
    void tearDown() {
        transactions.close();
        buttons.close();
        messages.close();
    }

    private String buyButton(Player player) {
        return "noteSaleBuy_wf_" + POSITION + "_space_2_1_nekro_" + player.getFaction();
    }

    private String declineButton(Player player) {
        return "noteSaleNo_wf_" + POSITION + "_space_2_1_nekro_" + player.getFaction();
    }

    private void assertRefused() {
        assertThat(order).isEmpty();
        assertThat(letnev.getPromissoryNotes()).containsKey("war_funding");
        messages.verify(() -> MessageHelper.sendMessageToChannel(any(), contains("no longer on offer")));
    }

    @Test
    void buyingHandsOverTheNoteAndPaysLetnev() {
        CombatNoteSaleButtons.buy(event, game, buyer, buyButton(buyer));

        assertThat(order).containsExactly("sendingletnev_receivingnekro_PNs_9", "sendingnekro_receivingletnev_TGs_1");
        assertThat(buyer.getPromissoryNotes()).containsKey("war_funding");
        assertThat(letnev.getTg()).isEqualTo(1);
    }

    // The record lets both AI seats mark this turn's transaction between them as used.
    @Test
    void buyingRecordsTheSale() {
        CombatNoteSaleButtons.buy(event, game, buyer, buyButton(buyer));

        assertThat(game.getStoredValue(CombatNoteSale.SOLD_KEY + "wf"))
                .contains(";letnev;nekro;wf_" + POSITION + "_space_2_1_nekro_nekro;");
    }

    @Test
    void theNoteIsGoneOnceSold() {
        CombatNoteSaleButtons.buy(event, game, buyer, buyButton(buyer));
        order.clear();

        CombatNoteSaleButtons.buy(event, game, buyer, buyButton(buyer));

        assertThat(order).isEmpty();
        messages.verify(() -> MessageHelper.sendMessageToChannel(any(), contains("no longer on offer")));
    }

    @Test
    void theOfferLapsesOnceTheNextRoundIsRolled() {
        game.setStoredValue("combatRoundTrackernekro" + POSITION + SPACE, "2");

        CombatNoteSaleButtons.buy(event, game, buyer, buyButton(buyer));

        assertRefused();
    }

    @Test
    void theOfferLapsesWhenTheBuyerHasNoMissesLeft() {
        game.removeStoredValue("warFundingRollsnekro");

        CombatNoteSaleButtons.buy(event, game, buyer, buyButton(buyer));

        assertRefused();
    }

    // A stale button from a combat in the same system in an earlier game round.
    @Test
    void anOfferFromAnEarlierGameRoundIsRefused() {
        game.setRound(3);

        CombatNoteSaleButtons.buy(event, game, buyer, buyButton(buyer));

        assertRefused();
    }

    // A stale button from another player's turn, pressed when the buyer is active again.
    @Test
    void anOfferMadeOnAnotherPlayersTurnIsRefused() {
        CombatNoteSaleButtons.buy(event, game, buyer, "noteSaleBuy_wf_" + POSITION + "_space_2_1_sol_nekro");

        assertRefused();
    }

    // LRR 94: only the active player may transact.
    @Test
    void aBuyerWhoIsNoLongerActiveIsRefused() {
        test.isActive(test.sol, "action");

        CombatNoteSaleButtons.buy(event, game, buyer, buyButton(buyer));

        assertRefused();
    }

    // LRR 94: only neighbours may transact.
    @Test
    void aSellerWhoIsNoLongerANeighbourIsRefused() {
        nextDoor.removeAllUnits(letnev.getColor());

        CombatNoteSaleButtons.buy(event, game, buyer, buyButton(buyer));

        assertRefused();
    }

    @Test
    void aSellerWhoNowHasAPlanetInTheSystemIsRefused() {
        letnev.addPlanet("lodor");

        CombatNoteSaleButtons.buy(event, game, buyer, buyButton(buyer));

        assertRefused();
    }

    @Test
    void aBuyerWhoLeftTheFightIsRefused() {
        game.getTileByPosition(POSITION).removeAllUnits(buyer.getColor());

        CombatNoteSaleButtons.buy(event, game, buyer, buyButton(buyer));

        assertRefused();
    }

    @Test
    void aBuyerWithoutTradeGoodsChangesNothing() {
        buyer.setTg(0);

        CombatNoteSaleButtons.buy(event, game, buyer, buyButton(buyer));

        assertThat(order).isEmpty();
        messages.verify(
                () -> MessageHelper.sendEphemeralMessageToEventChannel(any(), contains("no longer has enough")));
    }

    @Test
    void aPressByAnotherPlayerIsIgnored() {
        CombatNoteSaleButtons.buy(event, game, test.sol, buyButton(buyer));
        CombatNoteSaleButtons.decline(event, game, test.sol, declineButton(buyer));

        assertThat(order).isEmpty();
        buttons.verifyNoInteractions();
    }

    @Test
    void decliningOnlyRemovesThatBuyersButtons() {
        CombatNoteSaleButtons.decline(event, game, buyer, declineButton(buyer));

        buttons.verify(
                () -> ButtonHelper.deleteButtonsWithPartialID(event, "_wf_" + POSITION + "_space_2_1_nekro_nekro"));
    }
}
