package ti4.ai.trade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import ti4.ai.AiTestGame;
import ti4.ai.eval.DecidingSeat;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// Deals Nekro plans with Sol must come out the same whichever notes Sol secretly holds. Sol owns its Trade Agreement,
// Ceasefire and Military Support; in the second game it has swapped one of them for a note nobody saw move.
class HiddenNotesDealTest extends BaseTi4Test {

    private TradeTable table;
    private Player nekro;
    private Player sol;
    private Tile lodor;

    @BeforeEach
    void setUp() {
        table = TradeTable.withAiSol();
        nekro = table.nekro;
        sol = table.sol;
        table.game.setRound(3);
        table.nekroAndSolNeighbour();
        table.stock(sol, 0, 0);
        lodor = table.test.place("26", TradeTable.BESIDE_NEKRO);
        sol.addPlanet("lodor");
        table.test.units(lodor, "space", sol, UnitType.Cruiser, 1);
        table.test.units(lodor, "lodor", sol, UnitType.Infantry, 2);
        table.test.units(lodor, "lodor", sol, UnitType.Mech, 1);
        for (String note : List.of("blue_ta", "blue_cf", "ms")) {
            sol.addOwnedPromissoryNoteByID(note);
            sol.setPromissoryNote(note);
        }
    }

    private void solSecretlySwapped(String note) {
        sol.removePromissoryNote(note);
        sol.setPromissoryNote("red_ta");
    }

    private <T> T byNekro(Supplier<T> plan) {
        return DecidingSeat.of(nekro, plan);
    }

    private Optional<Deal> demand() {
        return byNekro(
                () -> Extortion.demandOf(table.game, nekro, sol, lodor, 0).map(Extortion.Demand::deal));
    }

    @Test
    void aDemandDoesNotShowWhichNotesTheVictimHolds() {
        Optional<Deal> before = demand();
        assertThat(before)
                .map(deal -> deal.notes("sol"))
                .hasValueSatisfying(notes -> assertThat(notes).isNotEmpty());
        String asked = NotesForTrade.aliasOf(
                        sol, before.orElseThrow().notes("sol").getFirst())
                .orElseThrow();

        solSecretlySwapped(asked);

        assertThat(demand()).isEqualTo(before);
    }

    // Weighing whether Sol would pay used to open its secrets and action cards too.
    @Test
    void weighingADemandNeverLooksAtSecretsOrActionCards() {
        table.stock(sol, 0, 6);
        sol.setSecret("dhw");
        sol.setActionCard("sabo1");
        Player spy = Mockito.spy(sol);
        table.game.getPlayers().put(spy.getUserID(), spy);

        byNekro(() -> Extortion.demandOf(table.game, nekro, spy, lodor, 0));
        byNekro(() -> ComponentValues.give(
                table.game, spy, nekro, new DealItem("sol", "nekro", ItemType.FRAGMENTS, "CRF1"), 1.0));
        byNekro(() -> NotesForTrade.politicalSecretValue(table.game, spy, spy));

        verify(spy, never()).getSecretsUnscored();
        verify(spy, never()).getActionCards();
    }

    @Test
    void theNoteSolWouldGiveUpFirstIsGuessedNotRead() {
        Optional<String> before = byNekro(() -> NotesForTrade.leastHarmful(table.game, sol, nekro));

        solSecretlySwapped(before.orElseThrow());

        assertThat(byNekro(() -> NotesForTrade.leastHarmful(table.game, sol, nekro)))
                .isEqualTo(before);
    }

    // Nekro asks Sol for Military Support as long as it could still be in Sol's hand.
    @Test
    void askingForMilitarySupportDoesNotShowWhetherSolStillHoldsIt() {
        table.test.units(table.test.nekroHome(), "space", nekro, UnitType.Carrier, 1);
        table.stock(nekro, 0, 3);
        sol.setStrategicCC(0);
        nekro.addSC(1);
        sol.addSC(2);
        table.test.isActive(nekro, "action");
        assertThat(MilitarySupport.wantsInfantry(table.game, nekro)).isTrue();

        solSecretlySwapped("ms");

        assertThat(byNekro(() -> MilitarySupportDeals.buy(
                                table.test.contextFor(
                                        nekro,
                                        Set.of(),
                                        AiTestGame.NOW,
                                        TradeButtons.entry("various-nekro", AiTestGame.NOW)),
                                List.of(sol))
                        .map(AiTestGame::pressedId)))
                .contains("transaction");
    }
}
