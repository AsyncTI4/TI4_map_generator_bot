package ti4.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

// By round 3 every seat's cards-info thread is full of standing menus and leftovers the AI never presses. Only a
// decision the seat really still owes may stop the probe from drawing a world at a branch point.
class StatusHorizonOwedDecisionTest extends BaseTi4Test {

    @Test
    void standingMenusAndLeftoversAreNotOwed() {
        AiTestGame test = new AiTestGame();
        for (String handler : new String[] {
            "refreshTechInfo",
            "refreshInfoButtons",
            "transaction",
            "getModifyTiles",
            "preDeclineSC_5_yes",
            "queueScPick_3",
            "rescindOffer_red",
            "deleteButtons",
            "resolvePreassignment_Pre Pass sol",
            "topAgenda_412",
            "newTransact_TGs_rainbow_yellow",
            "sendOffer_yellow",
            "resetOffer_yellow"
        }) {
            assertThat(StatusHorizonProbe.isOwed(test.game, test.sol, false, handler))
                    .as(handler)
                    .isFalse();
        }
    }

    @Test
    void openOffersAndTokenGainsAreOwed() {
        AiTestGame test = new AiTestGame();
        for (String handler : new String[] {"acceptOffer_red_2", "rejectOffer_red", "increase_tactic_cc", "resetCCs"}) {
            assertThat(StatusHorizonProbe.isOwed(test.game, test.sol, false, handler))
                    .as(handler)
                    .isTrue();
        }
    }

    // The engine keeps a seat's transaction items after the offer is sent and after it is rejected, so a leftover
    // panel next to items is no unfinished trade. The panel only blocks while the seat's AI is still building an offer.
    @Test
    void aTradePanelIsOwedOnlyWhileTheSeatIsBuildingAnOffer() {
        AiTestGame test = new AiTestGame();
        test.sol.addTransactionItem("sendingsol_receivingnekro_TGs_2");

        assertThat(StatusHorizonProbe.isOwed(test.game, test.sol, false, "sendOffer_black"))
                .isFalse();
        assertThat(StatusHorizonProbe.isOwed(test.game, test.sol, true, "sendOffer_black"))
                .isTrue();
        assertThat(StatusHorizonProbe.isOwed(test.game, test.sol, true, "newTransact_TGs_rainbow_black"))
                .isTrue();
    }

    @Test
    void aHandLimitDiscardIsOwedOnlyWhileOverTheLimit() {
        AiTestGame test = new AiTestGame();
        test.game.setActionCards(
                new ArrayList<>(Mapper.getDeck("action_cards_pok").getNewDeck()));
        assertThat(StatusHorizonProbe.isOwed(test.game, test.sol, false, "ac_discard_from_hand_1"))
                .isFalse();

        for (int i = 0; i < 9; i++) test.game.drawActionCard(test.sol.getUserID());

        assertThat(StatusHorizonProbe.isOwed(test.game, test.sol, false, "ac_discard_from_hand_1"))
                .isTrue();
    }

    // Rescinding an offer clears the offerer's items, and a newer offer takes over the number; the engine refuses to
    // accept either, yet the receiver's post keeps its Accept and Reject buttons.
    @Test
    void onlyTheLatestOfferWithItemsIsAlive() {
        AiTestGame test = new AiTestGame();
        test.game.setStoredValue("offerFromnekroTosol", "15");
        test.nekro.addTransactionItem("sendingnekro_receivingsol_TGs_2");

        assertThat(StatusHorizonProbe.isDeadOffer(test.game, test.sol, "acceptOffer_black_15"))
                .isFalse();
        assertThat(StatusHorizonProbe.isDeadOffer(test.game, test.sol, "acceptOffer_black_15_BMD_"))
                .isFalse();
        assertThat(StatusHorizonProbe.isDeadOffer(test.game, test.sol, "acceptOffer_black_14"))
                .as("superseded")
                .isTrue();

        test.nekro.clearTransactionItemsWithPlayer(test.sol);
        assertThat(StatusHorizonProbe.isDeadOffer(test.game, test.sol, "acceptOffer_black_15"))
                .as("rescinded")
                .isTrue();
        assertThat(StatusHorizonProbe.isDeadOffer(test.game, test.sol, "rejectOffer_black"))
                .isFalse();
    }
}
