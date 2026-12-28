package ti4.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ti4.discord.interactions.routing.ComponentIdEnvelope;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.service.leader.UnlockLeaderService;
import ti4.testUtils.BaseTi4Test;
import ti4.testUtils.discord.FakeChannel;
import ti4.testUtils.discord.FakeMessage;

// Seats every official faction outside the six default ones at tables that play a few rounds in-process, with all
// leaders, breakthroughs and faction technologies unlocked from the first turn, so the prompts of each faction's
// components turn up early.
// A game must reach its stop round without a seat getting stuck.
//
// For looking at one table: -Dai.selfplay.lineup=saar,muaat,... with -Dai.selfplay.lineup.rounds=N. The output lists,
// per button family, the prompts no rule answered (FALLBACK) and the faction's own buttons nobody ever pressed
// (UNPRESSED).
@Tag("selfplay")
class OfficialFactionsSelfPlayTest extends BaseTi4Test {

    private static final long VIRTUAL_DAY = 24 * 60 * 60 * 1000L;
    private static final int ROUNDS = Integer.getInteger("ai.selfplay.lineup.rounds", 2);
    private static final int MAX_TICKS = 2500 * ROUNDS;
    private static final List<List<String>> LINEUPS = List.of(
            List.of("arborec", "ghost", "mentak", "muaat", "saar", "yssaril"),
            List.of("argent", "cabal", "empyrean", "mahact", "nomad", "naaz"),
            List.of("titans", "keleresm", "bastion", "crimson", "deepwrought", "firmament"),
            List.of("ralnel", "keleresa", "winnu", "naalu", "yin", "l1z1x"),
            List.of("keleresx", "sol", "letnev", "hacan", "jolnar", "nekro"));

    @Test
    void everyOfficialFactionPlaysItsFirstRounds() throws Exception {
        String chosen = System.getProperty("ai.selfplay.lineup", "");
        List<List<String>> lineups = chosen.isBlank() ? LINEUPS : List.of(List.of(chosen.split(",")));
        List<SelfPlayGame.Outcome> outcomes =
                SelfPlayBatch.play(0, lineups.size(), lineups.size(), "ai-factions", slot -> play(lineups, slot));
        assertThat(outcomes)
                .allSatisfy(outcome -> assertThat(outcome.ending())
                        .as(outcome.report())
                        .isEqualTo(SelfPlayGame.Ending.STOP_CONDITION));
    }

    private static SelfPlayGame.Outcome play(List<List<String>> lineups, int slot) throws Exception {
        long seed = SelfPlayGame.BASE_SEED + slot;
        try (SelfPlayEnvironment env = new SelfPlayEnvironment(SelfPlayGame.CLOCK_START + slot)) {
            SelfPlayGame game = new SelfPlayGame(env, SelfPlayGame.seededName("aifac", seed), slot, seed);
            try {
                game.setUp(lineups.get(slot));
                SelfPlayGame.Outcome outcome = game.run(new Unlocked(game), 30 * VIRTUAL_DAY, MAX_TICKS);
                print(env, lineups.get(slot), outcome);
                return outcome;
            } finally {
                game.forget();
            }
        }
    }

    private static final class Unlocked implements Predicate<Game> {

        private final SelfPlayGame selfPlay;
        private boolean unlocked;

        private Unlocked(SelfPlayGame selfPlay) {
            this.selfPlay = selfPlay;
        }

        @Override
        public boolean test(Game game) {
            if (!unlocked && "action".equalsIgnoreCase(game.getPhaseOfGame())) {
                unlocked = true;
                selfPlay.force(game, Unlocked::unlockEverything);
            }
            return game.getRound() > ROUNDS;
        }

        private static void unlockEverything(Game game) {
            for (Player player : game.getRealPlayers()) {
                for (Leader leader : List.copyOf(player.getLeaders())) {
                    if (leader.isLocked()) UnlockLeaderService.unlockLeader(leader.getId(), game, player);
                }
                BreakthroughCommandHelper.unlockAllBreakthroughs(game, player);
                List.copyOf(player.getFactionTechs()).stream()
                        .filter(tech -> !player.hasTech(tech))
                        .forEach(player::addTech);
            }
        }
    }

    private static synchronized void print(SelfPlayEnvironment env, List<String> lineup, SelfPlayGame.Outcome outcome) {
        System.out.println("LINEUP " + lineup + " " + outcome.ending() + " round " + outcome.round() + " ticks "
                + outcome.ticks() + " " + outcome.wallSeconds() + "s points " + outcome.victoryPoints());
        env.fallbacks.forEach(line -> System.out.println("FALLBACK " + line));
        env.botProblems.forEach(line -> System.out.println("PROBLEM " + line));
        unpressed(env, lineup).forEach((family, count) -> System.out.println("UNPRESSED " + family + " x" + count));
        env.pressedHandlers.forEach((handler, count) -> System.out.println("PRESSED " + handler + " x" + count));
        env.leaders.lines().forEach(line -> System.out.println("LEADERS " + line));
    }

    private static Map<String, Integer> unpressed(SelfPlayEnvironment env, List<String> lineup) {
        Map<String, Integer> families = new TreeMap<>();
        for (FakeChannel channel : env.discord.channels()) {
            for (FakeMessage message : channel.messages()) {
                for (Button button : message.buttons()) {
                    if (button.getCustomId() == null) continue;
                    ComponentIdEnvelope envelope = ComponentIdEnvelope.decode(button.getCustomId());
                    String handler = envelope.handlerId() == null ? "" : envelope.handlerId();
                    String family = handler.contains("_") ? handler.substring(0, handler.indexOf('_')) : handler;
                    if (env.pressedHandlers.keySet().stream().anyMatch(pressed -> pressed.startsWith(family))) continue;
                    String owner = envelope.ownerFaction() == null ? "anyone" : envelope.ownerFaction();
                    families.merge(owner + " " + handler.replaceAll("\\d{3,}", "#"), 1, Integer::sum);
                }
            }
        }
        return families;
    }
}
