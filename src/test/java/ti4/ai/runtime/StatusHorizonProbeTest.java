package ti4.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import ti4.ai.turn.TurnOption;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.testUtils.BaseTi4Test;

// The status-horizon lookahead (AI_LOOKAHEAD_PLAN.md, toward steps 5 and 10). One seeded game plays to round R; at the
// start of the first action-phase turn with at most U seats still in the round, the active seat decides. Its turn
// options are ranked across tactical, strategic and component actions (TurnActionRanker), and LookaheadSelection picks
// what to play out: the top 3 that are not weak (worth at least LookaheadSelection.MIN_VALUE after their cost), plus
// the best strategy card if it is not among them. With no strong move, or only one, or a forced one, there is no
// lookahead: the seat just takes it (or ends its turn). Each option is played over hidden worlds k = 1..W next to the
// AI's own choice as played by its rules: the probe restores the branch, draws world k for the deciding seat, applies
// the option and plays every seat to the end of round R's status-phase scoring (StatusHorizonProbe). Options share
// worlds and dice streams.
//
// Each option's final boards are scored (BoardScore): own points first, then own economy (tokens, trade goods, units,
// technology), then how poor the other seats' boards are. The option with the best mean board is the one the
// lookahead would take; the report says whether that is the AI's own choice.
//
// Checks: no sample LEAKs, at most one is dropped per option, the AI's own root line is the same in every world (if
// not, the live policy reads hidden information), and with -Dai.selfplay.horizon.aa=true (the default) the AI's choice
// played again gives the same sample in every world.
//
// mvn -o test -Dtest=StatusHorizonProbeTest -Dai.selfplay.horizon=true
//     [-Dai.selfplay.horizon.seed=9300 -Dai.selfplay.horizon.round=3 -Dai.selfplay.horizon.unpassed=3
//      -Dai.selfplay.horizon.worlds=8 -Dai.selfplay.horizon.aa=true -Dai.selfplay.horizon.every=6
//      -Dai.selfplay.horizon.tie.points=0.25 -Dai.selfplay.horizon.tie.economy=1.0]
@EnabledIfSystemProperty(named = "ai.selfplay.horizon", matches = "true")
class StatusHorizonProbeTest extends BaseTi4Test {

    private static final List<String> FACTIONS = List.of("nekro", "sardakk", "hacan", "letnev", "sol", "xxcha");
    private static final long VIRTUAL_DAY = 24 * 60 * 60 * 1000L;
    private static final long SEED = Long.getLong("ai.selfplay.horizon.seed", 9300L);
    private static final int ROUND = Integer.getInteger("ai.selfplay.horizon.round", 3);
    private static final int UNPASSED = Integer.getInteger("ai.selfplay.horizon.unpassed", 3);
    private static final int WORLDS = Integer.getInteger("ai.selfplay.horizon.worlds", 8);
    private static final boolean AA = Boolean.parseBoolean(System.getProperty("ai.selfplay.horizon.aa", "true"));
    private static final int MAX_BRANCH_TRIES = 6;
    // When set, every ranked option (weak ones too) and every held-back strategy card is played out, up to this many,
    // instead of only what LookaheadSelection picks. 0 (the default) keeps the live selection.
    private static final int EVERY_OPTION = Integer.getInteger("ai.selfplay.horizon.every", 0);

