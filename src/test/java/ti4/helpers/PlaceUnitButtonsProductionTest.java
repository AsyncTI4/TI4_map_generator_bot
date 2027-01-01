package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

/** Listing the planets for a free placement must not touch a build that is still running. */
class PlaceUnitButtonsProductionTest extends BaseTi4Test {

    private static final String FLAGSHIP_IN_HOME_SYSTEM = "fs_101_space";

    private Game game;
    private Player player;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("place-unit-buttons");
        player = game.addPlayer("yinUser", "Yin Player");
        player.setFaction(game, "yin");
        player.setColor("red");
        player.setUnitsOwned(new HashSet<>(Mapper.getFaction("yin").getUnits()));
        game.setTile(new Tile("03", "101"));
        player.setHomeSystemPosition("101");
        player.addPlanet("darien");
        player.produceUnit(FLAGSHIP_IN_HOME_SYSTEM);
    }

    // One live caller spells it "skipBuild", and some append a suffix.
    @ParameterizedTest
    @ValueSource(strings = {"placeOneNDone_skipbuild", "placeOneNDone_skipBuild", "placeOneNDone_skipbuildorbital"})
    void freePlacementKeepsTheRunningBuild(String prefix) {
        assertThat(Helper.getPlanetPlaceUnitButtons(player, game, "2gf", prefix))
                .hasSize(1);
        assertThat(player.getCurrentProducedUnits()).containsOnlyKeys(FLAGSHIP_IN_HOME_SYSTEM);

        assertThat(Helper.getHSPlanetPlaceUnitButtons(player, game, "mech", prefix))
                .hasSize(1);
        assertThat(player.getCurrentProducedUnits()).containsOnlyKeys(FLAGSHIP_IN_HOME_SYSTEM);
    }

    @ParameterizedTest
    @ValueSource(strings = {"place", "placeOneNDone_dontskip"})
    void paidPlacementStartsANewBuild(String prefix) {
        Helper.getPlanetPlaceUnitButtons(player, game, "sd", prefix);

        assertThat(player.getCurrentProducedUnits()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"place", "placeOneNDone_dontskip"})
    void paidHomeSystemPlacementStartsANewBuild(String prefix) {
        Helper.getHSPlanetPlaceUnitButtons(player, game, "mech", prefix);

        assertThat(player.getCurrentProducedUnits()).isEmpty();
    }

    @Test
    void productionMenuStartsANewBuild() {
        Helper.getPlaceUnitButtons(null, player, game, game.getTileByPosition("101"), "tacticalAction", "place");

        assertThat(player.getCurrentProducedUnits()).isEmpty();
    }
}
