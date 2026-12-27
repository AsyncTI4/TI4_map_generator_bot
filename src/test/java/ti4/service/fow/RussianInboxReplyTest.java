package ti4.service.fow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Message;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.SupportedLanguage;
import ti4.service.emoji.ColorEmojis;
import ti4.testUtils.BaseTi4Test;

class RussianInboxReplyTest extends BaseTi4Test {

    // Inbox messages posted before colors were translated still carry the English name.
    @Test
    void repliesFindTheSenderByEitherColorName() {
        Game game = new Game();
        game.setName("inbox-test");
        game.setLanguage("ru");
        game.setFowMode(true);
        Player black = game.addPlayer("1", "Alice");
        black.setFaction("arborec");
        black.setColor("black");
        Player red = game.addPlayer("2", "Bob");
        red.setFaction("sol");
        red.setColor("red");

        for (SupportedLanguage language : List.of(SupportedLanguage.RU, SupportedLanguage.EN)) {
            assertThat(AnonymousCommsService.replyTarget(
                            game, inboxMessage("📨 " + ColorEmojis.getColorEmojiWithName("red", language) + ": hi")))
                    .isEqualTo(red);
        }
    }

    private static Message inboxMessage(String content) {
        Message message = mock(Message.class, RETURNS_DEEP_STUBS);
        when(message.getAuthor().isBot()).thenReturn(true);
        when(message.getComponentTree().findAll(Button.class)).thenReturn(List.of());
        when(message.getContentRaw()).thenReturn(content);
        return message;
    }
}
