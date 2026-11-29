package ti4.ai.trade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

/**
 * Cybernetic Enhancements (L1Z1X, "ce": one extra command token in the status phase) is traded at the table for 2 trade
 * goods, unless the game likely ends this round. Here Nekro stands in for L1Z1X: it owns the note and holds it as hand
 * number 7. The buyer values it at 3 and the owner gives it up for 1, so 2 is the one price both sides take.
 */
class CyberneticEnhancementsTest extends BaseTi4Test {

    private static final String CE = "ce";

    private TradeTable table;
    private Player nekro;
    private Player sol;

    @BeforeEach
    void setUp() {
        table = TradeTable.withAiSol();
        nekro = table.nekro;
        sol = table.sol;
        table.game.setVp(10);
        table.game.setRound(3);
        table.nekroAndSolNeighbour();
        nekro.addOwnedPromissoryNoteByID(CE);
        nekro.setPromissoryNote(CE, 7);
        table.stock(nekro, 3, 0);
        table.stock(sol, 4, 4);
        table.points(nekro, 3);
        table.points(sol, 3);
    }

    private List<NoteDeals.Option> sales() {
        return NoteDeals.best(table.context(), List.of(sol)).stream()
                .filter(option -> option.deal().notes("nekro").contains("7"))
                .toList();
    }

    @Test
    void isWorthAboutTwoTradeGoodsToBothSides() {
        assertThat(NotesForTrade.receiveValue(table.game, sol, CE)).isCloseTo(3.0, within(1e-9));
        assertThat(NotesForTrade.giveCost(table.game, nekro, sol, CE)).isCloseTo(1.0, within(1e-9));
    }

    @Test
    void theOwnerSellsItForTwoTradeGoods() {
        assertThat(sales()).isNotEmpty();
        assertThat(sales())
                .allMatch(option -> option.deal().total("sol", ItemType.TRADE_GOODS) == 2
                        && option.deal().items().size() == 2);
    }

    // Sol is two points from the goal: the game likely ends this round, so the extra token is worth nothing and the
    // owner does not put it up for sale.
    @Test
    void isNeitherSoldNorWantedInTheLikelyLastRound() {
        table.points(sol, 5);

        assertThat(CyberneticEnhancements.lastRoundLikely(table.game)).isTrue();
        assertThat(NotesForTrade.receiveValue(table.game, sol, CE)).isCloseTo(0.25, within(1e-9));
        assertThat(NoteDeals.candidates(table.game, nekro, sol, 4))
                .noneMatch(deal -> deal.notes("nekro").contains("7"));
    }
}
