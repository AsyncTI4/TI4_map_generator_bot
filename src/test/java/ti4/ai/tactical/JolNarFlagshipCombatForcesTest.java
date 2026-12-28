package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.eval.CombatOdds;
import ti4.ai.eval.CombatOdds.Combatant;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// J.N.S. Hylarim: "When making a combat roll for this ship, each result of 9 or 10, before applying modifiers,
// produces 2 additional hits." The odds the AI plans with see those hits, with Fragile's -1 still applied to the
// normal hit check but not to the 9-10 trigger.
class JolNarFlagshipCombatForcesTest extends BaseTi4Test {

    private static final String SPACE = "space";

    private AiTestGame test;
    private Player jolnar;
    private Tile tile;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        jolnar = test.addSeat(AiTestGame.SECOND_AI_ID, "jolnar", "purple");
        test.isActive(jolnar, "action");
        tile = test.place("26", AiTestGame.neighbourOf(AiTestGame.HOME));
        test.game.setActiveSystem(tile.getPosition());
    }

    private Combatant flagshipOf(Player seat, Player opponent) {
        return CombatForces.current(test.game, tile, tile.getUnitHolders().get(SPACE), seat, opponent, false)
                .units()
                .stream()
                .filter(unit -> unit.type() == UnitType.Flagship)
                .findFirst()
                .orElseThrow();
    }

    @Test
    void theHylarimRollsWithFragileAndTwoExtraHitsOnNineOrTen() {
        test.units(tile, SPACE, jolnar, UnitType.Flagship, 1);
        test.units(tile, SPACE, test.sol, UnitType.Cruiser, 2);

        Combatant flagship = flagshipOf(jolnar, test.sol);

        // Printed combat 6, Fragile makes it 7; the 9-10 trigger is natural, so it is untouched.
        assertThat(flagship.hitsOn()).isEqualTo(7);
        assertThat(flagship.dice()).isEqualTo(2);
        assertThat(flagship.extraHitsOnNineOrTen()).isEqualTo(2);
    }

    @Test
    void anotherFactionsFlagshipHasNoExtraHits() {
        test.units(tile, SPACE, test.sol, UnitType.Flagship, 1);
        test.units(tile, SPACE, jolnar, UnitType.Cruiser, 2);

        assertThat(flagshipOf(test.sol, jolnar).extraHitsOnNineOrTen()).isZero();
    }

    // Per die: natural 1-6 misses, 7-8 hits once, 9-10 hits once and adds 2 more, so 0.8 hits a die against 0.4 for a
    // plain flagship with Fragile.
    @Test
    void theHylarimExpectsTwiceTheHitsOfAPlainFragileFlagship() {
        test.units(tile, SPACE, jolnar, UnitType.Flagship, 1);
        test.units(tile, SPACE, test.sol, UnitType.Cruiser, 2);
        Combatant flagship = flagshipOf(jolnar, test.sol);
        Combatant plain = flagship.addingHitsOnNineOrTen(0);

        assertThat(CombatOdds.dieWithExtraHits(flagship, false))
                .containsExactly(new double[] {0.6, 0.2, 0, 0.2}, within(1e-9));
        assertThat(CombatOdds.expectedHitsPerRoll(flagship)).isCloseTo(1.6, within(1e-9));
        assertThat(CombatOdds.expectedHitsPerRoll(plain)).isCloseTo(0.8, within(1e-9));
    }

    @Test
    void theExtraHitsWinFightsAPlainFlagshipLoses() {
        test.units(tile, SPACE, jolnar, UnitType.Flagship, 1);
        test.units(tile, SPACE, test.sol, UnitType.Cruiser, 3);
        Combatant flagship = flagshipOf(jolnar, test.sol);
        List<Combatant> cruisers = List.of(
                new Combatant(7, 1, false, 2, UnitType.Cruiser),
                new Combatant(7, 1, false, 2, UnitType.Cruiser),
                new Combatant(7, 1, false, 2, UnitType.Cruiser));

        double hylarim = CombatOdds.resolve(List.of(flagship), cruisers).attackerWins();
        double plain = CombatOdds.resolve(List.of(flagship.addingHitsOnNineOrTen(0)), cruisers)
                .attackerWins();

        assertThat(hylarim).isGreaterThan(plain + 0.15);
        assertThat(CombatForces.spaceWinChance(test.game, tile, jolnar, test.sol))
                .isCloseTo(hylarim, within(0.05));
    }

    // A rerolled miss keeps the extra hits of the reroll; the first roll's 9-10 never misses with combat 7 anyway.
    @Test
    void rerollingMissesStillCountsTheExtraHits() {
        Combatant flagship = new Combatant(7, 2, true, 8, UnitType.Flagship).addingHitsOnNineOrTen(2);

        double[] perDie = CombatOdds.dieWithExtraHits(flagship, true);

        assertThat(perDie[0]).isCloseTo(0.6 * 0.6, within(1e-9));
        assertThat(perDie[3]).isCloseTo(0.2 + 0.6 * 0.2, within(1e-9));
    }

    // With heavy penalties a natural 9 can miss the normal check yet still produce its 2 extra hits.
    @Test
    void aNaturalNineThatMissesStillAddsTwoHits() {
        Combatant flagship = new Combatant(10, 1, true, 8, UnitType.Flagship).addingHitsOnNineOrTen(2);

        assertThat(CombatOdds.dieWithExtraHits(flagship, false))
                .containsExactly(new double[] {0.8, 0, 0.1, 0.1}, within(1e-9));
    }
}
