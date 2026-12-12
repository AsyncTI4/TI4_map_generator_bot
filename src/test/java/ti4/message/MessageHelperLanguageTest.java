package ti4.message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

class MessageHelperLanguageTest extends BaseTi4Test {

    @Test
    void publicFallbackAndPrivateReplyBothFollowTheGame() {
        Game game = new Game();
        var slash = mock(SlashCommandInteractionEvent.class);
        var button = mock(ButtonInteractionEvent.class);
        when(slash.getUserLocale()).thenReturn(DiscordLocale.RUSSIAN);
        when(button.getUserLocale()).thenReturn(DiscordLocale.RUSSIAN);
        assertThat(MessageHelper.ephemeralLanguage(slash, game)).isEqualTo(SupportedLanguage.EN);
        assertThat(MessageHelper.ephemeralLanguage(button, game)).isEqualTo(SupportedLanguage.EN);
        game.setLanguage("ru");
        when(button.getUserLocale()).thenReturn(DiscordLocale.ENGLISH_US);
        assertThat(MessageHelper.ephemeralLanguage(slash, game)).isEqualTo(SupportedLanguage.RU);
        assertThat(MessageHelper.ephemeralLanguage(button, game)).isEqualTo(SupportedLanguage.RU);
    }
}
