package ti4.message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Set;
import java.util.function.Predicate;
import net.dv8tion.jda.api.entities.Message;
import org.junit.jupiter.api.Test;

class ManagedMessageTagTest {

    @Test
    void onlyTheTurnTagMarksATurnMessage() {
        // The text is never read: a translated prompt is a turn message through its tag alone, and every sender
        // of the English end-turn prompts now passes the tag (TurnMessages.sendEndTurnPrompt).
        assertThat(MessageHelper.isTurnMessage(GameMessageType.TURN)).isTrue();
        assertThat(MessageHelper.isTurnMessage(null)).isFalse();
        assertThat(MessageHelper.isTurnMessage(GameMessageType.VISIONARIA)).isFalse();
    }

    @Test
    void taggedIdMatchesEvenWhenTheTextDoesNot() {
        Predicate<Message> legacy = message -> message.getContentRaw().startsWith("**Tradables**");
        Predicate<Message> match = TaggedMessages.taggedOr(Set.of("1"), legacy);

        assertThat(match.test(message("1", "**Торгуемое**"))).isTrue();
        assertThat(match.test(message("2", "**Tradables** (1/2)"))).isTrue();
        assertThat(match.test(message("3", "something else"))).isFalse();
    }

    private static Message message(String id, String content) {
        Message message = mock(Message.class);
        when(message.getId()).thenReturn(id);
        when(message.getContentRaw()).thenReturn(content);
        return message;
    }
}
