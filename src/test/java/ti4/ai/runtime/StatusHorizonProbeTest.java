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
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.testUtils.BaseTi4Test;

// The first status-horizon lookahead experiment (AI_LOOKAHEAD_PLAN.md, toward steps 5 and 10). One seeded game plays to
// round R; at the start of the first action-phase turn with at most U seats still in the round, the active seat is the
// deciding seat. For each option (the AI's own choice, the same choice again as an A/A check, and passing at once) and
// each hidden world k = 1..W, the probe restores the branch, draws world k for the deciding seat, applies the option
// and
// plays to the end of round R's status-phase scoring (StatusHorizonProbe). Options share worlds and dice streams.
//
// Pass criteria before anything larger: the A/A difference is exactly 0 in every world, no sample LEAKs, at most one is
// dropped, and the AI's own root decision is the same in every world (if it is not, the live policy reads hidden
// information). The report also gives the tie rate, the paired SD of the differences and the CPU per sample, to size K
// for a real study: n ~ 7.84 * SD^2 / delta^2.
//
// mvn -o test -Dtest=StatusHorizonProbeTest -Dai.selfplay.horizon=true
//     [-Dai.selfplay.horizon.seed=9300 -Dai.selfplay.horizon.round=3 -Dai.selfplay.horizon.unpassed=3
//      -Dai.selfplay.horizon.worlds=8]
@EnabledIfSystemProperty(named = "ai.selfplay.horizon", matches = "true")
class StatusHorizonProbeTest extends BaseTi4Test {

    private static final List<String> FACTIONS = List.of("nekro", "sardakk", "hacan", "letnev", "sol", "xxcha");
    private static final long VIRTUAL_DAY = 24 * 60 * 60 * 1000L;
    private static final long SEED = Long.getLong("ai.selfplay.horizon.seed", 9300L);
    private static final int ROUND = Integer.getInteger("ai.selfplay.horizon.round", 3);
    private static final int UNPASSED = Integer.getInteger("ai.selfplay.horizon.unpassed", 3);
    private static final int WORLDS = Integer.getInteger("ai.selfplay.horizon.worlds", 8);
    private static final int MAX_BRANCH_TRIES = 6;
    private static final List<StatusHorizonProbe.Option> OPTIONS =
            List.of(StatusHorizonProbe.POLICY, StatusHorizonProbe.POLICY_AGAIN, StatusHorizonProbe.PASS);

    @Test
    void playsEachOptionToTheStatusHorizon() throws Exception {
        try (SelfPlayEnvironment env = new SelfPlayEnvironment(1_790_000_000_000L + SEED)) {
            SelfPlayGame selfPlay = new SelfPlayGame(env, "aihorizon" + SEED, (int) SEED, SEED);
            try {
                selfPlay.setUp(FACTIONS);
                StatusHorizonProbe probe = branch(selfPlay, env);
                String decider = probe.decider;

                Map<String, List<StatusHorizonProbe.Sample>> byOption = new LinkedHashMap<>();
                for (StatusHorizonProbe.Option option : OPTIONS) {
                    List<StatusHorizonProbe.Sample> samples = new ArrayList<>();
                    for (int k = 1; k <= WORLDS; k++) {
                        StatusHorizonProbe.Sample sample = probe.sample(option, SEED * 1000 + k);
                        System.out.printf(
                                "HORIZON %-12s world %d %-8s %s root=%s gains=%s cpu=%ds ticks=%d%n",
                                option.name(),
                                k,
                                sample.ending(),
                                sample.detail(),
                                sample.rootLine(),
                                sample.gains(),
                                sample.cpuMillis() / 1000,
                                sample.ticks());
                        samples.add(sample);
                    }
                    byOption.put(option.name(), samples);
                }
                Report report = report(decider, probe.round, byOption);
                assertThat(report.leaks())
                        .as("samples that went past the horizon")
                        .isZero();
                assertThat(report.aaMismatches())
                        .as("worlds where the A/A replay differs (ending, gains, ticks or root line)")
                        .isZero();
                assertThat(report.mostDropped())
                        .as("dropped samples for the worst option")
                        .isLessThanOrEqualTo(1);
                assertThat(report.policyRootLines())
                        .as("the AI root line must not depend on the hidden world, else the live policy reads"
                                + " hidden information")
                        .hasSizeLessThanOrEqualTo(1);
            } finally {
                env.decisionOverride = null;
                AiRuntime.forget(selfPlay.name);
                GameManager.delete(selfPlay.name);
            }
        }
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
        List<StatusHorizonProbe.Sample> again = byOption.get(StatusHorizonProbe.POLICY_AGAIN.name());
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
        return new Report(leaks, aaMismatches, mostDropped, roots);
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
