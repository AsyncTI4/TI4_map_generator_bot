package ti4.ai.eval;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import ti4.ai.trace.ShareCensus;
import ti4.ai.trace.Thinking;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class CombatOdds {

    private static final int MAX_ROUNDS = 60;
    private static final double NEGLIGIBLE = 1e-7;
    private static final int DIE_FACES = 10;
    private static final double FACE_CHANCE = 1.0 / DIE_FACES;
    private static final int EXTRA_HITS_FROM = 9;
    private static final int ATTACKER_COST = 0;
    private static final int DEFENDER_COST = 1;
    private static final int ATTACKER_COST_IF_WIN = 2;
    private static final int ATTACKER_UNIT = 3;
    private static final int DEFENDER_UNIT = 4;
    private static final double[] NO_HITS = {1.0};
    static final int MAX_CACHED = 65_536;
    private static final AtomicInteger CLEARS = new AtomicInteger();
    private static final Map<List<Object>, Detailed> CACHE = new ConcurrentHashMap<>();

    public record Combatant(
            int hitsOn,
            int dice,
            boolean sustain,
            double cost,
            @Nullable UnitType type,
            boolean retaliates,
            boolean guarded,
            int extraHitsOnNineOrTen) {

        public static final Comparator<Combatant> LOSS_ORDER =
                Comparator.comparing(Combatant::guarded).thenComparingDouble(Combatant::cost);

        public Combatant(
                int hitsOn,
                int dice,
                boolean sustain,
                double cost,
                @Nullable UnitType type,
                boolean retaliates,
                boolean guarded) {
            this(hitsOn, dice, sustain, cost, type, retaliates, guarded, 0);
        }

        public Combatant(
                int hitsOn, int dice, boolean sustain, double cost, @Nullable UnitType type, boolean retaliates) {
            this(hitsOn, dice, sustain, cost, type, retaliates, false);
        }

        public Combatant(int hitsOn, int dice, boolean sustain, double cost) {
            this(hitsOn, dice, sustain, cost, null, false);
        }

        public Combatant(int hitsOn, int dice, boolean sustain, double cost, @Nullable UnitType type) {
            this(hitsOn, dice, sustain, cost, type, false);
        }

        public Combatant retaliatingOnSustain() {
            return new Combatant(hitsOn, dice, sustain, cost, type, true, guarded, extraHitsOnNineOrTen);
        }

        public Combatant withoutSustain() {
            return new Combatant(hitsOn, dice, false, cost, type, false, guarded, extraHitsOnNineOrTen);
        }

        public Combatant rolling(int newHitsOn, int newDice) {
            return new Combatant(newHitsOn, newDice, sustain, cost, type, retaliates, guarded, extraHitsOnNineOrTen);
        }

        public Combatant guarding() {
            return new Combatant(hitsOn, dice, sustain, cost, type, retaliates, true, extraHitsOnNineOrTen);
        }

        public Combatant addingHitsOnNineOrTen(int extraHits) {
            return new Combatant(hitsOn, dice, sustain, cost, type, retaliates, guarded, extraHits);
        }
    }

    public record Outcome(double attackerWins, double defenderWins, double bothDestroyed) {}

    public record Force(
            List<Combatant> units,
            int hitMultiplier,
            boolean repairs,
            @Nullable Force afterOpponentLoss,
            boolean weaves,
            int rerollRounds,
            boolean detonates,
            List<Double> hitsAfterEachRound,
            List<Integer> nearMissBoosts) {

        private static final List<Double> NO_HITS_AFTER_ROUNDS = List.of(1.0);

        public Force {
            units = List.copyOf(units);
            hitsAfterEachRound = hitsAfterEachRound.isEmpty() ? NO_HITS_AFTER_ROUNDS : List.copyOf(hitsAfterEachRound);
            nearMissBoosts = List.copyOf(nearMissBoosts);
        }

        public Force(List<Combatant> units, int hitMultiplier, boolean repairs, @Nullable Force afterOpponentLoss) {
            this(units, hitMultiplier, repairs, afterOpponentLoss, false, 0, false, NO_HITS_AFTER_ROUNDS, List.of());
        }

        public static Force of(List<Combatant> units) {
            return new Force(units, 1, false, null, false, 0, false, NO_HITS_AFTER_ROUNDS, List.of());
        }

        public Force doublingHits() {
            return new Force(
                    units,
                    2,
                    repairs,
                    afterOpponentLoss,
                    weaves,
                    rerollRounds,
                    detonates,
                    hitsAfterEachRound,
                    nearMissBoosts);
        }

        public Force repairing() {
            return new Force(
                    units,
                    hitMultiplier,
                    true,
                    afterOpponentLoss,
                    weaves,
                    rerollRounds,
                    detonates,
                    hitsAfterEachRound,
                    nearMissBoosts);
        }

        public Force weaving() {
            return new Force(
                    units,
                    hitMultiplier,
                    repairs,
                    afterOpponentLoss,
                    true,
                    rerollRounds,
                    detonates,
                    hitsAfterEachRound,
                    nearMissBoosts);
        }

        public Force improvingAfterOpponentLoss(Force improved) {
            return new Force(
                    units,
                    hitMultiplier,
                    repairs,
                    improved,
                    weaves,
                    rerollRounds,
                    detonates,
                    hitsAfterEachRound,
                    nearMissBoosts);
        }

        public Force withUnits(List<Combatant> replaced) {
            return new Force(
                    replaced,
                    hitMultiplier,
                    repairs,
                    afterOpponentLoss,
                    weaves,
                    rerollRounds,
                    detonates,
                    hitsAfterEachRound,
                    nearMissBoosts);
        }

        public Force rerollingMissesInFirstRounds(int rounds) {
            return new Force(
                    units,
                    hitMultiplier,
                    repairs,
                    afterOpponentLoss,
                    weaves,
                    Math.max(0, rounds),
                    detonates,
                    hitsAfterEachRound,
                    nearMissBoosts);
        }

        public Force detonating() {
            return new Force(
                    units,
                    hitMultiplier,
                    repairs,
                    afterOpponentLoss,
                    weaves,
                    rerollRounds,
                    true,
                    hitsAfterEachRound,
                    nearMissBoosts);
        }

        public Force hittingAfterEachRound(double[] distribution) {
            List<Double> hits = new ArrayList<>();
            for (double chance : distribution) hits.add(chance);
            return new Force(
                    units,
                    hitMultiplier,
                    repairs,
                    afterOpponentLoss,
                    weaves,
                    rerollRounds,
                    detonates,
                    hits,
                    nearMissBoosts);
        }

        public Force boostingNearMisses(List<Integer> perRound) {
            return new Force(
                    units,
                    hitMultiplier,
                    repairs,
                    afterOpponentLoss,
                    weaves,
                    rerollRounds,
                    detonates,
                    hitsAfterEachRound,
                    perRound);
        }

        public int nearMissBoost(int round) {
            return round < nearMissBoosts.size() ? Math.max(0, nearMissBoosts.get(round)) : 0;
        }
    }

    public static Outcome resolve(List<Combatant> attacker, List<Combatant> defender) {
        return resolve(Force.of(attacker), Force.of(defender));
    }

    public record Detailed(
            Outcome outcome,
            double attackerCostLost,
            double defenderCostLost,
            double attackerCostLostIfWin,
            double attackerLosesUnit,
            double defenderLosesUnit,
            double[] attackerWinsAt) {

        public Detailed(
                Outcome outcome,
                double attackerCostLost,
                double defenderCostLost,
                double attackerCostLostIfWin,
                double attackerLosesUnit,
                double defenderLosesUnit) {
            this(
                    outcome,
                    attackerCostLost,
                    defenderCostLost,
                    attackerCostLostIfWin,
                    attackerLosesUnit,
                    defenderLosesUnit,
                    new double[] {outcome.attackerWins()});
        }
    }

    public static Outcome resolve(Force attacker, Force defender) {
        return resolveDetailed(attacker, defender).outcome();
    }

    public static Outcome resolveFirstRound(Force attacker, Force defender, Force firstAttacker, Force firstDefender) {
        return resolveDetailed(attacker, defender, firstAttacker, firstDefender, 0, 0)
                .outcome();
    }

    public static Detailed resolveDetailed(Force attacker, Force defender) {
        return resolveDetailed(attacker, defender, attacker, defender, 0, 0);
    }

    public static Detailed resolveDetailed(
            Force attacker, Force defender, Force firstAttacker, Force firstDefender, int absorbedA, int absorbedD) {
        List<Object> key = List.of(attacker, defender, firstAttacker, firstDefender, absorbedA, absorbedD);
        Detailed found = CACHE.get(key);
        if (found != null) return found;
        Detailed detailed = counted(attacker, defender, firstAttacker, firstDefender, absorbedA, absorbedD);
        if (CACHE.size() >= MAX_CACHED) {
            CACHE.clear();
            CLEARS.incrementAndGet();
        }
        CACHE.put(key, detailed);
        return detailed;
    }

    public static int clears() {
        return CLEARS.get();
    }

    static int cachedCount() {
        return CACHE.size();
    }

    static void forget() {
        CACHE.clear();
    }

    private static Detailed counted(
            Force attacker, Force defender, Force firstAttacker, Force firstDefender, int absorbedA, int absorbedD) {
        if (!ShareCensus.enabled()) {
            return computeDetailed(attacker, defender, firstAttacker, firstDefender, absorbedA, absorbedD);
        }
        return ShareCensus.pure(
                "combat.odds",
                List.of(attacker, defender, firstAttacker, firstDefender, absorbedA, absorbedD),
                () -> computeDetailed(attacker, defender, firstAttacker, firstDefender, absorbedA, absorbedD));
    }

    private static Detailed computeDetailed(
            Force attacker, Force defender, Force firstAttacker, Force firstDefender, int absorbedA, int absorbedD) {
        Side a = new Side(attacker);
        Side d = new Side(defender);
        Side firstA = firstAttacker == attacker ? a : new Side(firstAttacker);
        Side firstD = firstDefender == defender ? d : new Side(firstDefender);
        if (a.hitPoints() == 0) return new Detailed(new Outcome(0, 1, 0), 0, 0, 0, 0, 0, new double[1]);
        if (d.hitPoints() == 0) return new Detailed(new Outcome(1, 0, 0), 0, 0, 0, 0, 0, absorbedAt(absorbedA, 1));
        Tally tally = new Tally(a.hitPoints());
        Map<Long, Double> states = new HashMap<>();
        states.put(key(absorbedA, absorbedD), 1.0);
        for (int round = 0; round < MAX_ROUNDS && !states.isEmpty(); round++) {
            Map<Long, Double> next = new HashMap<>();
            for (Map.Entry<Long, Double> state : states.entrySet()) {
                int absorbedByA = (int) (state.getKey() >> 32);
                int absorbedByD = (int) (state.getKey() & 0xffffffffL);
                Side rollingA = round == 0 ? firstA : a;
                Side rollingD = round == 0 ? firstD : d;
                double[] hitsOnD = rollingA.hitDistribution(absorbedByA, d.lostAUnit(absorbedByD), round);
                double[] hitsOnA = rollingD.hitDistribution(absorbedByD, a.lostAUnit(absorbedByA), round);
                for (int x = 0; x < hitsOnD.length; x++) {
                    if (hitsOnD[x] == 0) continue;
                    for (int y = 0; y < hitsOnA.length; y++) {
                        double p = state.getValue() * hitsOnD[x] * hitsOnA[y];
                        if (p == 0) continue;
                        boolean aLostAUnit = a.lostAUnit(absorbedByA);
                        boolean dLostAUnit = d.lostAUnit(absorbedByD);
                        int hitsByA = x + a.weavedHit(dLostAUnit, y);
                        int hitsByD = y + d.weavedHit(aLostAUnit, x);
                        int struckA = absorbedByA + hitsByD * d.hitMultiplier(aLostAUnit);
                        int struckD = absorbedByD + hitsByA * a.hitMultiplier(dLostAUnit);
                        int newA = Math.min(a.hitPoints(), struckA + d.retaliation(absorbedByD, struckD));
                        int newD = Math.min(d.hitPoints(), struckD + a.retaliation(absorbedByA, struckA));
                        if (newA == a.hitPoints() && attacker.detonates()) newD = d.hitPoints();
                        if (newD == d.hitPoints() && defender.detonates()) newA = a.hitPoints();
                        endRound(tally, next, p, a, d, absorbedByA, absorbedByD, newA, newD);
                    }
                }
            }
            states = prune(next);
        }
        double remaining = 0;
        for (Map.Entry<Long, Double> state : states.entrySet()) {
            remaining += state.getValue();
            int absorbedByA = (int) (state.getKey() >> 32);
            int absorbedByD = (int) (state.getKey() & 0xffffffffL);
            addLosses(tally.losses, state.getValue(), a, absorbedByA, d, absorbedByD, false);
        }
        double costLostIfWin = tally.attackerWins == 0 ? 0 : tally.losses[ATTACKER_COST_IF_WIN] / tally.attackerWins;
        return new Detailed(
                new Outcome(tally.attackerWins, tally.defenderWins + remaining, tally.bothDestroyed),
                tally.losses[ATTACKER_COST],
                tally.losses[DEFENDER_COST],
                costLostIfWin,
                tally.losses[ATTACKER_UNIT],
                tally.losses[DEFENDER_UNIT],
                tally.winsAt);
    }

    private static void endRound(
            Tally tally,
            Map<Long, Double> next,
            double p,
            Side a,
            Side d,
            int absorbedByA,
            int absorbedByD,
            int newA,
            int newD) {
        double[] onD = a.hitsAfterRound(newD == d.hitPoints());
        double[] onA = d.hitsAfterRound(newA == a.hitPoints());
        for (int x = 0; x < onD.length; x++) {
            if (onD[x] == 0) continue;
            for (int y = 0; y < onA.length; y++) {
                double chance = p * onD[x] * onA[y];
                if (chance == 0) continue;
                int finalA = Math.min(a.hitPoints(), newA + y);
                int finalD = Math.min(d.hitPoints(), newD + x);
                settle(tally, next, chance, a, d, absorbedByA, absorbedByD, finalA, finalD);
            }
        }
    }

    private static void settle(
            Tally tally,
            Map<Long, Double> next,
            double p,
            Side a,
            Side d,
            int absorbedByA,
            int absorbedByD,
            int newA,
            int newD) {
        boolean aDead = newA == a.hitPoints();
        boolean dDead = newD == d.hitPoints();
        if (aDead && dDead) {
            tally.bothDestroyed += p;
            addLosses(tally.losses, p, a, newA, d, newD, false);
        } else if (dDead) {
            tally.attackerWins += p;
            tally.winsAt[newA] += p;
            addLosses(tally.losses, p, a, newA, d, newD, true);
        } else if (aDead) {
            tally.defenderWins += p;
            addLosses(tally.losses, p, a, newA, d, newD, false);
        } else {
            int repairedA = a.afterRepair(absorbedByA, newA, d.lostAUnit(absorbedByD));
            int repairedD = d.afterRepair(absorbedByD, newD, a.lostAUnit(absorbedByA));
            next.merge(key(repairedA, repairedD), p, Double::sum);
        }
    }

    private static final class Tally {

        private double attackerWins;
        private double defenderWins;
        private double bothDestroyed;
        private final double[] losses = new double[5];
        private final double[] winsAt;

        Tally(int attackerHitPoints) {
            winsAt = new double[attackerHitPoints + 1];
        }
    }

    public static double[] dieWithExtraHits(Combatant unit, boolean rerollingMisses) {
        double[] outcomes = new double[2 + Math.max(0, unit.extraHitsOnNineOrTen())];
        double missChance = 0;
        for (int natural = 1; natural <= DIE_FACES; natural++) {
            boolean hits = natural >= unit.hitsOn();
            if (!hits && rerollingMisses) {
                missChance += FACE_CHANCE;
                continue;
            }
            int extra = natural >= EXTRA_HITS_FROM ? unit.extraHitsOnNineOrTen() : 0;
            outcomes[(hits ? 1 : 0) + extra] += FACE_CHANCE;
        }
        if (missChance == 0) return outcomes;
        double[] rerolled = dieWithExtraHits(unit, false);
        for (int hits = 0; hits < rerolled.length; hits++) outcomes[hits] += missChance * rerolled[hits];
        return outcomes;
    }

    public static double nearMissChance(Combatant unit, boolean rerollingMisses) {
        int nearFace = unit.hitsOn() - 1;
        if (unit.dice() <= 0 || nearFace < 1 || nearFace > DIE_FACES) return 0;
        if (unit.extraHitsOnNineOrTen() > 0 && nearFace >= EXTRA_HITS_FROM) return 0;
        double missChance = nearFace * FACE_CHANCE;
        return rerollingMisses ? missChance * FACE_CHANCE : FACE_CHANCE;
    }

    public static double expectedNearMisses(List<Combatant> units) {
        return units.stream()
                .mapToDouble(unit -> unit.dice() * nearMissChance(unit, false))
                .sum();
    }

    public static double expectedHitsPerRoll(Combatant unit) {
        if (unit.extraHitsOnNineOrTen() <= 0) return unit.dice() * Math.clamp((11 - unit.hitsOn()) / 10.0, 0.0, 1.0);
        double[] perDie = dieWithExtraHits(unit, false);
        double expected = 0;
        for (int hits = 0; hits < perDie.length; hits++) expected += hits * perDie[hits];
        return unit.dice() * expected;
    }

    public static List<Combatant> survivors(List<Combatant> units, int absorbed) {
        List<Combatant> sorted = new ArrayList<>(units);
        sorted.sort(Combatant.LOSS_ORDER);
        int sustains = (int) units.stream().filter(Combatant::sustain).count();
        int destroyed = Math.min(sorted.size(), Math.max(0, absorbed - sustains));
        return sorted.subList(destroyed, sorted.size());
    }

    private static double[] absorbedAt(int absorbed, double chance) {
        double[] at = new double[absorbed + 1];
        at[absorbed] = chance;
        return at;
    }

    private static void addLosses(
            double[] losses, double p, Side a, int absorbedByA, Side d, int absorbedByD, boolean attackerWon) {
        double attackerCost = a.costLost(absorbedByA);
        double defenderCost = d.costLost(absorbedByD);
        losses[ATTACKER_COST] += p * attackerCost;
        losses[DEFENDER_COST] += p * defenderCost;
        if (attackerWon) losses[ATTACKER_COST_IF_WIN] += p * attackerCost;
        if (attackerCost > 0) losses[ATTACKER_UNIT] += p;
        if (defenderCost > 0) losses[DEFENDER_UNIT] += p;
    }

    private static Map<Long, Double> prune(Map<Long, Double> states) {
        states.values().removeIf(p -> p < NEGLIGIBLE);
        return states;
    }

    private static long key(int absorbedByA, int absorbedByD) {
        return ((long) absorbedByA << 32) | (absorbedByD & 0xffffffffL);
    }

    private static final class Side {

        private final Force force;
        private final List<Combatant> lossOrder;
        private final List<Combatant> improvedOrder;
        private final int sustains;
        private final int retaliators;
        private final double[] lostCosts;
        private final double[] hitsAfterEachRound;
        private final Map<Long, double[]> distributions = new HashMap<>();
        private final Map<Long, double[]> improvedDistributions = new HashMap<>();
        private final Map<Long, double[]> rerolledDistributions = new HashMap<>();
        private final Map<Long, double[]> improvedRerolledDistributions = new HashMap<>();

        Side(Force force) {
            this.force = force;
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < force.units().size(); i++) order.add(i);
            order.sort(Comparator.comparing(force.units()::get, Combatant.LOSS_ORDER));
            lossOrder = order.stream().map(force.units()::get).toList();
            Force improved = force.afterOpponentLoss();
            improvedOrder =
                    improved != null && improved.units().size() == force.units().size()
                            ? order.stream().map(improved.units()::get).toList()
                            : lossOrder;
            sustains = (int) force.units().stream().filter(Combatant::sustain).count();
            retaliators = (int) force.units().stream()
                    .filter(unit -> unit.sustain() && unit.retaliates())
                    .count();
            hitsAfterEachRound = force.hitsAfterEachRound().stream()
                    .mapToDouble(Double::doubleValue)
                    .toArray();
            lostCosts = new double[lossOrder.size() + 1];
            for (int i = 0; i < lossOrder.size(); i++)
                lostCosts[i + 1] = lostCosts[i] + lossOrder.get(i).cost();
        }

        double[] hitsAfterRound(boolean opponentDestroyed) {
            return opponentDestroyed ? NO_HITS : hitsAfterEachRound;
        }

        double costLost(int absorbed) {
            return lostCosts[Math.min(lossOrder.size(), Math.max(0, absorbed - sustains))];
        }

        int hitPoints() {
            return lossOrder.size() + sustains;
        }

        boolean lostAUnit(int absorbed) {
            return absorbed > sustains;
        }

        int weavedHit(boolean opponentLostAUnit, int opponentHits) {
            return active(opponentLostAUnit).weaves() && opponentHits > 0 ? 1 : 0;
        }

        int retaliation(int absorbedBefore, int absorbedAfter) {
            return Math.max(0, Math.min(absorbedAfter, retaliators) - Math.min(absorbedBefore, retaliators));
        }

        int hitMultiplier(boolean opponentLostAUnit) {
            return active(opponentLostAUnit).hitMultiplier();
        }

        int afterRepair(int before, int after, boolean opponentLostAUnit) {
            boolean damagedEarlier = Math.min(before, sustains) > 0;
            if (!active(opponentLostAUnit).repairs() || !damagedEarlier || after > sustains) return after;
            return after - 1;
        }

        double[] hitDistribution(int absorbed, boolean opponentLostAUnit, int round) {
            boolean improved = opponentLostAUnit && force.afterOpponentLoss() != null;
            boolean rerolling = round < active(opponentLostAUnit).rerollRounds();
            int boosts = active(opponentLostAUnit).nearMissBoost(round);
            Map<Long, double[]> cache = improved
                    ? (rerolling ? improvedRerolledDistributions : improvedDistributions)
                    : (rerolling ? rerolledDistributions : distributions);
            List<Combatant> units = improved ? improvedOrder : lossOrder;
            return cache.computeIfAbsent(
                    key(boosts, absorbed), ignored -> computeDistribution(units, absorbed, rerolling, boosts));
        }

        private Force active(boolean opponentLostAUnit) {
            return opponentLostAUnit && force.afterOpponentLoss() != null ? force.afterOpponentLoss() : force;
        }

        private double[] computeDistribution(List<Combatant> units, int absorbed, boolean rerollingMisses, int boosts) {
            try (Thinking.Span timing = Thinking.measure("combat.distribution")) {
                int destroyed = Math.max(0, absorbed - sustains);
                List<Combatant> rolling = units.subList(Math.min(destroyed, units.size()), units.size());
                if (boosts > 0 && flagshipRolls(rolling)) return boostedDistribution(rolling, rerollingMisses, boosts);
                double[] distribution = {1.0};
                for (Combatant unit : rolling) {
                    if (unit.extraHitsOnNineOrTen() > 0) {
                        double[] perDie = dieWithExtraHits(unit, rerollingMisses);
                        for (int die = 0; die < unit.dice(); die++) distribution = addDie(distribution, perDie);
                        continue;
                    }
                    double single = Math.clamp((11 - unit.hitsOn()) / 10.0, 0.0, 1.0);
                    double hitChance = rerollingMisses ? 1 - (1 - single) * (1 - single) : single;
                    for (int die = 0; die < unit.dice(); die++) distribution = addDie(distribution, hitChance);
                }
                return distribution;
            }
        }

        private static boolean flagshipRolls(List<Combatant> rolling) {
            return rolling.stream().anyMatch(unit -> unit.type() == UnitType.Flagship);
        }

        private static double[] boostedDistribution(List<Combatant> rolling, boolean rerollingMisses, int boosts) {
            double[][] joint = {{1.0}};
            for (Combatant unit : rolling) {
                double near = nearMissChance(unit, rerollingMisses);
                double[] perDie = perDie(unit, rerollingMisses);
                perDie[0] -= near;
                for (int die = 0; die < unit.dice(); die++) joint = addDie(joint, perDie, near, boosts);
            }
            double[] distribution = new double[joint.length + boosts];
            for (int hits = 0; hits < joint.length; hits++) {
                for (int nearMisses = 0; nearMisses < joint[hits].length; nearMisses++) {
                    distribution[hits + nearMisses] += joint[hits][nearMisses];
                }
            }
            return distribution;
        }

        private static double[] perDie(Combatant unit, boolean rerollingMisses) {
            if (unit.extraHitsOnNineOrTen() > 0) return dieWithExtraHits(unit, rerollingMisses);
            double single = Math.clamp((11 - unit.hitsOn()) / 10.0, 0.0, 1.0);
            double hitChance = rerollingMisses ? 1 - (1 - single) * (1 - single) : single;
            return new double[] {1 - hitChance, hitChance};
        }

        private static double[][] addDie(double[][] joint, double[] perDie, double near, int boosts) {
            double[][] result = new double[joint.length + perDie.length - 1][boosts + 1];
            for (int hits = 0; hits < joint.length; hits++) {
                for (int nearMisses = 0; nearMisses < joint[hits].length; nearMisses++) {
                    double chance = joint[hits][nearMisses];
                    if (chance == 0) continue;
                    for (int rolled = 0; rolled < perDie.length; rolled++) {
                        result[hits + rolled][nearMisses] += chance * perDie[rolled];
                    }
                    result[hits][Math.min(boosts, nearMisses + 1)] += chance * near;
                }
            }
            return result;
        }

        private static double[] addDie(double[] distribution, double[] perDie) {
            double[] result = new double[distribution.length + perDie.length - 1];
            for (int hits = 0; hits < distribution.length; hits++) {
                for (int rolled = 0; rolled < perDie.length; rolled++) {
                    result[hits + rolled] += distribution[hits] * perDie[rolled];
                }
            }
            return result;
        }

        private static double[] addDie(double[] distribution, double hitChance) {
            double[] result = new double[distribution.length + 1];
            for (int hits = 0; hits < distribution.length; hits++) {
                result[hits] += distribution[hits] * (1 - hitChance);
                result[hits + 1] += distribution[hits] * hitChance;
            }
            return result;
        }
    }
}
