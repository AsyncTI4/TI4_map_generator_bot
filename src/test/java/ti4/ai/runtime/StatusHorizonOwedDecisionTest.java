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
            assertThat(StatusHorizonProbe.isOwed(test.game, test.sol, handler))
                    .as(handler)
                    .isFalse();
        }
    }

    @Test
    void openOffersAndTokenGainsAreOwed() {
        AiTestGame test = new AiTestGame();
        for (String handler : new String[] {"acceptOffer_red_2", "rejectOffer_red", "increase_tactic_cc", "resetCCs"}) {
            assertThat(StatusHorizonProbe.isOwed(test.game, test.sol, handler))
                    .as(handler)
                    .isTrue();
        }
    }

    // An AI that abandons an empty draft leaves its trade panel up; the panel only blocks while it holds items.
    @Test
    void aTradePanelIsOwedOnlyWhileItHoldsItems() {
        AiTestGame test = new AiTestGame();
        assertThat(StatusHorizonProbe.isOwed(test.game, test.sol, "sendOffer_black"))
                .isFalse();

        test.sol.addTransactionItem("sendingsol_receivingnekro_TGs_2");

        assertThat(StatusHorizonProbe.isOwed(test.game, test.sol, "sendOffer_black"))
                .isTrue();
    }

    @Test
    void aHandLimitDiscardIsOwedOnlyWhileOverTheLimit() {
        AiTestGame test = new AiTestGame();
        test.game.setActionCards(
                new ArrayList<>(Mapper.getDeck("action_cards_pok").getNewDeck()));
        assertThat(StatusHorizonProbe.isOwed(test.game, test.sol, "ac_discard_from_hand_1"))
                .isFalse();

        for (int i = 0; i < 9; i++) test.game.drawActionCard(test.sol.getUserID());

        assertThat(StatusHorizonProbe.isOwed(test.game, test.sol, "ac_discard_from_hand_1"))
                .isTrue();
    }
}
