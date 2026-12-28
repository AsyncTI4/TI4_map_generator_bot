package ti4.ai.trade;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

// War Funding (Letnev) and Tekklar Legion (Sardakk) change hands only in the combat they are used in, through
// CombatNoteSale. Ordinary deals never price the owner's copy, so it is never the "least harmful" note either; a
// player holding someone else's copy may still trade it.
class CombatWindowNotesTest extends BaseTi4Test {

    @Test
    void theOwnerNeverGivesWarFundingOrTekklarLegionInADeal() {
        TradeTable table = TradeTable.withAiSol();
        Player nekro = table.nekro;
        nekro.addOwnedPromissoryNoteByID("war_funding");
        nekro.setPromissoryNote("war_funding", 1);
        nekro.addOwnedPromissoryNoteByID("tekklar");
        nekro.setPromissoryNote("tekklar", 2);

        assertThat(NotesForTrade.giveCost(table.game, nekro, table.sol, "war_funding"))
                .isInfinite();
        assertThat(NotesForTrade.giveCost(table.game, nekro, table.sol, "tekklar"))
                .isInfinite();
        assertThat(NotesForTrade.leastHarmful(table.game, nekro, table.sol).orElse(""))
                .isNotIn("war_funding", "tekklar");
    }

    @Test
    void aHolderMayStillTradeAForeignCopy() {
        TradeTable table = TradeTable.withAiSol();
        Player letnev = table.humanSeat("letnev", "green");
        letnev.addOwnedPromissoryNoteByID("war_funding");
        table.nekro.setPromissoryNote("war_funding", 1);

        assertThat(NotesForTrade.giveCost(table.game, table.nekro, table.sol, "war_funding"))
                .isFinite();
    }
}
