package ti4.discord.interactions.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;
import ti4.i18n.GeneralInteractions;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

class GeneralInteractionsTest extends BaseTi4Test {

    // Commands that load no game yet answer everyone in the channel: staff tools, posts meant for a group,
    // and commands that work on the game or thread of the channel. They keep the language of the channel.
    private static final Set<String> CHANNEL_LANGUAGE_GROUPS =
            Set.of("admin", "bothelper", "bothelper2", "button", "developer", "testbed", "tournament");
    private static final Set<String> CHANNEL_LANGUAGE_COMMANDS = Set.of(
            "custom set_thread_name",
            "fow create_fow_game_button",
            "game create_game_button",
            "game observer",
            "homebrew switch_to_legacy",
            "player cc",
            "tech button");

    @Test
    void everyCommandWithoutAGameIsCatalogued() {
        assertThat(commandNames().entrySet())
                .filteredOn(command -> !(command.getValue() instanceof GameStateContainer))
                .extracting(Map.Entry::getKey)
                .filteredOn(name -> !CHANNEL_LANGUAGE_COMMANDS.contains(name)
                        && !CHANNEL_LANGUAGE_GROUPS.contains(name.split(" ")[0]))
                .as("add each new command to GeneralInteractions, or here if it should follow the channel")
                .allMatch(GeneralInteractions::isGeneralCommand);
    }

    @Test
    void commandsOfAGameAreNeverGeneral() {
        assertThat(commandNames().entrySet())
                .filteredOn(command -> command.getValue() instanceof GameStateContainer)
                .extracting(Map.Entry::getKey)
                .noneMatch(GeneralInteractions::isGeneralCommand);
    }

    @Test
    void generalCommandInTheRussianHubFollowsTheDiscordClient() {
        assertThat(languageOf("help documentation", DiscordLocale.ENGLISH_US)).isEqualTo(SupportedLanguage.EN);
        assertThat(languageOf("help documentation", DiscordLocale.RUSSIAN)).isEqualTo(SupportedLanguage.RU);
    }

    private static SupportedLanguage languageOf(String command, DiscordLocale client) {
        SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class);
        when(event.getFullCommandName()).thenReturn(command);
        when(event.getUserLocale()).thenReturn(client);
        return Lang.of(event, null);
    }

    private static Map<String, Object> commandNames() {
        Map<String, Object> commands = new TreeMap<>();
        for (ParentCommand parent : CommandTreeFixture.slashCommands()) {
            String name = parent.getName();
            if (parent.getSubcommands().isEmpty()
                    && parent.getSubcommandGroups().isEmpty()) commands.put(name, parent);
            parent.getSubcommands().forEach((sub, command) -> commands.put(name + " " + sub, command));
            parent.getSubcommandGroups()
                    .values()
                    .forEach(group -> group.getGroupSubcommands()
                            .forEach(
                                    (sub, command) -> commands.put(name + " " + group.getName() + " " + sub, command)));
        }
        return commands;
    }
}
