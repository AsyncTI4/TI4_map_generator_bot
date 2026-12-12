package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.ManagedGame;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;
import ti4.testUtils.BaseTi4Test;

class LangTest extends BaseTi4Test {

    private static final String GAME_NAME = "pbd4242";
    private static final String GUILD_ID = "900000000000000001";
    private static final String USER_ID = "200000000000000002";

    private static Game game(String language) {
        Game game = new Game();
        game.setName(GAME_NAME);
        game.setGuildID(GUILD_ID);
        game.setLanguage(language);
        return game;
    }

    @Test
    void nullGameIsEnglish() {
        assertThat(Lang.of((Game) null)).isEqualTo(SupportedLanguage.EN);
        assertThat(Lang.of((ManagedGame) null)).isEqualTo(SupportedLanguage.EN);
        assertThat(Lang.of((Player) null)).isEqualTo(SupportedLanguage.EN);
    }

    @Test
    void defaultGameIsEnglish() {
        assertThat(Lang.of(game("en"))).isEqualTo(SupportedLanguage.EN);
    }

    @Test
    void usesTheStoredLanguageTag() {
        assertThat(Lang.of(game("ru"))).isEqualTo(SupportedLanguage.RU);
    }

    @Test
    void unknownTagFallsBackToEnglish() {
        assertThat(Lang.of(game("xx"))).isEqualTo(SupportedLanguage.EN);
    }

    @Test
    void gameWithAnAiSeatStaysEnglish() {
        Game game = game("ru");
        game.addPlayer("7100000123456789", "AI seat");

        assertThat(Lang.of(game)).isEqualTo(SupportedLanguage.EN);
    }

    @Test
    void ordinaryDiscordIdDoesNotCountAsAnAiSeat() {
        Game game = game("ru");
        // 18-digit snowflake that happens to share the AI prefix; only 16-digit ids are AI seats.
        game.addPlayer("710000012345678901", "Human");

        assertThat(Lang.of(game)).isEqualTo(SupportedLanguage.RU);
    }

    @Test
    void managedGameFollowsTheSameRules() {
        ManagedGame managed = mock(ManagedGame.class);
        when(managed.getLanguageTag()).thenReturn("ru");
        when(managed.getPlayerIds()).thenReturn(List.of(USER_ID));

        assertThat(Lang.of(managed)).isEqualTo(SupportedLanguage.RU);

        when(managed.getPlayerIds()).thenReturn(List.of(USER_ID, "7100000123456789"));
        assertThat(Lang.of(managed)).isEqualTo(SupportedLanguage.EN);
    }

    private static MockedStatic<UserSettingsManager> userPreference(String language) {
        UserSettings settings = mock(UserSettings.class);
        when(settings.getLanguage()).thenReturn(language);
        MockedStatic<UserSettingsManager> manager = mockStatic(UserSettingsManager.class);
        manager.when(() -> UserSettingsManager.get(anyString())).thenReturn(settings);
        return manager;
    }

    @Test
    void playerPreferenceOverridesGameLanguage() {
        Game game = game("en");
        Player player = game.addPlayer(USER_ID, "Player");

        try (MockedStatic<UserSettingsManager> ignored = userPreference("ru")) {
            assertThat(Lang.of(player)).isEqualTo(SupportedLanguage.RU);
        }
    }

    @Test
    void playerWithoutPreferenceUsesTheGameLanguage() {
        Game game = game("ru");
        Player player = game.addPlayer(USER_ID, "Player");

        try (MockedStatic<UserSettingsManager> ignored = userPreference(null)) {
            assertThat(Lang.of(player)).isEqualTo(SupportedLanguage.RU);
        }
    }

    @Test
    void playerInAnAiGameStaysEnglishWithoutLookingUpSettings() {
        Game game = game("ru");
        Player player = game.addPlayer(USER_ID, "Player");
        game.addPlayer("7100000123456789", "AI seat");

        try (MockedStatic<UserSettingsManager> manager = userPreference("ru")) {
            assertThat(Lang.of(player)).isEqualTo(SupportedLanguage.EN);
            manager.verifyNoInteractions();
        }
    }

