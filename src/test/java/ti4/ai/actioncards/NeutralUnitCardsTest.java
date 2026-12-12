package ti4.ai.actioncards;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.game.Tile;
import ti4.helpers.Constants;
import ti4.helpers.Units.UnitType;
import ti4.service.map.FractureService;
import ti4.testUtils.BaseTi4Test;

class NeutralUnitCardsTest extends BaseTi4Test {

    private static final String NEBULA = "42";
    private static final String EMPTY = "46";

    private CardTable table;
    private Tile home;
    private String next;

    @BeforeEach
    void setUp() {
        table = new CardTable();
        table.nekro.setTacticalCC(3);
        table.nekro.setStrategicCC(2);
        home = table.game.getTileByPosition(AiTestGame.HOME);
        next = AiTestGame.neighbourOf(AiTestGame.HOME);
        table.ships(table.nekro, home, UnitType.Dreadnought, 2);
    }

    private Optional<Plan> plan(String alias) {
        return AiActionCards.of(alias).orElseThrow().planFor(table.game, table.nekro);
    }

    private Optional<Plan> plan(String alias, PlayMoment moment) {
        return AiActionCards.of(alias).orElseThrow().planFor(table.game, table.nekro, moment);
    }

    @Test
    void aSeatHoldingBraveTheVoidPostsThePirateInAnAnomalyItCanAttackNextTurn() {
        table.system(NEBULA, next);
        table.nekro.setSecret("btv");

        Plan plan = plan("piratecontract1").orElseThrow();

        assertThat(plan.target()).isEqualTo(next);
        assertThat(plan.value()).isPositive();
    }

    @Test
    void withoutACombatSecretThePirateIsNotPostedInAnAnomalyForASetup() {
        table.system(NEBULA, next);

        assertThat(plan("piratecontract1")).isEmpty();
    }

    @Test
    void aSetupIsNotPlayedJustBeforePassingBecauseThereIsNoLaterAttack() {
        table.system(NEBULA, next);
        table.nekro.setSecret("btv");

        assertThat(plan("piratecontract1", PlayMoment.BEFORE_PASSING)).isEmpty();
    }

    @Test
    void theSetupSystemMayBeNextToTheSeatsOwnFleet() {
        table.system(EMPTY, next);
        table.nekro.setSecret("dyp");
        table.ships(table.nekro, home, UnitType.Cruiser, 1);

        assertThat(plan("piratecontract2").orElseThrow().target()).isEqualTo(next);
    }

    @Test
    void theHomebrewTheodisiContractIsNotATeCard() {
        assertThat(AiActionCards.of("piratecontractll")).isEmpty();
        assertThat(AiActionCards.of("piratecontract4")).isPresent();
    }

    // PIRATE_OWN_ROUTE: the Fracture with an ingress next to Nekro's home, so Nekro's route to Styx runs home ->
    // ingress -> frac2 or frac6 -> frac3 or frac5 -> Styx. A Sol cruiser on frac1 makes frac2 a place that blocks Sol.
    private void fractureBesideHome() {
        FractureService.spawnFracture(null, table.game);
        Tile ingress = table.system("26", next);
        ingress.addToken(Constants.TOKEN_INGRESS, "space");
        table.ships(table.sol, table.game.getTileByPosition("frac1"), UnitType.Cruiser, 1);
    }

    private double contract(String position) {
        return NeutralUnitCards.contractValue(table.game, table.nekro, position, PlayMoment.IN_TURN);
    }

    // Sol is two points from the goal, so a Pirate Fleet on frac2 would deny a contender and is worth playing there
    // unless it cuts Nekro's own last lane.
    @Test
    void thePirateIsNotPostedOnTheLastOpenEgressToStyx() {
        fractureBesideHome();
        table.ships(table.sol, table.game.getTileByPosition("frac6"), UnitType.Cruiser, 1);
        table.game.setVp(10);
        table.points(table.sol, 8);

        assertThat(contract("frac2")).isEqualTo(Double.NEGATIVE_INFINITY);
        assertThat(NeutralUnitCards.fleetValue(table.game, table.nekro, "frac2", PlayMoment.IN_TURN))
                .isEqualTo(Double.NEGATIVE_INFINITY);
        assertThat(plan("piratecontract1"))
                .hasValueSatisfying(found -> assertThat(found.target()).isNotEqualTo("frac2"));

        AiExperiments.disable(table.nekro, Set.of(Experiment.PIRATE_OWN_ROUTE));
        assertThat(contract("frac2")).isGreaterThan(Double.NEGATIVE_INFINITY);
        assertThat(NeutralUnitCards.fleetValue(table.game, table.nekro, "frac2", PlayMoment.IN_TURN))
                .isGreaterThan(Double.NEGATIVE_INFINITY);
    }

    @Test
    void thePirateMayCloseOneLaneWhileTheOtherStaysOpen() {
        fractureBesideHome();

        double withRule = contract("frac2");
        AiExperiments.disable(table.nekro, Set.of(Experiment.PIRATE_OWN_ROUTE));

        assertThat(withRule).isGreaterThan(Double.NEGATIVE_INFINITY).isEqualTo(contract("frac2"));
    }

    @Test
    void thePirateIsNeverPostedOnStyxBySeatTakingIt() {
        fractureBesideHome();

        assertThat(contract("frac4")).isEqualTo(Double.NEGATIVE_INFINITY);

        AiExperiments.disable(table.nekro, Set.of(Experiment.PIRATE_OWN_ROUTE));
        assertThat(contract("frac4")).isGreaterThan(Double.NEGATIVE_INFINITY);
    }

    @Test
    void aSeatNotTakingStyxKeepsTheOldPirateChoice() {
        fractureBesideHome();
        table.ships(table.sol, table.game.getTileByPosition("frac6"), UnitType.Cruiser, 1);
        AiExperiments.disable(table.nekro, Set.of(Experiment.STYX_TAKE));

        assertThat(contract("frac2")).isGreaterThan(Double.NEGATIVE_INFINITY);
    }
}
