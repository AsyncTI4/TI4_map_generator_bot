package ti4.ai.strategy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.eval.CommanderGoals;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

// Commanders that unlock from what is on the board (Saar, Titans, Creuss) make those pieces worth more until they
// are unlocked, and factions without a hand-written table research what their human players research.
class CommanderGoalsTest extends BaseTi4Test {

    private static final String SEAT = "7100000555555556";

    private AiTestGame test;

    @BeforeEach
    void setUp() {
        ResearchPlan.forgetAll();
        test = new AiTestGame();
    }

    @AfterEach
    void tearDown() {
        ResearchPlan.forgetAll();
    }

    private Player seat(String faction) {
        Player seat = test.addSeat(SEAT, faction, "red");
        Mapper.getFaction(faction).getLeaders().forEach(seat::addLeader);
        return seat;
    }

    private static void without(Player seat, Experiment experiment) {
        seat.setStoredValue(AiExperiments.DISABLED_KEY, experiment.name());
    }

    // Wellon is worth one resource, too poor for an ordinary forward dock, but a floating factory produces 5 anywhere,
    // and the third one unlocks Rowl Sarrig.
    @Test
    void saarPlacesFloatingFactoriesOnPoorPlanetsToo() {
        Player saar = seat("saar");
        saar.setUnitsOwned(Set.of("saar_spacedock"));
        test.place("19", "101");
        saar.addPlanet("wellon");

        assertThat(StructurePolicy.next(test.game, saar)).contains(StructurePolicy.SPACE_DOCK);
        assertThat(StructurePolicy.bestSecondary(test.game, saar))
                .get()
                .extracting(StructurePolicy.Placement::unit)
                .isEqualTo(StructurePolicy.SPACE_DOCK);

        assertThat(CommanderGoals.dockValue(test.game, saar)).isPositive();
        without(saar, Experiment.FACTION_GOALS);
        assertThat(StructurePolicy.next(test.game, saar)).contains(StructurePolicy.PDS);
    }

    // A floating factory sits in space, so the planet below it looks empty: the next one goes to another system.
    @Test
    void saarSpreadsItsFactoriesOverSystems() {
        Player saar = seat("saar");
        saar.setUnitsOwned(Set.of("saar_spacedock"));
        Tile lodor = test.place("26", "101");
        test.place("19", "102");
        saar.addPlanet("lodor");
        saar.addPlanet("wellon");
        test.units(lodor, "space", saar, UnitType.Spacedock, 1);

        assertThat(StructurePolicy.planetFor(test.game, saar, StructurePolicy.SPACE_DOCK, List.of("lodor", "wellon")))
                .contains("wellon");
    }

    @Test
    void titansValueStructuresMoreTheCloserTungstantusIs() {
        Player titans = seat("titans");
        Tile lodor = test.place("26", "101");
        double first = CommanderGoals.structureValue(test.game, titans);
        test.units(lodor, "lodor", titans, UnitType.Pds, 4);
        double fifth = CommanderGoals.structureValue(test.game, titans);

        assertThat(first).isPositive();
        assertThat(fifth).isGreaterThan(first);
        test.units(lodor, "lodor", titans, UnitType.Spacedock, 1);
        assertThat(CommanderGoals.structureValue(test.game, titans)).isZero();
    }

    @Test
    void creussWantsUnitsInAlphaAndBetaSystemsItIsNotInYet() {
        Player creuss = seat("ghost");
        Tile quann = test.place("25", "101");
        Tile lodor = test.place("27", "102");

        assertThat(CommanderGoals.enteringValue(test.game, creuss, quann)).isPositive();
        assertThat(CommanderGoals.enteringValue(test.game, creuss, lodor)).isZero();

        test.units(quann, "space", creuss, UnitType.Destroyer, 1);
        assertThat(CommanderGoals.enteringValue(test.game, creuss, quann)).isZero();
    }

    // Human Titans players own Saturn Engine II in 95% of games and Hel-Titan II in 78%.
    @Test
    void plansARouteToTheTechnologiesItsHumanPlayersAlmostAlwaysResearch() {
        Player titans = seat("titans");
        titans.setFactionTechs(List.of("se2", "ht2"));

        assertThat(ResearchPlan.of(test.game, titans).goals())
                .extracting(ResearchPlan.Goal::id)
                .contains(ResearchPlan.FACTION_TECH_REASON + "se2", ResearchPlan.FACTION_TECH_REASON + "ht2");
        assertThat(ResearchPolicy.baseValue(Mapper.getTech("se2")) + ResearchPrior.nudge(titans, "se2"))
                .isEqualTo(4);

        without(titans, Experiment.HUMAN_RESEARCH);
        ResearchPlan.forgetAll();
        assertThat(ResearchPlan.of(test.game, titans).goals())
                .noneMatch(goal -> goal.id().startsWith(ResearchPlan.FACTION_TECH_REASON));
        assertThat(ResearchPrior.nudge(titans, "se2")).isZero();
    }

    // Every Keleres flavour shares one table, and Firmament uses the Obsidian's.
    @Test
    void sharesTablesBetweenFlavours() {
        assertThat(HumanResearch.rate("keleresx", "asn"))
                .hasValue(HumanResearch.rate("keleresm", "asn").getAsDouble());
        assertThat(HumanResearch.rate("firmament", "gd")).isEqualTo(HumanResearch.rate("obsidian", "gd"));
        assertThat(HumanResearch.rate("sol", "gd")).isEmpty();
    }
}
