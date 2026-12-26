package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.service.game.GameNameService;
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

    @Test
    void gameLanguageAppliesToEveryPlayerAndInteractionWithoutSettingsLookups() {
        GenericInteractionCreateEvent event = mock(GenericInteractionCreateEvent.class);
        when(event.getUserLocale()).thenReturn(DiscordLocale.RUSSIAN);
        Game game = game("en");
        Player player = game.addPlayer(USER_ID, "Human");
        try (var settings = mockStatic(UserSettingsManager.class)) {
            assertThat(Lang.of(event, game)).isEqualTo(SupportedLanguage.EN);
            assertThat(Lang.of(player)).isEqualTo(SupportedLanguage.EN);
            assertThat(Lang.of(player)).isEqualTo(SupportedLanguage.EN);
            game.setLanguage("ru");
            game.setFowMode(true);
            when(event.getUserLocale()).thenReturn(DiscordLocale.ENGLISH_US);
            assertThat(Lang.of(event, game)).isEqualTo(SupportedLanguage.RU);
            assertThat(Lang.of(player)).isEqualTo(SupportedLanguage.RU);
            assertThat(Lang.of(player)).isEqualTo(SupportedLanguage.RU);
            game.addPlayer("7100000123456789", "AI seat");
            assertThat(Lang.of(event, game)).isEqualTo(SupportedLanguage.EN);
            assertThat(Lang.of(player)).isEqualTo(SupportedLanguage.EN);
            game.removePlayer("7100000123456789");
            assertThat(Lang.of(event, game)).isEqualTo(SupportedLanguage.RU);
            assertThat(Lang.of(player)).isEqualTo(SupportedLanguage.RU);
            settings.verifyNoInteractions();
        }
    }

    @Test
    void channelGameTakesPrecedenceOverDiscordLocaleWithoutLoadingTheFullGame() {
        GenericInteractionCreateEvent event = mock(GenericInteractionCreateEvent.class);
        MessageChannelUnion channel = mock(MessageChannelUnion.class);
        when(channel.getName()).thenReturn(GAME_NAME + "-actions");
        when(event.getChannel()).thenReturn(channel);
        when(event.getUserLocale()).thenReturn(DiscordLocale.ENGLISH_US);
        ManagedGame managed = mock(ManagedGame.class);
        when(managed.getLanguageTag()).thenReturn("ru");
        when(managed.getPlayerIds()).thenReturn(List.of(USER_ID));
        try (var names = mockStatic(GameNameService.class);
                var games = mockStatic(GameManager.class)) {
            names.when(() -> GameNameService.getGameNameFromChannel(channel)).thenReturn(GAME_NAME);
            games.when(() -> GameManager.getManagedGame(GAME_NAME)).thenReturn(managed);
            assertThat(Lang.of(event, null)).isEqualTo(SupportedLanguage.RU);
            assertThat(Lang.forChannel(channel)).isEqualTo(SupportedLanguage.RU);
            org.mockito.Mockito.verify(managed, org.mockito.Mockito.never()).getGame();
        }
    }

    @Test
    void outsideGamesUsesDiscordLocaleWithEnglishFallback() {
        GenericInteractionCreateEvent event = mock(GenericInteractionCreateEvent.class);
        when(event.getUserLocale()).thenReturn(DiscordLocale.RUSSIAN, DiscordLocale.GERMAN);
        assertThat(Lang.of(event, null)).isEqualTo(SupportedLanguage.RU);
        assertThat(Lang.of(event, null)).isEqualTo(SupportedLanguage.EN);
    }
}
