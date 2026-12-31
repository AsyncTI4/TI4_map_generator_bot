package ti4.spring.service.statistics.matchmaking.queue;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class MatchPlanner {

    private static final int MAX_STEPS = 600_000;
    private static final int STEPS_PER_PLAN_COMPARISON = 10;

    private final CompatibleGroupFinder groupFinder;
    private final MatchGroupScorer scorer;
    private final List<Integer> playerCountsLargestFirst;
    private final Map<BitSet, List<MatchGroup>> optionsByRemaining = new HashMap<>();
    private Plan best;
    private boolean skippedAnOption;
    private long planningSteps;

    MatchPlanner(CompatibleGroupFinder groupFinder, MatchGroupScorer scorer, Collection<GameConfig> configs) {
        this.groupFinder = groupFinder;
        this.scorer = scorer;
        playerCountsLargestFirst = configs.stream()
                .map(GameConfig::playerCountValue)
                .distinct()
                .sorted(Comparator.reverseOrder())
                .toList();
    }

    List<MatchGroup> planFullGames(BitSet available) {
        best = null;
        int allowedDetours = 0;
        do {
            skippedAnOption = false;
            search(available, new ArrayList<>(), 0, allowedDetours);
            allowedDetours++;
        } while (skippedAnOption && !isOutOfSteps());
        return best.groups();
    }

    private void search(BitSet remaining, List<MatchGroup> chosen, int playersMatched, int detoursLeft) {
        planningSteps++;
        if (best != null) {
            if (isOutOfSteps()) return;
            if (playersMatched + scorer.playerCount(remaining) < best.playersMatched()) return;
        }
        if (remaining.isEmpty()) {
            keepIfBetter(new Plan(List.copyOf(chosen), playersMatched, hoursWaited(chosen)));
            return;
        }

        List<MatchGroup> options = optionsByRemaining.computeIfAbsent(remaining, this::groupsWithLongestWaiting);
        for (int i = 0; i < options.size(); i++) {
            boolean isDetour = i > 0;
            if (isDetour && detoursLeft == 0) {
                skippedAnOption = true;
                return;
            }
            MatchGroup option = options.get(i);
            BitSet others = (BitSet) remaining.clone();
            others.andNot(option.partyIndexes());
            chosen.add(option);
            search(
                    others,
                    chosen,
                    playersMatched + scorer.playerCount(option.partyIndexes()),
                    isDetour ? detoursLeft - 1 : detoursLeft);
            chosen.removeLast();
        }

        leaveLongestWaitingUnmatched(remaining, chosen, playersMatched, detoursLeft, !options.isEmpty());
    }

    private void leaveLongestWaitingUnmatched(
            BitSet remaining, List<MatchGroup> chosen, int playersMatched, int detoursLeft, boolean isDetour) {
        if (isDetour && detoursLeft == 0) {
            skippedAnOption = true;
            return;
        }
        BitSet others = (BitSet) remaining.clone();
        others.clear(remaining.nextSetBit(0));
        search(others, chosen, playersMatched, isDetour ? detoursLeft - 1 : detoursLeft);
    }

    private List<MatchGroup> groupsWithLongestWaiting(BitSet remaining) {
        int longestWaiting = remaining.nextSetBit(0);
        List<MatchGroup> groups = new ArrayList<>();
        for (int playerCount : playerCountsLargestFirst) {
            groups.addAll(groupFinder.findGroupsWith(longestWaiting, remaining, playerCount, playerCount));
        }
        return groups;
    }

    private boolean isOutOfSteps() {
        return groupFinder.stepsTaken() + planningSteps >= MAX_STEPS;
    }

    private void keepIfBetter(Plan plan) {
        planningSteps += STEPS_PER_PLAN_COMPARISON;
        if (best == null || isBetter(plan, best)) best = plan;
    }

    private boolean isBetter(Plan plan, Plan other) {
        if (plan.playersMatched() != other.playersMatched()) return plan.playersMatched() > other.playersMatched();

        int waitComparison = MatchGroupScorer.compareHoursWaited(plan.hoursWaited(), other.hoursWaited());
        if (waitComparison != 0) return waitComparison > 0;

        if (plan.groups().size() != other.groups().size()) {
            return plan.groups().size() < other.groups().size();
        }
        return totalQuality(plan) > totalQuality(other);
    }

    private List<Long> hoursWaited(List<MatchGroup> groups) {
        BitSet matched = new BitSet();
        groups.forEach(group -> matched.or(group.partyIndexes()));
        return scorer.hoursWaitedLongestFirst(matched);
    }

    private double totalQuality(Plan plan) {
        return plan.groups().stream()
                .mapToDouble(group -> scorer.quality(group.partyIndexes()))
                .sum();
    }

    private record Plan(List<MatchGroup> groups, int playersMatched, List<Long> hoursWaited) {}
}
