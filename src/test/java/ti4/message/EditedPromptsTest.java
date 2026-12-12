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

class EditedPromptsTest {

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
    void aPromptIsEditedOnlyAfterItIsMarked() {
        Game game = game("pbd1");
        Message prompt = message("100");

        assertThat(EditedPrompts.wasEdited(game, prompt)).isFalse();
        EditedPrompts.markEdited(game, prompt);
        assertThat(EditedPrompts.wasEdited(game, prompt)).isTrue();
    }

    @Test
    void markingOnePromptLeavesOtherPromptsUntouched() {
        // Many prompts are edited in one game; each message id is its own key, so marks never replace each other.
        Game game = game("pbd1");
        Message first = message("100");
        Message second = message("200");

        EditedPrompts.markEdited(game, first);
        assertThat(EditedPrompts.wasEdited(game, second)).isFalse();

        EditedPrompts.markEdited(game, second);
        assertThat(EditedPrompts.wasEdited(game, first)).isTrue();
        assertThat(EditedPrompts.wasEdited(game, second)).isTrue();
    }

    @Test
    void marksAreScopedToTheirGame() {
        Message prompt = message("100");

        EditedPrompts.markEdited(game("pbd1"), prompt);

        assertThat(EditedPrompts.wasEdited(game("pbd2"), prompt)).isFalse();
    }

    @Test
    void markingTwiceKeepsASingleRow() {
        Game game = game("pbd1");
        Message prompt = message("100");

        EditedPrompts.markEdited(game, prompt);
        EditedPrompts.markEdited(game, prompt);

        assertThat(rows).hasSize(1);
        assertThat(rows.getFirst().type()).isEqualTo(GameMessageType.EDITED_PROMPT);
    }

    @Test
    void editedPromptWasAppendedAtTheEndBecauseTheTypeIsStoredByName() {
        // SPEND_SUMMARY was appended after it later; nothing may be inserted in between.
        assertThat(GameMessageType.values()).endsWith(GameMessageType.EDITED_PROMPT, GameMessageType.SPEND_SUMMARY);
    }

    private static Game game(String name) {
        Game game = mock(Game.class);
        when(game.getName()).thenReturn(name);
        when(game.getLastModifiedDate()).thenReturn(1L);
        return game;
    }

    private static Message message(String id) {
        Message message = mock(Message.class);
        when(message.getId()).thenReturn(id);
        return message;
    }
}