    @Test
    void playsEachOptionToTheStatusHorizon() throws Exception {
        try (SelfPlayEnvironment env = new SelfPlayEnvironment(1_790_000_000_000L + SEED)) {
            SelfPlayGame selfPlay = new SelfPlayGame(env, "aihorizon" + SEED, (int) SEED, SEED);
            try {
                selfPlay.setUp(FACTIONS);
                StatusHorizonProbe probe = branch(selfPlay, env);
                String decider = probe.decider;

                Map<String, List<StatusHorizonProbe.Sample>> byOption = new LinkedHashMap<>();
                play(probe, StatusHorizonProbe.POLICY, byOption);
                if (AA) play(probe, StatusHorizonProbe.POLICY_AGAIN, byOption);
                System.out.println("HORIZON ranked turn options: "
                        + probe.ranked.stream().map(TurnOption::describe).toList());
                System.out.println("HORIZON lookahead selection: "
                        + (probe.selection == null
                                ? "not read (the seat never chose a turn action)"
                                : probe.selection.describe()));
                List<StatusHorizonProbe.Option> options =
                        EVERY_OPTION > 0 ? probe.everyOption(EVERY_OPTION) : probe.options();
                if (EVERY_OPTION > 0) {
                    System.out.println("HORIZON playing every ranked option: "
                            + options.stream()
                                    .map(StatusHorizonProbe.Option::name)
                                    .toList());
                }
                for (StatusHorizonProbe.Option option : options) play(probe, option, byOption);

                Report report = report(decider, probe.round, byOption);
                assertThat(report.leaks())
                        .as("samples that went past the horizon")
                        .isZero();
                assertThat(report.aaMismatches())
                        .as("worlds where the A/A replay differs (ending, gains, board, ticks or root line)")
                        .isZero();
                // Weak options played only for the comparison may not fit the board (a card with no target); they are
                // reported, not held to the drop limit.
                if (EVERY_OPTION == 0) {
                    assertThat(report.mostDropped())
                            .as("dropped samples for the worst option")
                            .isLessThanOrEqualTo(1);
                }
                assertThat(report.policyRootLines())
                        .as("the AI root line must not depend on the hidden world, else the live policy reads"
                                + " hidden information")
                        .hasSizeLessThanOrEqualTo(1);
            } finally {
                // The queue deletes its checkout after the run, so the -Dai.selfplay.watch trace goes to the log.
                synchronized (env) {
                    env.watched.forEach(line -> System.out.println("WATCHED " + line));
                }
                env.decisionOverride = null;
                AiRuntime.forget(selfPlay.name);
                GameManager.delete(selfPlay.name);
            }
        }
    }

    private static void play(
            StatusHorizonProbe probe,
            StatusHorizonProbe.Option option,
            Map<String, List<StatusHorizonProbe.Sample>> byOption) {
        List<StatusHorizonProbe.Sample> samples = new ArrayList<>();
        for (int k = 1; k <= WORLDS; k++) {
            StatusHorizonProbe.Sample sample = probe.sample(option, SEED * 1000 + k);
            System.out.printf(
                    "HORIZON %-24s world %d %-8s %s root=%s gains=%s board=[%s] cpu=%ds ticks=%d%n",
                    option.name(),
                    k,
                    sample.ending(),
                    sample.detail(),
                    sample.rootLine(),
                    sample.gains(),
                    sample.board(),
                    sample.cpuMillis() / 1000,
                    sample.ticks());
            samples.add(sample);
        }
        byOption.put(option.name(), samples);
    }

    // Plays to the first usable turn start: one where every other seat's cards-info thread can be reposted. A branch
    // refused for its own state (a pending prompt) is skipped for the next turn start, up to MAX_BRANCH_TRIES times.
    private static StatusHorizonProbe branch(SelfPlayGame selfPlay, SelfPlayEnvironment env) {
        java.util.function.Predicate<Game> turnStart = StatusHorizonProbe.turnStart(ROUND, UNPASSED);
        for (int attempt = 1; attempt <= MAX_BRANCH_TRIES; attempt++) {
            SelfPlayGame.Outcome toBranch = selfPlay.run(turnStart, 14 * VIRTUAL_DAY, 100_000);
            assertThat(toBranch.ending())
                    .as("reached a branch point in round " + ROUND)
                    .isEqualTo(SelfPlayGame.Ending.STOP_CONDITION);
            Game game = GameManager.getManagedGame(selfPlay.name).getGame();
            String decider = game.getActivePlayer().getFaction();
            StatusHorizonProbe probe = new StatusHorizonProbe(env, selfPlay, decider);
            java.util.Optional<String> refused = probe.branchRefusal();
            if (refused.isEmpty()) {
                printOpponentKeys(game, decider);
                return probe;
            }
            System.out.println("HORIZON branch " + attempt + " at " + decider + "'s turn refused: " + refused.get());
        }
        throw new AssertionError("no usable branch point in " + MAX_BRANCH_TRIES + " turn starts");
    }

