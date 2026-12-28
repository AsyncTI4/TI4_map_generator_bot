package ti4.testUtils;

import java.util.ArrayList;
import java.util.HashSet;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.model.FactionModel;
import ti4.model.MapPositionMapper;
import ti4.model.Mapper;

/** A small in-memory game with a Nekro and a Sol seat, for tests that need units on a board. */
public final class TestTable {

    public static final String HOME = "301";
    public static final String THIRD_SEAT_ID = "200000000000000003";

    public final Game game;
    public final Player nekro;
    public final Player sol;

    public TestTable() {
        game = new Game();
        game.setName("test-table");
        game.setRound(2);
        game.setActiveSystem("");
        nekro = addSeat("200000000000000001", "nekro", "black");
        sol = addSeat("200000000000000002", "sol", "blue");
    }

    public Player addSeat(String userId, String faction, String color) {
        FactionModel model = Mapper.getFaction(faction);
        Player player = game.addPlayer(userId, model.getFactionName());
        player.setFaction(game, faction);
        player.setColor(color);
        player.setUnitsOwned(new HashSet<>(model.getUnits()));
        player.setFactionTechs(model.getFactionTech());
        if (model.getStartingTech() != null) player.setTechs(new ArrayList<>(model.getStartingTech()));
        return player;
    }

    /** Nekro's home system (tile 08, Mordai II) at {@link #HOME}, controlled and with a space dock. */
    public Tile nekroHome() {
        Tile home = place("08", HOME);
        nekro.addPlanet("mordaiii");
        units(home, "mordaiii", nekro, UnitType.Spacedock, 1);
        return home;
    }

    public Tile place(String tileId, String position) {
        Tile tile = new Tile(tileId, position);
        game.setTile(tile);
        return tile;
    }

    public void units(Tile tile, String holder, Player player, UnitType type, int count) {
        tile.addUnit(holder, Units.getUnitKey(type, player.getColor()), count);
    }

    /** First board position adjacent to {@code position}. */
    public static String neighbourOf(String position) {
        return MapPositionMapper.getAdjacentTilePositions(position).stream()
                .filter(candidate -> !"x".equals(candidate))
                .findFirst()
                .orElseThrow();
    }
}
