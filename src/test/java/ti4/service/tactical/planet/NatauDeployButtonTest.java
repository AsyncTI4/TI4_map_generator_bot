package ti4.service.tactical.planet;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Constants;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

class NatauDeployButtonTest extends BaseTi4Test {
    private static final String ACTIVE_POSITION = "000";
    private static final String ANOMALY_POSITION = "101";

    private Game game;
    private Player natau;
    private Tile activeTile;
    private Tile anomalyTile;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        natau = game.addPlayer("natau-user", "Natau");
        natau.setFaction(game, "natau");
        natau.setColor("red");
        natau.setUnitsOwned(new HashSet<>(List.of("cruiser", "natau_mech")));

        activeTile = new Tile("26", ACTIVE_POSITION);
        anomalyTile = new Tile("42", ANOMALY_POSITION);
        game.setTile(activeTile);
        game.setTile(anomalyTile);
        game.setActiveSystem(ACTIVE_POSITION);
    }

    @Test
    void requiresAnomalyToContainOwnersShip() {
        activeTile.addUnit(Constants.SPACE, Units.getUnitKey(UnitType.Cruiser, natau.getColorID()), 1);

        assertThat(NatauDeployButton.canDeploy(game, natau, ACTIVE_POSITION)).isFalse();

        anomalyTile.addUnit(Constants.SPACE, Units.getUnitKey(UnitType.Cruiser, natau.getColorID()), 1);

        assertThat(NatauDeployButton.canDeploy(game, natau, ACTIVE_POSITION)).isTrue();
    }

    @Test
    void allowsDeploymentWhenActiveSystemIsTheAnomalyWithOwnersShip() {
        anomalyTile.addUnit(Constants.SPACE, Units.getUnitKey(UnitType.Cruiser, natau.getColorID()), 1);
        game.setActiveSystem(ANOMALY_POSITION);

        assertThat(NatauDeployButton.canDeploy(game, natau, ANOMALY_POSITION)).isTrue();
    }
}
