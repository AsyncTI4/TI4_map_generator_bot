package ti4.discord.interactions.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.service.game.GameNameService;
import ti4.testUtils.BaseTi4Test;

class GeneralInteractionsTest extends BaseTi4Test {

    @BeforeAll
    static void buildCommandTree() {
        CommandTreeFixture.slashCommands();
    }

    @Test
    void commandsThatLoadAGameKeepTheLanguageOfTheChannel() {
        assertThat(languageOf("search for_game", DiscordLocale.RUSSIAN)).isEqualTo(SupportedLanguage.EN);
        assertThat(languageOf("search my_games", DiscordLocale.RUSSIAN)).isEqualTo(SupportedLanguage.RU);
        assertThat(languageOf("admin channel_export info", DiscordLocale.RUSSIAN))
                .isEqualTo(SupportedLanguage.RU);
        assertThat(languageOf("find", DiscordLocale.RUSSIAN)).isEqualTo(SupportedLanguage.RU);
    }

    @Test
    void commandWithoutAGameFollowsTheDiscordClient() {
        assertThat(languageOf("help documentation", DiscordLocale.ENGLISH_US)).isEqualTo(SupportedLanguage.EN);
        assertThat(languageOf("help documentation", DiscordLocale.RUSSIAN)).isEqualTo(SupportedLanguage.RU);
    }

    // The channel belongs to an English game.
    private static SupportedLanguage languageOf(String command, DiscordLocale client) {
        MessageChannelUnion channel = mock(MessageChannelUnion.class);
        when(channel.getName()).thenReturn("pbd1-actions");
        ManagedGame game = mock(ManagedGame.class);
        when(game.getLanguageTag()).thenReturn("en");
        SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class);
        when(event.getChannel()).thenReturn(channel);
        when(event.getFullCommandName()).thenReturn(command);
        when(event.getUserLocale()).thenReturn(client);
        try (var games = mockStatic(GameManager.class);
                var names = mockStatic(GameNameService.class)) {
            names.when(() -> GameNameService.getGameNameFromChannel(channel)).thenReturn("pbd1");
            games.when(() -> GameManager.getManagedGame("pbd1")).thenReturn(game);
            return Lang.of(event, null);
        }
    }
}
