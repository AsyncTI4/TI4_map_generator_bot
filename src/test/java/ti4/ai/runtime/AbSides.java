package ti4.ai.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntFunction;

// Which seats of an A/B game are control. Both games of a pair (slots 2k and 2k+1) split the table the same way and
// swap the halves, so a pair's difference stays a clean paired comparison. Across the pairs of a batch the split
// moves so that every two factions play on the same side and on opposite sides: pair k takes, of every way to halve
// its table, the one whose same-side and opposite-side faction pairs the earlier pairs of the batch used least, ties
// broken by a shuffle seeded from the batch seed and k. The earlier pairs are recomputed from pair 0 out of the
// batch's seating, so games played on other threads, or replayed alone from a later slot, get the same split.
// The old split (seats 0, 2, 4 against 1, 3, 5) kept the same factions together whenever the faction pool was even and
// moved by an odd step, since seat parity then followed pool parity: the capacity runs of 2026-12-02..04 always
// seated Sol, Naalu, Nekro and Sardakk against L1Z1X, Letnev, Hacan and Jol-Nar.
// -Dai.selfplay.ab.sides=alternate restores the old split, to replay A/B batches recorded before the rotation.
final class AbSides {

    static final String PROPERTY = "ai.selfplay.ab.sides";

    private AbSides() {}

    static boolean alternating() {
        return "alternate".equalsIgnoreCase(System.getProperty(PROPERTY, "").trim());
    }

    // seating gives the factions of any pair of the batch in seat order; the game's own pair must match its table.
    static Set<String> controlFactions(IntFunction<List<String>> seating, int slot, long batchSeed) {
        int pair = slot / 2;
        List<String> seated = seating.apply(pair);
        if (alternating()) {
            Set<String> control = new LinkedHashSet<>();
            for (int index = 0; index < seated.size(); index++) {
                if ((index + slot) % 2 == 0) control.add(seated.get(index));
            }
            return control;
        }
        Set<String> half = balancedHalf(seating, pair, batchSeed);
        if (slot % 2 == 0) return half;
        Set<String> other = new LinkedHashSet<>(seated);
        other.removeAll(half);
        return other;
    }

    static Set<String> balancedHalf(IntFunction<List<String>> seating, int pair, long batchSeed) {
        Map<String, int[]> seen = new HashMap<>();
        Set<String> half = Set.of();
        for (int earlier = 0; earlier <= pair; earlier++) {
            List<String> seated = seating.apply(earlier);
            half = leastSeenHalf(seated, seen, batchSeed, earlier);
            record(seated, half, seen);
        }
        return half;
    }

    private static Set<String> leastSeenHalf(List<String> seated, Map<String, int[]> seen, long batchSeed, int pair) {
        List<Set<String>> halves = halves(seated);
        Collections.shuffle(halves, new Random(batchSeed * 0x9E3779B97F4A7C15L + pair));
        Set<String> best = halves.getFirst();
        long bestCost = Long.MAX_VALUE;
        for (Set<String> half : halves) {
            long cost = cost(seated, half, seen);
            if (cost < bestCost) {
                bestCost = cost;
                best = half;
            }
        }
        return best;
    }

    private static long cost(List<String> seated, Set<String> half, Map<String, int[]> seen) {
        long cost = 0;
        for (int i = 0; i < seated.size(); i++) {
            for (int j = i + 1; j < seated.size(); j++) {
                int[] counts = seen.get(key(seated.get(i), seated.get(j)));
                if (counts == null) continue;
                int together = sameSide(half, seated.get(i), seated.get(j)) ? 0 : 1;
                cost += (long) counts[together] * counts[together];
            }
        }
        return cost;
    }

    private static void record(List<String> seated, Set<String> half, Map<String, int[]> seen) {
        for (int i = 0; i < seated.size(); i++) {
            for (int j = i + 1; j < seated.size(); j++) {
                int[] counts = seen.computeIfAbsent(key(seated.get(i), seated.get(j)), key -> new int[2]);
                counts[sameSide(half, seated.get(i), seated.get(j)) ? 0 : 1]++;
            }
        }
    }

    private static boolean sameSide(Set<String> half, String one, String other) {
        return half.contains(one) == half.contains(other);
    }

    // Every subset of size / 2 factions; with an even table only those holding the first seat, since a subset and its
    // complement are the same split once the pair swaps them.
    static List<Set<String>> halves(List<String> seated) {
        int seats = seated.size();
        List<Set<String>> halves = new ArrayList<>();
        for (int mask = 0; mask < 1 << seats; mask++) {
            if (Integer.bitCount(mask) != seats / 2) continue;
            if (seats % 2 == 0 && seats > 0 && (mask & 1) == 0) continue;
            Set<String> half = new LinkedHashSet<>();
            for (int index = 0; index < seats; index++) {
                if ((mask & (1 << index)) != 0) half.add(seated.get(index));
            }
            halves.add(half);
        }
        return halves;
    }

    static String key(String one, String other) {
        return String.join("+", new TreeSet<>(List.of(one, other)));
    }
}
