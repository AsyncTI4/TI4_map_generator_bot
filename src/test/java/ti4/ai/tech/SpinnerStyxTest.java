package ti4.ai.tech;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.eval.FracturePrize;
import ti4.ai.perception.PromptButton;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.service.map.FractureService;
import ti4.testUtils.BaseTi4Test;

// Yin Spinner places 2 infantry on a planet the seat controls or in a space area with its ships. Under SPINNER_STYX a
// held Styx (1 victory point, lost with the planet) comes first, ahead of the home dock; while Styx is still to take,
// ships waiting in the Fracture get the infantry so they can land without a trip home.
class SpinnerStyxTest extends BaseTi4Test {

    private static final String PREFIX = "FFCC_nekro_placeOneNDone_skipbuild_2gf_";

    private AiTestGame test;
    private Tile styx;
    private String dockPlanet;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        Tile home = test.nekroHome();
        dockPlanet = home.getPlanetUnitHolders().stream()
                .filter(planet -> planet.getUnitCount(UnitType.Spacedock, test.nekro.getColor()) > 0)
                .findFirst()
                .orElseThrow()
                .getName();
        FractureService.spawnFracture(null, test.game);
        styx = test.game.getTileFromPlanet(FracturePrize.STYX);
    }

    private double score(String target) {
        PromptButton button =
                new PromptButton(0, PREFIX + target, "placeOneNDone_skipbuild_2gf_" + target, "nekro", "spin", false);
        return TechRules.spinnerScore(test.game, test.nekro, button);
    }

    @Test
    void aHeldStyxGetsTheInfantryBeforeTheHomeDock() {
        test.nekro.addPlanet(FracturePrize.STYX);

        assertThat(score(FracturePrize.STYX)).isGreaterThan(score(dockPlanet));
    }

    @Test
    void withoutTheFlagTheHomeDockStillComesFirst() {
        test.nekro.addPlanet(FracturePrize.STYX);
        AiExperiments.disable(test.nekro, Set.of(Experiment.SPINNER_STYX));

        assertThat(score(FracturePrize.STYX)).isLessThan(score(dockPlanet));
    }

    @Test
    void shipsInTheFractureTakeTheInfantryWhileStyxIsStillToTake() {
        test.units(styx, "space", test.nekro, UnitType.Carrier, 1);

        assertThat(score(styx.getPosition())).isGreaterThan(score(dockPlanet));
    }

    @Test
    void onceStyxIsHeldTheFractureShipsAreNoLongerStaged() {
        // The garrison on Styx itself is the better use then.
        test.units(styx, "space", test.nekro, UnitType.Carrier, 1);
        test.nekro.addPlanet(FracturePrize.STYX);

        assertThat(score(styx.getPosition())).isLessThan(score(dockPlanet));
        assertThat(score(FracturePrize.STYX)).isGreaterThan(score(styx.getPosition()));
    }

    @Test
    void aFullCarrierIsNotStaged() {
        test.units(styx, "space", test.nekro, UnitType.Carrier, 1);
        test.units(styx, "space", test.nekro, UnitType.Infantry, 6);

        assertThat(score(styx.getPosition())).isLessThan(score(dockPlanet));
    }
}
