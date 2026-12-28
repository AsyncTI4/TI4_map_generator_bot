package ti4.service.option;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;

import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ti4.game.Game;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class GameOptionServiceTest extends BaseTi4Test {

    @ParameterizedTest
    @CsvSource({"en, 1", "ru, 0"})
    void offersLinksToTheEnglishRulesSiteOnlyInEnglishGames(String language, int offers) {
        Game game = new Game();
        game.setLanguage(language);
        MessageChannel channel = mock(MessageChannel.class);

        try (var messages = mockStatic(MessageHelper.class)) {
            GameOptionService.offerGameOptionButtons(game, channel);

            messages.verify(
                    () -> MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                            eq(channel), eq(Msg.of("setup.options.links")), eq(game), any()),
                    times(offers));
            messages.verify(() -> MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                    eq(channel), eq(Msg.of("setup.options.language")), eq(game), any()));
        }
    }
}
