package ti4.message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.dv8tion.jda.api.entities.Message;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import ti4.game.Game;
import ti4.spring.context.SpringContext;
import ti4.spring.service.gamemessage.GameMessageService;

class SpendSummariesTest {

    // In-memory stand-in for the game_message table, keyed the way GameMessageService keys it: (game, type, key).
    private final List<String> gameNames = new ArrayList<>();
    private final List<GameMessage> rows = new ArrayList<>();
    private MockedStatic<SpringContext> spring;

    @BeforeEach
    void fakeTheStore() {
        GameMessageService service = mock(GameMessageService.class);
        when(service.replace(anyString(), any(GameMessage.class))).thenAnswer(invocation -> {
            String gameName = invocation.getArgument(0);
            GameMessage message = invocation.getArgument(1);
            for (int i = 0; i < rows.size(); i++) {
                if (gameNames.get(i).equals(gameName)
                        && rows.get(i).type() == message.type()
                        && Objects.equals(rows.get(i).key(), message.key())) {
                    String replaced = rows.get(i).messageId();
                    rows.set(i, message);
                    return Optional.of(replaced);
                }
            }
            gameNames.add(gameName);
            rows.add(message);
            return Optional.empty();
        });
        when(service.getOne(anyString(), any(GameMessageType.class), nullable(String.class)))
                .thenAnswer(invocation -> {
                    String gameName = invocation.getArgument(0);
                    GameMessageType type = invocation.getArgument(1);
                    String key = invocation.getArgument(2);
                    for (int i = 0; i < rows.size(); i++) {
                        if (gameNames.get(i).equals(gameName)
                                && rows.get(i).type() == type
                                && Objects.equals(rows.get(i).key(), key)) {
                            return Optional.of(rows.get(i));
                        }
                    }
                    return Optional.empty();
                });
        spring = Mockito.mockStatic(SpringContext.class, Mockito.CALLS_REAL_METHODS);
        spring.when(() -> SpringContext.getBean(GameMessageService.class)).thenReturn(service);
    }

    @AfterEach
    void closeStatic() {
        spring.close();
    }

    @Test
    void onlySpendSummarySendsThatFitInOneMessageAreTagged() {
        assertThat(SpendSummaries.shouldTag(GameMessageType.SPEND_SUMMARY, true))
                .isTrue();
        // A split send only reaches the success callback with its last chunk, which may not hold the summary text.
        assertThat(SpendSummaries.shouldTag(GameMessageType.SPEND_SUMMARY, false))
                .isFalse();
        assertThat(SpendSummaries.shouldTag(null, true)).isFalse();
        assertThat(SpendSummaries.shouldTag(GameMessageType.TURN, true)).isFalse();
        assertThat(SpendSummaries.shouldTag(GameMessageType.VISIONARIA, true)).isFalse();
    }

    @Test
    void aMessageIsASpendSummaryOnlyOnceTagged() {
        Game game = game("pbd1");
        Message summary = message("100");
        Message buttons = message("101");

        assertThat(SpendSummaries.isSpendSummary(game, summary)).isFalse();
        SpendSummaries.tag("pbd1", summary, 1L);

        assertThat(SpendSummaries.isSpendSummary(game, summary)).isTrue();
        assertThat(SpendSummaries.isSpendSummary(game, buttons)).isFalse();
        assertThat(SpendSummaries.isSpendSummary(game("pbd2"), summary)).isFalse();
    }

    @Test
    void manySummariesInOneGameKeepTheirOwnTags() {
        Game game = game("pbd1");
        SpendSummaries.tag("pbd1", message("100"), 1L);
        SpendSummaries.tag("pbd1", message("200"), 2L);
        SpendSummaries.tag("pbd1", message("200"), 3L);

        assertThat(SpendSummaries.isSpendSummary(game, message("100"))).isTrue();
        assertThat(SpendSummaries.isSpendSummary(game, message("200"))).isTrue();
        assertThat(rows).hasSize(2);
        assertThat(rows).allMatch(row -> row.type() == GameMessageType.SPEND_SUMMARY);
    }

    @Test
    void spendSummaryIsAppendedLastBecauseTheTypeIsStoredByName() {
        GameMessageType[] types = GameMessageType.values();
        assertThat(types[types.length - 1]).isEqualTo(GameMessageType.SPEND_SUMMARY);
    }

    private static Game game(String name) {
        Game game = mock(Game.class);
        when(game.getName()).thenReturn(name);
        return game;
    }

    private static Message message(String id) {
        Message message = mock(Message.class);
        when(message.getId()).thenReturn(id);
        return message;
    }
}
