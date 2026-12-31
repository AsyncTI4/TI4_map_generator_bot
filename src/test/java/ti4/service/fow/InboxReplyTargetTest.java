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

class InboxReplyTargetTest extends BaseTi4Test {

    // Inbox messages posted before colors were translated still carry the English name.
    @Test
    void repliesInRussianGamesFindTheSenderByEitherColorName() {
        assertReplyFindsRed("ru", SupportedLanguage.RU);
        assertReplyFindsRed("ru", SupportedLanguage.EN);
    }

    // The game's language and the English fallback are the same here, which once crashed the lookup.
    @Test
    void repliesInEnglishGamesFindTheSender() {
        assertReplyFindsRed("en", SupportedLanguage.EN);
    }

    private static void assertReplyFindsRed(String gameLanguage, SupportedLanguage messageLanguage) {
        Game game = new Game();
        game.setName("inbox-test");
        game.setLanguage(gameLanguage);
        game.setFowMode(true);
        Player black = game.addPlayer("1", "Alice");
        black.setFaction("arborec");
        black.setColor("black");
        Player red = game.addPlayer("2", "Bob");
        red.setFaction("sol");
        red.setColor("red");

        Message message = inboxMessage("📨 " + ColorEmojis.getColorEmojiWithName("red", messageLanguage) + ": hi");

        assertThat(AnonymousCommsService.replyTarget(game, message)).isEqualTo(red);
    }

    private static Message inboxMessage(String content) {
        Message message = mock(Message.class, RETURNS_DEEP_STUBS);
        when(message.getAuthor().isBot()).thenReturn(true);
        when(message.getComponentTree().findAll(Button.class)).thenReturn(List.of());
        when(message.getContentRaw()).thenReturn(content);
        return message;
    }
}
