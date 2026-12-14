package ti4.discord.interactions.buttons.handlers.phases;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ti4.game.Game;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class StatusPhaseLanguageTest extends BaseTi4Test {
    @ParameterizedTest
    @CsvSource({"EN,RUSSIAN", "RU,ENGLISH_US"})
    void forcedScoringAnnouncementUsesTableLanguage(SupportedLanguage language, DiscordLocale locale) {
        Game game = new Game();
        game.setName("pbd4242");
        game.setLanguage(language.tag());
        var event = mock(ButtonInteractionEvent.class);
        var channel = mock(MessageChannelUnion.class);
        when(event.getMessageChannel()).thenReturn(channel);
        when(event.getUserLocale()).thenReturn(locale);
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class)) {
            StatusPhaseButtonHandler.forceACertainScoringOrder(event, game);
            messages.verify(
                    () -> MessageHelper.sendMessageToChannel(eq(channel), any(Msg.class), eq(language), eq(game)));
        }
    }
}
