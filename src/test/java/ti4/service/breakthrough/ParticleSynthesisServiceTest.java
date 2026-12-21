package ti4.service.breakthrough;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

class ParticleSynthesisServiceTest extends BaseTi4Test {

    private static final String PARTICLE_SYNTHESIS = "ghostbt";
    private static final String POSITION = "101";

    private Game game;
    private Player creuss;
    private Tile lodor;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("particle-synthesis-test");
        creuss = game.addPlayer("creuss-user", "ghost");
        creuss.setFaction(game, "ghost");
        creuss.setColor("blue");
        // Lodor holds one alpha wormhole.
        lodor = new Tile("26", POSITION);
        game.setTile(lodor);
    }

    @Test
    void noDiscountWithoutTheBreakthroughUnlocked() {
        creuss.addBreakthrough(PARTICLE_SYNTHESIS);

        assertThat(ParticleSynthesisService.productionDiscount(game, creuss, lodor))
                .isZero();
    }

    @Test
    void discountsOnePerWormholeInTheSystem() {
        unlockParticleSynthesis();
        lodor.addToken("token_whbeta.png", Constants.SPACE);

        assertThat(ParticleSynthesisService.productionDiscount(game, creuss, lodor))
                .isEqualTo(2);
    }

    @Test
    void noDiscountWithoutATile() {
        unlockParticleSynthesis();

        assertThat(ParticleSynthesisService.productionDiscount(game, creuss, null))
                .isZero();
    }

    // The Creuss flagship is a delta wormhole, but a flagship produced in this build was not in the
    // system when the units were produced, so its wormhole does not reduce their cost.
    @Test
    void flagshipProducedInThisBuildDoesNotCountItsOwnWormhole() {
        unlockParticleSynthesis();
        placeCreussFlagship();
        creuss.produceUnit("fs_" + POSITION + "_" + Constants.SPACE);

        assertThat(lodor.getWormholes(game)).hasSize(2);
        assertThat(ParticleSynthesisService.productionDiscount(game, creuss, lodor))
                .isEqualTo(1);
    }

    @Test
    void flagshipAlreadyInTheSystemCountsItsWormhole() {
        unlockParticleSynthesis();
        placeCreussFlagship();
        creuss.produceUnit("cv_" + POSITION + "_" + Constants.SPACE);

        assertThat(ParticleSynthesisService.productionDiscount(game, creuss, lodor))
                .isEqualTo(2);
    }

    @Test
    void applyingTheDiscountRecordsItAsSpent() {
        unlockParticleSynthesis();

        ParticleSynthesisService.applyProductionDiscount(game, creuss, lodor);

        assertThat(creuss.getSpentThingsThisWindow()).containsExactly("ghostbt1");
    }

    @Test
    void applyingAZeroDiscountRecordsNothing() {
        unlockParticleSynthesis();
        Tile emptySpace = new Tile("19", "102");
        game.setTile(emptySpace);

        ParticleSynthesisService.applyProductionDiscount(game, creuss, emptySpace);

        assertThat(creuss.getSpentThingsThisWindow()).isEmpty();
    }

    // The payment prompt shows the discount and running total before the player spends anything,
    // so a discount that covers the whole cost is visible without spending and resetting.
    @Test
    void paymentPromptShowsTheDiscountBeforeAnythingIsSpent() {
        unlockParticleSynthesis();
        game.setStoredValue("producedUnitCostFor" + creuss.getFaction(), "1");
        ParticleSynthesisService.applyProductionDiscount(game, creuss, lodor);

        String prompt = Helper.paymentPromptWithSpentThings("Pay a cost of 1.", creuss, game, "res");

        // Nothing has been exhausted yet, so the summary must not claim otherwise.
        assertThat(prompt)
                .startsWith("Pay a cost of 1.\nDiscounts already applied:\n> ")
                .doesNotContain("exhausted the following")
                .contains("_Particle Synthesis_ for a 1 resource discount")
                .contains("for a total spend of 1 resource (preceding build cost 1 resources)")
                .doesNotContain("WARNING");
    }

    @Test
    void paymentPromptIsUnchangedWhenNothingIsDiscounted() {
        String prompt = Helper.paymentPromptWithSpentThings("Pay a cost of 3.", creuss, game, "res");

        assertThat(prompt).isEqualTo("Pay a cost of 3.");
    }

    // A flagship left in the produced units by an earlier build was in the system before this one starts.
    @Test
    void discountBeforeProducingCountsEveryWormholeInTheSystem() {
        unlockParticleSynthesis();
        placeCreussFlagship();
        creuss.produceUnit("fs_" + POSITION + "_" + Constants.SPACE);

        assertThat(ParticleSynthesisService.discountBeforeProducing(game, creuss, lodor))
                .isEqualTo(2);
    }

    @Test
    void productionSummaryCountsTheDiscountInTheTotal() {
        unlockParticleSynthesis();
        lodor.addToken("token_whbeta.png", Constants.SPACE);
        creuss.setTg(3);

        assertThat(ButtonHelper.getListOfStuffAvailableToSpend(creuss, game, lodor, true))
                .contains("You also have _Particle Synthesis_ for 2 resources.")
                .contains("you may spend up to 5 during the PRODUCTION.");
    }

    @Test
    void summaryWithoutATotalStillShowsTheDiscount() {
        unlockParticleSynthesis();

        assertThat(ButtonHelper.getListOfStuffAvailableToSpend(creuss, game, lodor))
                .contains("You also have _Particle Synthesis_ for 1 resource.")
                .doesNotContain("you may spend up to");
    }

    @Test
    void summaryOmitsTheDiscountInASystemWithoutWormholes() {
        unlockParticleSynthesis();
        creuss.setTg(3);
        Tile emptySpace = new Tile("19", "102");
        game.setTile(emptySpace);

        assertThat(ButtonHelper.getListOfStuffAvailableToSpend(creuss, game, emptySpace, true))
                .doesNotContain("Particle Synthesis")
                .contains("you may spend up to 3 during the PRODUCTION.");
    }

    private void placeCreussFlagship() {
        creuss.addOwnedUnitByID("ghost_flagship");
        lodor.addUnit(Constants.SPACE, Units.getUnitKey(UnitType.Flagship, creuss.getColorID()), 1);
    }

    private void unlockParticleSynthesis() {
        creuss.addBreakthrough(PARTICLE_SYNTHESIS);
        creuss.setBreakthroughUnlocked(PARTICLE_SYNTHESIS, true);
    }
}