    private static GenericInteractionCreateEvent event(DiscordLocale locale) {
        GenericInteractionCreateEvent event = mock(GenericInteractionCreateEvent.class);
        User user = mock(User.class);
        when(user.getId()).thenReturn(USER_ID);
        when(event.getUser()).thenReturn(user);
        when(event.getUserLocale()).thenReturn(locale);
        return event;
    }

    @Test
    void eventPrefersUserPreferenceThenDiscordLocaleThenGame() {
        Game game = game("ru");

        try (MockedStatic<UserSettingsManager> ignored = userPreference("en")) {
            assertThat(Lang.of(event(DiscordLocale.RUSSIAN), game)).isEqualTo(SupportedLanguage.EN);
        }
        try (MockedStatic<UserSettingsManager> ignored = userPreference(null)) {
            Game englishGame = game("en");
            assertThat(Lang.of(event(DiscordLocale.RUSSIAN), englishGame)).isEqualTo(SupportedLanguage.RU);
            assertThat(Lang.of(event(DiscordLocale.GERMAN), game)).isEqualTo(SupportedLanguage.RU);
            assertThat(Lang.of(event(DiscordLocale.ENGLISH_US), game)).isEqualTo(SupportedLanguage.EN);
        }
    }

    @Test
    void eventWithoutAGameUsesDiscordLocale() {

        try (MockedStatic<UserSettingsManager> ignored = userPreference(null)) {
            assertThat(Lang.of(event(DiscordLocale.RUSSIAN), null)).isEqualTo(SupportedLanguage.RU);
            assertThat(Lang.of(event(DiscordLocale.GERMAN), null)).isEqualTo(SupportedLanguage.EN);
        }
    }

    @Test
    void pseudoNeverComesFromAUserPreference() {
        Game game = game("en");
        Player player = game.addPlayer(USER_ID, "Player");

        try (MockedStatic<UserSettingsManager> ignored = userPreference("en-XA")) {
            assertThat(Lang.of(player)).isEqualTo(SupportedLanguage.EN);
            assertThat(Lang.of(event(DiscordLocale.ENGLISH_US), game)).isEqualTo(SupportedLanguage.EN);
        }
    }

    @Test
    void correctChannelUsesTheGameLanguageInANormalGame() {
        Game game = game("ru");
        Player player = game.addPlayer(USER_ID, "Player");

        // The shared actions channel is read by everyone, so the player preference does not apply.
        try (MockedStatic<UserSettingsManager> manager = userPreference("en")) {
            assertThat(Lang.forCorrectChannel(player)).isEqualTo(SupportedLanguage.RU);
            manager.verifyNoInteractions();
        }
    }

    @Test
    void correctChannelUsesThePlayerLanguageInFog() {
        Game game = game("en");
        game.setFowMode(true);
        Player player = game.addPlayer(USER_ID, "Player");

        // In Fog of War the correct channel is the player's private channel, read by that player only.
        try (MockedStatic<UserSettingsManager> ignored = userPreference("ru")) {
            assertThat(Lang.forCorrectChannel(player)).isEqualTo(SupportedLanguage.RU);
        }
        try (MockedStatic<UserSettingsManager> ignored = userPreference(null)) {
            assertThat(Lang.forCorrectChannel(player)).isEqualTo(SupportedLanguage.EN);
        }
    }

    @Test
    void correctChannelNeverReturnsPseudoFromAPreference() {
        Game game = game("en");
        game.setFowMode(true);
        Player player = game.addPlayer(USER_ID, "Player");

        try (MockedStatic<UserSettingsManager> ignored = userPreference("en-XA")) {
            assertThat(Lang.forCorrectChannel(player)).isEqualTo(SupportedLanguage.EN);
        }
    }
}
