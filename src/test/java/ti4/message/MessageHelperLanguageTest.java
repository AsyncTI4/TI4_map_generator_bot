package ti4.message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.i18n.LanguageAllowlist;
import ti4.i18n.SupportedLanguage;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;
import ti4.testUtils.BaseTi4Test;

class MessageHelperLanguageTest extends BaseTi4Test {

    private static final String GAME_NAME = "pbd4243";
    private static final String GUILD_ID = "900000000000000001";
    private static final String USER_ID = "200000000000000002";

    private LanguageAllowlist allowlist;

    @BeforeEach
    void enableLanguagesForTheGame() {
        allowlist = LanguageAllowlist.capture();
        allowlist.set(GAME_NAME);
    }

    @AfterEach
    void restoreSettings() {
        allowlist.restore();
    }

    @Test
    void shouldRenderAPublicFallbackInTheGameLanguage() {
        // A slash command is not a component event, so the "ephemeral" send falls back to a public
        // post in the game channel. That shared surface must use the game's language, not the presser's.
        GenericInteractionCreateEvent event = withRussianPresser(mock(SlashCommandInteractionEvent.class));

        try (MockedStatic<UserSettingsManager> ignored = userPreference("ru")) {
            assertThat(MessageHelper.ephemeralLanguage(event, englishGame())).isEqualTo(SupportedLanguage.EN);
        }
    }

    @Test
    void shouldRenderATrueEphemeralInThePressersLanguage() {
        GenericInteractionCreateEvent event = withRussianPresser(mock(ButtonInteractionEvent.class));

        try (MockedStatic<UserSettingsManager> ignored = userPreference("ru")) {
            assertThat(MessageHelper.ephemeralLanguage(event, englishGame())).isEqualTo(SupportedLanguage.RU);
        }
    }

    @Test
    void shouldStayEnglishWhileLanguagesAreDark() {
        allowlist.clear();
        GenericInteractionCreateEvent event = withRussianPresser(mock(ButtonInteractionEvent.class));

        try (MockedStatic<UserSettingsManager> ignored = userPreference("ru")) {
            assertThat(MessageHelper.ephemeralLanguage(event, englishGame())).isEqualTo(SupportedLanguage.EN);
        }
    }

    private static Game englishGame() {
        Game game = new Game();
        game.setName(GAME_NAME);
        game.setGuildID(GUILD_ID);
        game.setLanguage("en");
        return game;
    }

    private static <T extends GenericInteractionCreateEvent> T withRussianPresser(T event) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(USER_ID);
        when(event.getUser()).thenReturn(user);
        when(event.getUserLocale()).thenReturn(DiscordLocale.RUSSIAN);
        Guild guild = mock(Guild.class);
        when(guild.getId()).thenReturn(GUILD_ID);
        when(event.getGuild()).thenReturn(guild);
        return event;
    }

    private static MockedStatic<UserSettingsManager> userPreference(String language) {
        UserSettings settings = mock(UserSettings.class);
        when(settings.getLanguage()).thenReturn(language);
        MockedStatic<UserSettingsManager> manager = mockStatic(UserSettingsManager.class);
        manager.when(() -> UserSettingsManager.get(anyString())).thenReturn(settings);
        return manager;
    }
}
