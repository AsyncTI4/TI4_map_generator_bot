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
import ti4.helpers.ButtonHelper;
import ti4.helpers.TransactionHelper;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

// A buyer pressing Buy gets War Funding and pays Letnev one trade good in a single transaction; the services that
// touch Discord are replaced by stand-ins that record the items and apply them.
class CombatNoteSaleButtonsTest extends BaseTi4Test {

    private static final String POSITION = "401";

    private AiTestGame test;
    private Game game;
    private Player letnev;
    private Player buyer;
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
        return "noteSaleBuy_wf_" + POSITION + "_space_0_" + player.getFaction();
    }

    private String declineButton(Player player) {
        return "noteSaleNo_wf_" + POSITION + "_space_0_" + player.getFaction();
    }

    @Test
    void buyingHandsOverTheNoteAndPaysLetnev() {
        CombatNoteSaleButtons.buy(event, game, buyer, buyButton(buyer));

        assertThat(order).containsExactly("sendingletnev_receivingnekro_PNs_9", "sendingnekro_receivingletnev_TGs_1");
        assertThat(buyer.getPromissoryNotes()).containsKey("war_funding");
        assertThat(letnev.getTg()).isEqualTo(1);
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
    void theOfferLapsesOnceTheBuyerHasRolled() {
        game.setStoredValue("combatRoundTrackernekro" + POSITION + "space", "1");

        CombatNoteSaleButtons.buy(event, game, buyer, buyButton(buyer));

        assertThat(order).isEmpty();
        assertThat(letnev.getPromissoryNotes()).containsKey("war_funding");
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

        buttons.verify(() -> ButtonHelper.deleteButtonsWithPartialID(event, "_wf_" + POSITION + "_space_0_nekro"));
    }
}
