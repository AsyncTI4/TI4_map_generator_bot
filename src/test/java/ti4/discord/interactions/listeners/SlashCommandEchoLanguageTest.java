package ti4.discord.interactions.listeners;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.discord.interactions.commands.CommandTreeFixture;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.service.game.GameNameService;

/**
 * Discord always sends the English command name, so the echo has to translate it to match the language of the answer:
 * the game's language, or the user's Discord client for commands that do not load a game.
 */
class SlashCommandEchoLanguageTest {

    @BeforeAll
    static void buildCommandTree() {
        CommandTreeFixture.slashCommands();
    }

    @Test
    void russianGamesShowTheRussianCommandName() {
        assertThat(echo("ru", "modify_units")).isEqualTo("```notSus\nKol2ja: /изменить_войска\n```");
    }

    @Test
    void subcommandsAndOptionNamesAreTranslatedAndTypedValuesAreKept() {
        assertThat(echo("ru", "player change_color", text("color", "lime"), text("faction_or_color", "red")))
                .isEqualTo("```notSus\nKol2ja: /игрок сменить_цвет цвет: lime фракция_или_цвет: red\n```");
    }

    @Test
    void anOptionNameTypedInsideAValueIsNotTranslated() {
        assertThat(echo("ru", "player change_color", text("color", "x faction_or_color: red")))
                .isEqualTo("```notSus\nKol2ja: /игрок сменить_цвет цвет: x faction_or_color: red\n```");
    }

    @Test
    void optionsWithoutATranslationKeepTheirName() {
        assertThat(echo("ru", "player change_color", text("not_an_option", "1")))
                .isEqualTo("```notSus\nKol2ja: /игрок сменить_цвет not_an_option: 1\n```");
    }

    @Test
    void englishGamesKeepTheEnglishLine() {
        assertThat(echo("en", "player change_color", text("color", "lime"), user("player", "pavel")))
                .isEqualTo("```notSus\nKol2ja used /player change_color color: lime player: @pavel\n```");
    }

    @Test
    void channelsWithoutAGameKeepTheEnglishLine() {
        assertThat(echo(null, "modify_units")).isEqualTo("```notSus\nKol2ja used /modify_units\n```");
    }

    @Test
    void commandsWithoutAGameFollowTheDiscordClientInARussianGame() {
        assertThat(echoFor(DiscordLocale.ENGLISH_US, "ru", "search action_cards", text("search", "ghost_ship")))
                .isEqualTo("```notSus\nKol2ja used /search action_cards search: ghost_ship\n```");
    }

    @Test
    void commandsWithoutAGameFollowTheDiscordClientInAnEnglishGame() {
        assertThat(echoFor(DiscordLocale.RUSSIAN, "en", "search action_cards", text("search", "ghost_ship")))
                .isEqualTo("```notSus\nKol2ja: /поиск карты_действий поиск: ghost_ship\n```");
    }

    @Test
    void commandsThatLoadAGameIgnoreTheDiscordClient() {
        assertThat(echoFor(DiscordLocale.ENGLISH_US, "ru", "modify_units"))
                .isEqualTo("```notSus\nKol2ja: /изменить_войска\n```");
    }

    @Test
    void theLogLineIsAlwaysEnglish() {
        SlashCommandInteractionEvent event = event("player change_color", text("color", "lime"));

        assertThat(SlashCommandEcho.inEnglish(event, "Kol2ja", true))
                .isEqualTo("```sus\nKol2ja used /player change_color color: lime\n```");
    }

    private static String echo(String gameLanguage, String fullCommandName, OptionMapping... options) {
        return echoFor(null, gameLanguage, fullCommandName, options);
    }

    private static String echoFor(
            DiscordLocale client, String gameLanguage, String fullCommandName, OptionMapping... options) {
        SlashCommandInteractionEvent event = event(fullCommandName, options);
        when(event.getUserLocale()).thenReturn(client);
        ManagedGame game = gameLanguage == null ? null : mock(ManagedGame.class);
        if (game != null) {
            when(game.getLanguageTag()).thenReturn(gameLanguage);
            when(game.getPlayerIds()).thenReturn(List.of());
        }
        try (MockedStatic<GameNameService> names = mockStatic(GameNameService.class);
                MockedStatic<GameManager> games = mockStatic(GameManager.class)) {
            names.when(() -> GameNameService.getGameName(event)).thenReturn("pbd1");
            games.when(() -> GameManager.getManagedGame("pbd1")).thenReturn(game);
            return SlashCommandEcho.inAnswerLanguage(event, "Kol2ja", false);
        }
    }

    private static SlashCommandInteractionEvent event(String fullCommandName, OptionMapping... options) {
        SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class);
        when(event.getFullCommandName()).thenReturn(fullCommandName);
        when(event.getOptions()).thenReturn(List.of(options));
        return event;
    }

    private static OptionMapping text(String name, String value) {
        OptionMapping option = option(name, OptionType.STRING);
        when(option.getAsString()).thenReturn(value);
        return option;
    }

    private static OptionMapping user(String name, String userName) {
        User user = mock(User.class);
        when(user.getName()).thenReturn(userName);
        OptionMapping option = option(name, OptionType.USER);
        when(option.getAsUser()).thenReturn(user);
        return option;
    }

    private static OptionMapping option(String name, OptionType type) {
        OptionMapping option = mock(OptionMapping.class);
        when(option.getName()).thenReturn(name);
        when(option.getType()).thenReturn(type);
        return option;
    }
}
