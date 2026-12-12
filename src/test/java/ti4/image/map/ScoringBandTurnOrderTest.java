package ti4.image.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.image.playerarea.ScoringBand.OrderRow;
import ti4.image.playerarea.ScoringBand.Seat;
import ti4.model.Mapper;
import ti4.service.fow.FogViewer;
import ti4.testUtils.BaseTi4Test;

class ScoringBandTurnOrderTest extends BaseTi4Test {

    private Game game;
    private Player viewer;
    private Player ally;
    private Player stranger;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("turn-order-strip-test");
        game.setFowMode(true);
        viewer = seat("111", "sol", "blue", 5);
        ally = seat("222", "hacan", "yellow", 2);
        stranger = seat("333", "jolnar", "purple", 1);
        // Alliance membership is the simplest way to let the viewer see one rival's stats and not the other's.
        viewer.addAllianceMember(ally.getFaction());
        game.setPhaseOfGame("action");
        game.updateActivePlayer(ally);
        ally.setPassed(true);
    }

    private Player seat(String userId, String faction, String color, int strategyCard) {
        Player player = game.addPlayer(userId, faction);
        player.setFaction(game, faction);
        player.setColor(color);
        player.setUnitsOwned(new HashSet<>(Mapper.getFaction(faction).getUnits()));
        player.addSC(strategyCard);
        return player;
    }

    private static List<Seat> seats(List<OrderRow> rows) {
        return rows.stream().flatMap(row -> row.seats().stream()).toList();
    }

    private static FogView privateView(Game game, Player viewer) {
        return FogView.of(game, new FogViewer(game, true, viewer));
    }

    @Test
    void privateFogShowsOnlySeatsWhoseStatsTheViewerSeesInInitiativeOrder() {
        List<Seat> seats = seats(ScoringBandSection.turnOrder(game, privateView(game, viewer)));

        assertEquals(List.of(2, 5), seats.stream().map(Seat::initiative).toList());
        assertTrue(seats.getFirst().passed());
    }

    @Test
    void privateFogNeverMarksTheActiveSeat() {
        List<Seat> seats = seats(ScoringBandSection.turnOrder(game, privateView(game, viewer)));

        assertFalse(seats.stream().anyMatch(Seat::active));
    }

    @Test
    void privateFogDropsTheStripWhenOnlyTheViewerIsVisible() {
        assertTrue(
                ScoringBandSection.turnOrder(game, privateView(game, stranger)).isEmpty());
    }

    @Test
    void gmAndNonFogViewsShowEverySeatAndTheActivePlayer() {
        List<Seat> seats = seats(ScoringBandSection.turnOrder(game, FogView.unfogged(game)));

        assertEquals(List.of(1, 2, 5), seats.stream().map(Seat::initiative).toList());
        assertEquals(
                List.of(false, true, false), seats.stream().map(Seat::active).toList());
    }
}
