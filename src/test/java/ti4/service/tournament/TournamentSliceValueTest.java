package ti4.service.tournament;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.Map;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.service.statistics.milty.SliceFeature;
import ti4.service.statistics.milty.SliceProfile;
import ti4.service.statistics.milty.SliceShapes.Shape;
import ti4.service.tournament.TournamentSliceValue.Anomaly;
import ti4.service.tournament.TournamentSliceValue.Slice;
import ti4.testUtils.BaseTi4Test;

class TournamentSliceValueTest extends BaseTi4Test {

    @Test
    void theSliceIsReadFromTheTemplateSeatOfThePlayersHome() {
        Game game = new Game();
        game.setMapTemplateID("6pStandard");
        // 6pStandard seat 1: home 301, slice tiles at 302, 318, 201, 202, 101.
        seat(game, "p1", "sol", "301");
        game.setTile(new Tile("01", "301"));
        game.setTile(new Tile("19", "302")); // Wellon 1/2, cybernetic skip
        game.setTile(new Tile("26", "318")); // Lodor 3/1, alpha wormhole
        game.setTile(new Tile("41", "201")); // gravity rift
        game.setTile(new Tile("42", "202")); // nebula
        game.setTile(new Tile("44", "101")); // asteroid field
        // A player whose home is not a template home seat gets no slice.
        seat(game, "p2", "hacan", "105");
        game.setTile(new Tile("16", "105"));

        Map<String, Slice> slices = TournamentSliceValue.byUserId(game);

        assertThat(slices).containsOnlyKeys("p1");
        Slice slice = slices.get("p1");
        assertThat(slice.resources()).isEqualTo(4);
        assertThat(slice.influence()).isEqualTo(3);
        // Draft value: Wellon 2 inf ×0.9 + skip 1, Lodor 3 res ×0.8 + alpha 0.5, gravity rift 0.5.
        assertThat(slice.value()).isEqualTo(6.2);
        assertThat(slice.techSkips()).isEqualTo(1);
        assertThat(slice.wormholes()).isEqualTo(1);
        assertThat(slice.anomalies())
                .isEqualTo(EnumSet.of(Anomaly.ASTEROID_FIELD, Anomaly.NEBULA, Anomaly.GRAVITY_RIFT));
    }

    @Test
    void aHomeThatMovedAwayStillFindsTheSeatThroughTheStatsAnchor() {
        // Ghoti's home follows their flagship (mobile_command), so the home tile is no seat to go by.
        Game game = new Game();
        game.setMapTemplateID("6pStandard");
        Player ghoti = game.addPlayer("p1", "p1");
        ghoti.setFaction("ghoti");
        ghoti.setColor("blue");
        ghoti.setPlayerStatsAnchorPosition("301");
        game.setTile(new Tile("19", "302"));

        assertThat(TournamentSliceValue.byUserId(game)).containsOnlyKeys("p1");
    }

    @Test
    void slicesAlsoCarryTheCoreDraftedAndSixTileShapes() {
        Game game = new Game();
        game.setMapTemplateID("6pStandard");
        seat(game, "p1", "sol", "301");
        // Seat 1 in draft order: 302, 201, 318, the 5th tile at 202, then 101.
        place(game, "19:302", "20:201", "21:318", "44:202", "22:101");
        // Seat 6's 5th tile at 212 is the one on seat 1's other side.
        place(game, "23:317", "24:211", "27:315", "41:212", "28:106");

        Map<Shape, SliceProfile> shapes =
                TournamentSliceValue.byUserId(game).get("p1").shapes();

        assertThat(shapes.get(Shape.CORE).features())
                .doesNotContain(SliceFeature.ASTEROID_FIELD, SliceFeature.GRAVITY_RIFT);
        assertThat(shapes.get(Shape.DRAFTED).features())
                .contains(SliceFeature.ASTEROID_FIELD)
                .doesNotContain(SliceFeature.GRAVITY_RIFT);
        assertThat(shapes.get(Shape.SIX_TILES).features())
                .contains(SliceFeature.ASTEROID_FIELD, SliceFeature.GRAVITY_RIFT);
    }

    private static void place(Game game, String... tilesAtPositions) {
        for (String tileAtPosition : tilesAtPositions) {
            String[] parts = tileAtPosition.split(":");
            game.setTile(new Tile(parts[0], parts[1]));
        }
    }

    @Test
    void gamesWithoutAMapTemplateHaveNoSliceData() {
        Game game = new Game();
        seat(game, "p1", "sol", "301");
        game.setTile(new Tile("01", "301"));

        assertThat(TournamentSliceValue.byUserId(game)).isEmpty();
    }

    private static void seat(Game game, String userId, String faction, String home) {
        Player player = game.addPlayer(userId, userId);
        player.setFaction(faction);
        player.setColor("blue");
        player.setHomeSystemPosition(home);
    }
}
