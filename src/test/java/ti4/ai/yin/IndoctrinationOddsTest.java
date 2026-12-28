package ti4.ai.yin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import ti4.helpers.Units.UnitType;

// The strike planner keeps a conversion only when it clears MIN_NET, the bar the live Indoctrination choice uses.
// An infantry conversion pays 2 influence (1.6 TG) for 1 TG of units (0.5 + 0.5), so it needs the fight to swing.
class IndoctrinationOddsTest {

    private static final IndoctrinationOdds.Offer INFANTRY = new IndoctrinationOdds.Offer(UnitType.Infantry, -0.6, 1);

    @Test
    void aSmallSwingIsNotWorthTheInfluence() {
        assertThat(INFANTRY.worth(0.1, 2, 0)).isFalse();
    }

    @Test
    void aBigSwingIsWorthIt() {
        assertThat(INFANTRY.worth(0.4, 2, 0)).isTrue();
    }

    @Test
    void attackerLossesSavedCountTowardTheNet() {
        assertThat(INFANTRY.worth(0.1, 2, 0.5)).isTrue();
    }

    @Test
    void noConversionWhenBombardmentTakesEveryInfantry() {
        assertThat(INFANTRY.apply(Map.of(UnitType.Infantry, 3), Map.of(UnitType.Infantry, 2), 2))
                .isEmpty();
    }

    @Test
    void oneDefendingInfantryJoinsTheAttackers() {
        IndoctrinationOdds.Sides sides = INFANTRY.apply(
                        Map.of(UnitType.Infantry, 3), Map.of(UnitType.Infantry, 1, UnitType.Mech, 1), 0)
                .orElseThrow();

        assertThat(sides.attackers()).containsEntry(UnitType.Infantry, 4);
        assertThat(sides.defenders()).doesNotContainKey(UnitType.Infantry).containsEntry(UnitType.Mech, 1);
    }
}
