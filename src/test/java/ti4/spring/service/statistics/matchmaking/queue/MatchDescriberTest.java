package ti4.spring.service.statistics.matchmaking.queue;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.discord.interactions.buttons.handlers.matchmaking.MatchmakingOptions;

class MatchDescriberTest {

    @Test
    void threadTitleUsesCompactExpansionAndLowercasePace() {
        MatchedGame game =
                game(MatchmakingOptions.POK_AND_TE_EXPANSION_OPTION, "10", "Average (30 days)", List.of(), List.of());
        assertThat(MatchDescriber.threadTitle(game)).isEqualTo("6p, 10vp, PoK + TE, average (30 days) pace");
    }

    @Test
    void threadTitleLeadsWithTiglRanksWhenPresent() {
        MatchedGame game = game(
                MatchmakingOptions.POK_AND_TE_EXPANSION_OPTION,
                "10",
                "Average (30 days)",
                List.of(),
                List.of("Agent", "Commander"));
        assertThat(MatchDescriber.threadTitle(game))
                .isEqualTo("Agent/Commander: 6p, 10vp, PoK + TE, average (30 days) pace");
    }

    @Test
    void severalAcceptedOptionsAreAllListed() {
        MatchedGame game = openGame(List.of("Slower", "Average (30 days)"), List.of());

        assertThat(MatchDescriber.threadTitle(game))
                .isEqualTo("6p, 10/14vp, PoK + TE, slower/average pace, similar timezone");
        assertThat(MatchDescriber.setupBody(game))
                .contains("- **Victory point goal:** 10 or 14\n", "- **Pace:** Slower or Average (30 days)\n");
    }

    // Discord rejects a thread name over 100 characters, which would leave the match unposted.
    @Test
    void threadTitleFitsDiscordsLimit() {
        MatchedGame game = openGame(MatchmakingOptions.PACE_RESTRICTION_OPTIONS, MatchmakingOptions.TIGL_RANK_OPTIONS);

        assertThat(MatchDescriber.threadTitle(game)).hasSizeLessThanOrEqualTo(100);
    }

    private static MatchedGame openGame(List<String> paces, List<String> tiglRanks) {
        return new MatchedGame(
                List.of(),
                List.of(),
                "6",
                List.of("10", "14"),
                List.of(MatchmakingOptions.POK_AND_TE_EXPANSION_OPTION),
                paces,
                List.of(MatchmakingOptions.SIMILAR_ACTIVE_HOURS_OPTION),
                tiglRanks);
    }

    private static MatchedGame game(
            String expansion, String victoryPoints, String pace, List<String> restrictions, List<String> tiglRanks) {
        return new MatchedGame(
                List.of(),
                List.of(),
                "6",
                List.of(victoryPoints),
                List.of(expansion),
                List.of(pace),
                restrictions,
                tiglRanks);
    }
}