    record Report(int leaks, int aaMismatches, int mostDropped, java.util.Set<List<String>> policyRootLines) {}

    private static Report report(String decider, int round, Map<String, List<StatusHorizonProbe.Sample>> byOption) {
        System.out.println("=== STATUS HORIZON: seed " + SEED + ", round " + round + ", deciding seat " + decider + ", "
                + WORLDS + " worlds per option ===");
        int leaks = 0;
        int mostDropped = 0;
        for (List<StatusHorizonProbe.Sample> samples : byOption.values()) {
            Map<StatusHorizonProbe.Ending, Integer> endings = new EnumMap<>(StatusHorizonProbe.Ending.class);
            samples.forEach(sample -> endings.merge(sample.ending(), 1, Integer::sum));
            leaks += endings.getOrDefault(StatusHorizonProbe.Ending.LEAK, 0);
            mostDropped = Math.max(mostDropped, endings.getOrDefault(StatusHorizonProbe.Ending.DROPPED, 0));
            StatusHorizonProbe.Sample first = samples.getFirst();
            double cpu = samples.stream()
                    .mapToLong(StatusHorizonProbe.Sample::cpuMillis)
                    .average()
                    .orElse(0);
            double gain = samples.stream()
                    .filter(StatusHorizonProbe.Sample::scored)
                    .mapToInt(sample -> sample.gainOf(decider))
                    .average()
                    .orElse(Double.NaN);
            System.out.printf(
                    "  %-12s endings %s  mean own gain %.2f  mean CPU %.0f s%n",
                    first.option(), endings, gain, cpu / 1000);
        }
        List<StatusHorizonProbe.Sample> policy = byOption.get(StatusHorizonProbe.POLICY.name());
        List<StatusHorizonProbe.Sample> again =
                byOption.getOrDefault(StatusHorizonProbe.POLICY_AGAIN.name(), List.of());
        java.util.Set<List<String>> roots = new java.util.LinkedHashSet<>();
        for (List<StatusHorizonProbe.Sample> samples : List.of(policy, again)) {
            samples.forEach(sample -> {
                if (!sample.rootLine().isEmpty()) roots.add(sample.rootLine());
            });
        }
        System.out.println("  AI root line across worlds: " + roots
                + (roots.size() > 1 ? "  <- differs: the live policy reads hidden information" : ""));
        int aaMismatches = 0;
        for (int i = 0; i < Math.min(policy.size(), again.size()); i++) {
            if (!policy.get(i).fingerprint().equals(again.get(i).fingerprint())) {
                aaMismatches++;
                System.out.println("  A/A differs in world " + (i + 1) + ": "
                        + policy.get(i).fingerprint() + " vs " + again.get(i).fingerprint());
            }
        }
        for (Map.Entry<String, List<StatusHorizonProbe.Sample>> option : byOption.entrySet()) {
            if (option.getKey().equals(StatusHorizonProbe.POLICY.name())) continue;
            Paired gain = paired(policy, option.getValue(), sample -> sample.gainOf(decider));
            Paired margin = paired(policy, option.getValue(), sample -> sample.marginOf(decider));
            System.out.printf(
                    "  %-12s vs policy: own gain %+.2f (SD %.2f, %d of %d pairs differ), margin %+.2f (SD %.2f)%n",
                    option.getKey(), gain.mean(), gain.sd(), gain.nonTied(), gain.pairs(), margin.mean(), margin.sd());
        }
        if (byOption.size() > (byOption.containsKey(StatusHorizonProbe.POLICY_AGAIN.name()) ? 2 : 1)) {
            printRanking(byOption);
        } else {
            System.out.println(
                    "  no lookahead was played (see the selection above); the seat takes the selection's move");
        }
        return new Report(leaks, aaMismatches, mostDropped, roots);
    }

