package ti4.ai.scoring;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.brain.SearchMemo;
import ti4.ai.brain.StrategyCard;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Helper;

@UtilityClass
class PublicScoringPlan {

    private static final String WINNU_HERO = "winnuhero";
    private static final int STATUS_SCORES = 1;
    private static final int IMPERIAL_SCORES = 1;

    record Spend(int points, SpendCost cost) {}

    record Ready(List<Integer> free, List<Spend> spends) {

        static final Ready NONE = new Ready(List.of(), List.of());

        Ready withFree(int points) {
            List<Integer> more = new ArrayList<>(free);
            more.add(points);
            more.sort(Comparator.reverseOrder());
            return new Ready(List.copyOf(more), spends);
        }

        Ready withFree(List<Integer> descending) {
            return new Ready(descending, spends);
        }
    }

    record Windows(int actionSlots, int statusSlots) {

        int slots() {
            return actionSlots + statusSlots;
        }
    }

    record Finish(int duringAction, int byStatus) {

        static final Finish NONE = new Finish(0, 0);

        int total() {
            return duringAction + byStatus;
        }

        boolean covers(Finish other) {
            return duringAction >= other.duringAction && total() >= other.total();
        }

        Finish plus(int actionPoints, int statusPoints) {
            return new Finish(duringAction + actionPoints, byStatus + statusPoints);
        }
    }

    static int slots(Game game, Player player) {
        return ScoringReserve.scoringChances(game, player) + (imperialThroughWinnuHero(game, player) ? 1 : 0);
    }

    static Windows windows(Game game, Player player, Player decider) {
        int imperial = ScoringStakes.holdsUnplayedImperial(game, player) ? IMPERIAL_SCORES : 0;
        boolean winnu = scoresByWindow(decider) && imperialThroughWinnuHero(game, player);
        return new Windows(imperial + (winnu ? IMPERIAL_SCORES : 0), STATUS_SCORES);
    }

    static Ready forRace(Ready ready, Player decider) {
        if (scoresByWindow(decider) || ready.spends().size() <= 1) return ready;
        Spend best = ready.spends().stream()
                .max(Comparator.comparingInt(Spend::points))
                .orElseThrow();
        return new Ready(ready.free(), List.of(best));
    }

    private static boolean scoresByWindow(Player decider) {
        return AiExperiments.enabled(decider, AiExperiments.Experiment.SCORING_WINDOWS);
    }

    private static boolean imperialThroughWinnuHero(Game game, Player player) {
        return player.hasLeaderUnlocked(WINNU_HERO)
                && game.getSCList().stream().anyMatch(card -> StrategyCard.of(game, card) == StrategyCard.IMPERIAL);
    }

    static int points(Game game, Player player, int slots) {
        if (slots <= 0) return 0;
        return SearchMemo.remember(
                () -> {
                    Wallet wallet = Wallet.of(game, player);
                    return mostPoints(wallet, ready(game, player, wallet), new Windows(0, slots));
                },
                "public.scoring.plan",
                player,
                slots);
    }

    static Ready ready(Game game, Player player, Wallet wallet) {
        if (!Helper.canPlayerScorePOs(game, player)) return Ready.NONE;
        List<Integer> free = new ArrayList<>();
        List<Spend> spends = new ArrayList<>();
        for (String id : game.getRevealedPublicObjectives().keySet()) {
            if (ObjectivePolicy.hasScored(game, player, id) || !qualifies(game, player, wallet, id)) continue;
            int points = ObjectivePolicy.victoryPoints(id);
            var cost = ObjectiveCatalog.spendCost(id);
            if (cost.isPresent()) spends.add(new Spend(points, cost.get()));
            else free.add(points);
        }
        free.sort(Comparator.reverseOrder());
        return new Ready(List.copyOf(free), List.copyOf(spends));
    }

    static boolean qualifies(Game game, Player player, Wallet wallet, String id) {
        SpendCost cost = ObjectiveCatalog.spendCost(id).orElse(SpendCost.NONE);
        if (isTokenSpend(cost)) return wallet.tokens() >= cost.tokens();
        return ObjectivePolicy.qualifies(game, player, wallet, id);
    }

    private static boolean isTokenSpend(SpendCost cost) {
        return cost.tokens() > 0 && cost.resources() == 0 && cost.influence() == 0 && cost.tradeGoods() == 0;
    }

    static int mostPoints(Wallet wallet, Ready ready, Windows windows) {
        return finishes(wallet, ready, windows).stream()
                .mapToInt(Finish::total)
                .max()
                .orElse(0);
    }

    static List<Finish> finishes(Wallet wallet, Ready ready, Windows windows) {
        List<Finish> found = new ArrayList<>();
        search(wallet, ready.free(), 0, ready.spends(), windows, 0, Finish.NONE, found);
        return found;
    }

    static Finish fastest(List<Finish> finishes, int missing) {
        return finishes.stream()
                .max(Comparator.comparingInt((Finish finish) -> Math.min(finish.total(), missing))
                        .thenComparingInt(finish -> Math.min(finish.duringAction(), missing))
                        .thenComparingInt(Finish::total))
                .orElse(Finish.NONE);
    }

    private static void search(
            Wallet wallet,
            List<Integer> free,
            int nextFree,
            List<Spend> spends,
            Windows windows,
            int slot,
            Finish sofar,
            List<Finish> found) {
        if (slot == windows.slots()) {
            keep(found, sofar);
            return;
        }
        boolean duringAction = slot < windows.actionSlots();
        search(wallet, free, nextFree, spends, windows, slot + 1, sofar, found);
        if (nextFree < free.size()) {
            Finish scored = score(sofar, free.get(nextFree), duringAction);
            search(wallet, free, nextFree + 1, spends, windows, slot + 1, scored, found);
        }
        for (int index = 0; index < spends.size(); index++) {
            Spend spend = spends.get(index);
            var payment = wallet.plan(spend.cost());
            if (payment.isEmpty()) continue;
            List<Spend> remaining = new ArrayList<>(spends);
            remaining.remove(index);
            Finish scored = score(sofar, spend.points(), duringAction);
            search(wallet.without(payment.get()), free, nextFree, remaining, windows, slot + 1, scored, found);
        }
    }

    private static Finish score(Finish sofar, int points, boolean duringAction) {
        return duringAction ? sofar.plus(points, 0) : sofar.plus(0, points);
    }

    private static void keep(List<Finish> found, Finish candidate) {
        if (found.stream().anyMatch(kept -> kept.covers(candidate))) return;
        found.removeIf(candidate::covers);
        found.add(candidate);
    }
}
