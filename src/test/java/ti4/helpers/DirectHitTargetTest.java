package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.service.player.PlayerColorService;
import ti4.testUtils.BaseTi4Test;

class DirectHitTargetTest extends BaseTi4Test {

    private static final String ACTIVE_POSITION = "101";

    private Game game;
    private Player bastion;
    private Player nekro;
    private Tile activeSystem;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("Direct Hit Targets");
        game.setupNeutralPlayer("gray");
        bastion = addPlayer("bastion");
        nekro = addPlayer("nekro");

        activeSystem = new Tile("37", ACTIVE_POSITION);
        game.setTile(activeSystem);
        game.setActivePlayerID(nekro.getUserID());
        game.setActiveSystem(ACTIVE_POSITION);
    }

    @Test
    void damagedNekroCruiserWithCopiedSaturnEngineIsATarget() {
        nekro.addTech("se2");
        addDamagedShip(UnitType.Cruiser);

        assertThat(ButtonHelperActionCards.directHitTargetButtons(bastion, game, activeSystem))
                .hasSize(1);
    }

    @Test
    void damagedUpgradedDreadnoughtIsNotATarget() {
        nekro.addTech("dn2");
        addDamagedShip(UnitType.Dreadnought);

        assertThat(ButtonHelperActionCards.directHitTargetButtons(bastion, game, activeSystem))
                .isEmpty();
    }

    private void addDamagedShip(UnitType type) {
        UnitKey ship = Units.getUnitKey(type, nekro.getColorID());
        activeSystem.addUnit("space", ship, 1);
        activeSystem.addUnitDamage("space", ship, 1);
    }

    private Player addPlayer(String faction) {
        Player player = game.addPlayer(faction, faction);
        FactionModel model = Mapper.getFaction(faction);
        player.setFaction(game, faction);
        player.setColor(PlayerColorService.getPreferredColor(player));
        player.setUnitsOwned(new HashSet<>(model.getUnits()));
        return player;
    }
}
