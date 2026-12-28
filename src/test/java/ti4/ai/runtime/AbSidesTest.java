package ti4.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class AbSidesTest {

    // The pool of the three capacity runs (2026-12-02..04): with the old split Sol, Naalu, Nekro and Sardakk were
    // treated together, and against L1Z1X, Letnev, Hacan and Jol-Nar, in all 48 games.
    private static final List<String> POOL =
            List.of("sol", "l1z1x", "naalu", "letnev", "nekro", "hacan", "sardakk", "jolnar");
    private static final List<String> SIX = List.of("nekro", "sardakk", "hacan", "letnev", "sol", "xxcha");
    private static final long[] SEEDS = {0L, 1L, 7000L, 20261202L, 4_294_967_295L};
    private static final IntFunction<List<String>> POOL_SEATING = pair -> AiSelfPlayTest.poolWindow(POOL, pair);

    @AfterEach
    void clearSides() {
        System.clearProperty(AbSides.PROPERTY);
    }

    @Test
    void bothGamesOfAPairSwapTheHalves() {
        for (long seed : SEEDS) {
            for (int pair = 0; pair < 20; pair++) {
                List<String> seated = POOL_SEATING.apply(pair);
                Set<String> even = AbSides.controlFactions(POOL_SEATING, 2 * pair, seed);
                Set<String> odd = AbSides.controlFactions(POOL_SEATING, 2 * pair + 1, seed);
                assertThat(even).hasSize(3).doesNotContainAnyElementsOf(odd);
                Set<String> both = new LinkedHashSet<>(even);
                both.addAll(odd);
                assertThat(both).containsExactlyInAnyOrderElementsOf(seated);
            }
        }
    }

    @Test
    void theSameSeedGivesTheSameSides() {
        List<Set<String>> once = sides(POOL_SEATING, 20, 20261202L);
        assertThat(sides(POOL_SEATING, 20, 20261202L)).isEqualTo(once);
        assertThat(sides(POOL_SEATING, 20, 20261203L)).isNotEqualTo(once);
    }

    // A game replayed on its own from a later slot (-Dai.selfplay.firstslot) must get the split it had in the batch,
    // so a pair's split may only depend on the seed and the batch's seating, never on which games ran before it.
    @Test
    void aPairGetsItsSplitWhicheverGamesRanBefore() {
        Set<String> inBatch = sides(POOL_SEATING, 12, 7000L).get(11);
        assertThat(AbSides.controlFactions(POOL_SEATING, 22, 7000L)).isEqualTo(inBatch);
    }

    // Over the 8 pairs of one run (16 games) with the capacity pool, every two factions of the pool play on the same
    // side and on opposite sides.
    @Test
    void oneFactionPoolRunPutsEveryFactionPairTogetherAndApart() {
        for (long seed : SEEDS) {
            Coverage coverage = coverage(POOL_SEATING, 8, seed);
            assertThat(coverage.missing(POOL)).as("seed %d", seed).isEmpty();
        }
    }

    // With six fixed factions a handful of pairs is enough: a split puts 6 of the 15 faction pairs on the same side
    // and 9 on opposite sides, and the balancing steers each pair to the relation it has had least.
    @Test
    void fewPairsWithSixFixedFactionsPutEveryFactionPairTogetherAndApart() {
        for (long seed : SEEDS) {
            Coverage coverage = coverage(pair -> SIX, 6, seed);
            assertThat(coverage.missing(SIX)).as("seed %d", seed).isEmpty();
        }
    }

    // Over a long batch the same-side share of every faction pair stays near the 2/5 a random split gives (3 seats
    // of 6 on a side: 2 of the other 5 seats share it), instead of 0 or 1 under the old split.
    @Test
    void sameSideSharesStayNearTwoFifths() {
        Coverage coverage = coverage(POOL_SEATING, 40, 20261202L);
        for (Map.Entry<String, int[]> entry : coverage.counts().entrySet()) {
            int[] counts = entry.getValue();
            double share = counts[0] / (double) (counts[0] + counts[1]);
            assertThat(share).as(entry.getKey()).isBetween(0.25, 0.6);
        }
    }

    @Test
    void theOldAlternatingSplitNeverMixedTheTwoHalvesOfThePool() {
        System.setProperty(AbSides.PROPERTY, "alternate");
        Coverage coverage = coverage(POOL_SEATING, 24, 0L);
        assertThat(coverage.missing(POOL)).contains("naalu+sol opposite", "l1z1x+sol same");
    }

    @Test
    void alternateKeepsSeatsZeroTwoFourAsControlInTheEvenGame() {
        System.setProperty(AbSides.PROPERTY, "alternate");
        assertThat(AbSides.controlFactions(pair -> SIX, 0, 1L)).containsExactly("nekro", "hacan", "sol");
        assertThat(AbSides.controlFactions(pair -> SIX, 1, 1L)).containsExactly("sardakk", "letnev", "xxcha");
    }

    @Test
    void anOddTableSplitsAsEvenlyAsItCan() {
        List<String> five = SIX.subList(0, 5);
        for (int slot = 0; slot < 20; slot += 2) {
            Set<String> even = AbSides.controlFactions(pair -> five, slot, 3L);
            Set<String> odd = AbSides.controlFactions(pair -> five, slot + 1, 3L);
            assertThat(even).hasSize(2).doesNotContainAnyElementsOf(odd);
            assertThat(odd).hasSize(3);
        }
    }

    private static List<Set<String>> sides(IntFunction<List<String>> seating, int pairs, long seed) {
        List<Set<String>> sides = new ArrayList<>();
        for (int pair = 0; pair < pairs; pair++) sides.add(AbSides.controlFactions(seating, 2 * pair, seed));
        return sides;
    }

    // counts[0] is how many pairs put the two factions on the same side, counts[1] on opposite sides.
    private record Coverage(Map<String, int[]> counts) {
        List<String> missing(List<String> names) {
            List<String> missing = new ArrayList<>();
            for (int i = 0; i < names.size(); i++) {
                for (int j = i + 1; j < names.size(); j++) {
                    String key = AbSides.key(names.get(i), names.get(j));
                    int[] seen = counts.getOrDefault(key, new int[2]);
                    if (seen[0] == 0) missing.add(key + " same");
                    if (seen[1] == 0) missing.add(key + " opposite");
                }
            }
            return missing;
        }
    }

    // Only the even game of each pair is looked at: the odd game swaps the halves, so it has the same pairs on the
    // same and on opposite sides.
    private static Coverage coverage(IntFunction<List<String>> seating, int pairs, long seed) {
        Map<String, int[]> counts = new HashMap<>();
        for (int pair = 0; pair < pairs; pair++) {
            List<String> seated = seating.apply(pair);
            Set<String> control = AbSides.controlFactions(seating, 2 * pair, seed);
            for (int i = 0; i < seated.size(); i++) {
                for (int j = i + 1; j < seated.size(); j++) {
                    boolean same = control.contains(seated.get(i)) == control.contains(seated.get(j));
                    counts.computeIfAbsent(AbSides.key(seated.get(i), seated.get(j)), key -> new int[2])[
                            same ? 0 : 1]++;
                }
            }
        }
        return new Coverage(counts);
    }
}
