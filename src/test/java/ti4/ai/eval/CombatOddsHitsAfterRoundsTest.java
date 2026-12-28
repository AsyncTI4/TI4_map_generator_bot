package ti4.ai.eval;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.ai.eval.CombatOdds.Combatant;
import ti4.ai.eval.CombatOdds.Force;
import ti4.ai.eval.CombatOdds.Outcome;

// Hits that land after each round on the opponent (L1Z1X Harrow): they keep coming while the opponent has units, even
// in the round the side that owns them lost its last unit.
class CombatOddsHitsAfterRoundsTest {

    private static final Combatant INFANTRY = new Combatant(8, 1, false, 0.5);
    private static final double[] DREADNOUGHT_BOMBARDMENT = {0.4, 0.6};

    @Test
    void noExtraHitsGiveTheSameOdds() {
        Force plain = Force.of(List.of(INFANTRY, INFANTRY));
        Force withNone = plain.hittingAfterEachRound(new double[] {1.0});
        Force defence = Force.of(List.of(INFANTRY, INFANTRY, INFANTRY));

        assertThat(CombatOdds.resolve(withNone, defence)).isEqualTo(CombatOdds.resolve(plain, defence));
        assertThat(withNone).isEqualTo(plain);
        assertThat(withNone.hitsAfterEachRound()).containsExactly(1.0);
    }

    @Test
    void hitsAfterEachRoundRaiseTheAttackersWin() {
        Force attack = Force.of(List.of(INFANTRY, INFANTRY));
        Force defence = Force.of(List.of(INFANTRY, INFANTRY, INFANTRY));

        Outcome plain = CombatOdds.resolve(attack, defence);
        Outcome harrowed = CombatOdds.resolve(attack.hittingAfterEachRound(DREADNOUGHT_BOMBARDMENT), defence);

        assertThat(harrowed.attackerWins()).isGreaterThan(plain.attackerWins() + 0.1);
        assertThat(harrowed.defenderWins()).isLessThan(plain.defenderWins());
    }

    // Harrow III: the attacker's last infantry dies, then the bombardment kills the last defender: a draw.
    @Test
    void hitsAfterTheAttackersLastUnitDiedCanDrawTheCombat() {
        Combatant sureHit = new Combatant(1, 1, false, 0.5);
        Force attack = Force.of(List.of(new Combatant(11, 1, false, 0.5)));
        Force defence = Force.of(List.of(sureHit));

        Outcome plain = CombatOdds.resolve(attack, defence);
        Outcome harrowed = CombatOdds.resolve(attack.hittingAfterEachRound(new double[] {0, 1}), defence);

        assertThat(plain.defenderWins()).isCloseTo(1, within(1e-9));
        assertThat(harrowed.bothDestroyed()).isCloseTo(1, within(1e-9));
        assertThat(harrowed.defenderWins()).isCloseTo(0, within(1e-9));
    }

    // Copies made for first-round boosts keep the extra hits.
    @Test
    void copiesKeepTheHits() {
        Force harrowed = Force.of(List.of(INFANTRY)).hittingAfterEachRound(DREADNOUGHT_BOMBARDMENT);

        assertThat(harrowed.withUnits(List.of(INFANTRY, INFANTRY)).hitsAfterEachRound())
                .containsExactly(0.4, 0.6);
        assertThat(harrowed.doublingHits().repairing().weaving().hitsAfterEachRound())
                .containsExactly(0.4, 0.6);
    }
}