    // Ranks the options (not the A/A replay) by their mean final board, and names the one the lookahead would take.
    private static void printRanking(Map<String, List<StatusHorizonProbe.Sample>> byOption) {
        Map<String, List<StatusHorizonProbe.Sample>> compared = new LinkedHashMap<>(byOption);
        compared.remove(StatusHorizonProbe.POLICY_AGAIN.name());
        // Only worlds every option finished, so the means compare the same hidden worlds and dice.
        List<Integer> shared = new ArrayList<>();
        for (int world = 0; world < WORLDS; world++) {
            int index = world;
            boolean everyOption = compared.values().stream()
                    .allMatch(samples ->
                            index < samples.size() && samples.get(index).board() != null);
            if (everyOption) shared.add(world);
        }
        Map<String, BoardScore> means = new LinkedHashMap<>();
        if (!shared.isEmpty()) {
            compared.forEach((option, samples) -> means.put(
                    option,
                    BoardScore.mean(shared.stream()
                            .map(world -> samples.get(world).board())
                            .toList())));
        }
        List<String> ranked =
                BoardScore.rank(new ArrayList<>(means.keySet()), means::get, BoardScore.Tolerance.DEFAULT);
        System.out.println("  board ranking over the " + shared.size() + " of " + WORLDS
                + " worlds every option finished (own points, own economy, best rival points, best rival economy;"
                + " ties within " + BoardScore.Tolerance.DEFAULT + "):");
        for (int i = 0; i < ranked.size(); i++) {
            System.out.printf("    %d. %-24s %s%n", i + 1, ranked.get(i), means.get(ranked.get(i)));
        }
        if (ranked.isEmpty()) return;
        String take = ranked.getFirst();
        System.out.println("  lookahead takes: " + take
                + (take.equals(StatusHorizonProbe.POLICY.name())
                        ? " (the AI's own choice)"
                        : " (not the AI's own choice)"));
    }

    record Paired(int pairs, int nonTied, double mean, double sd) {}

    private static Paired paired(
            List<StatusHorizonProbe.Sample> base,
            List<StatusHorizonProbe.Sample> other,
            java.util.function.ToIntFunction<StatusHorizonProbe.Sample> value) {
        List<Integer> differences = new ArrayList<>();
        for (int i = 0; i < Math.min(base.size(), other.size()); i++) {
            if (!base.get(i).scored() || !other.get(i).scored()) continue;
            differences.add(value.applyAsInt(other.get(i)) - value.applyAsInt(base.get(i)));
        }
        int n = differences.size();
        double mean = differences.stream().mapToInt(Integer::intValue).average().orElse(0);
        double variance = n < 2
                ? 0
                : differences.stream().mapToDouble(d -> (d - mean) * (d - mean)).sum() / (n - 1);
        int nonTied = (int) differences.stream().filter(d -> d != 0).count();
        return new Paired(n, nonTied, mean, Math.sqrt(variance));
    }

    // Every stored value on another seat is a possible carrier of hidden state that HiddenWorld does not resample.
    // Printing the key families at the branch makes new carriers visible for review.
    private static void printOpponentKeys(Game game, String decider) {
        Map<String, Integer> families = new TreeMap<>();
        for (Player player : game.getRealPlayers()) {
            if (player.getFaction().equals(decider)) continue;
            for (String key : player.getStoredValueMap().keySet()) {
                families.merge(key.replaceAll("_[a-z0-9]+$", "_*"), 1, Integer::sum);
            }
        }
        System.out.println("HORIZON opponent stored-value keys at the branch: " + families);
    }
}
