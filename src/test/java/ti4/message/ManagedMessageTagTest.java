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
    void turnTagMarksATurnMessageWhateverItsText() {
        // A translated prompt has none of the English phrases; the tag alone must be enough.
        assertThat(MessageHelper.isTurnMessage("Используйте кнопки, чтобы закончить ход.", GameMessageType.TURN))
                .isTrue();
    }

    @Test
    void untaggedEnglishTurnTextStillCounts() {
        assertThat(MessageHelper.isTurnMessage("Use buttons to do your turn. ", null))
                .isTrue();
        assertThat(MessageHelper.isTurnMessage("Use buttons to end turn or do another action.", null))
                .isTrue();
        assertThat(MessageHelper.isTurnMessage("Use the buttons to end turn.", null))
                .isTrue();
    }

    @Test
    void otherMessagesAreNotTurnMessages() {
        assertThat(MessageHelper.isTurnMessage("Please choose a planet.", null)).isFalse();
        assertThat(MessageHelper.isTurnMessage("Please choose a planet.", GameMessageType.VISIONARIA))
                .isFalse();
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
