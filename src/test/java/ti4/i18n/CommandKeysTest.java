package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.StringReader;
import java.util.Map;
import java.util.PropertyResourceBundle;
import java.util.SortedMap;
import java.util.TreeMap;
import net.dv8tion.jda.api.interactions.commands.Command;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandGroupData;
import org.junit.jupiter.api.Test;

class CommandKeysTest {

    private static CommandData sample() {
        return Commands.slash("game", "Game commands")
                .addSubcommands(new SubcommandData("setup", "Set up a game")
                        .addOptions(new OptionData(OptionType.STRING, "faction", "Faction to play")
                                .addChoice("Big Choice", "value_one")
                                .addChoice("small", "value_two")))
                .addSubcommandGroups(new SubcommandGroupData("map", "Map commands")
                        .addSubcommands(new SubcommandData("show", "Show the map")));
    }

    @Test
    void followsJdasKeySchemeForNamesAndDescriptions() {
        SortedMap<String, String> entries = CommandKeys.localizableEntries(sample());

        assertThat(entries)
                .containsEntry("game.name", "game")
                .containsEntry("game.setup.name", "setup")
                .containsEntry("game.setup.options.faction.name", "faction")
                .containsEntry("game.map.name", "map")
                .containsEntry("game.map.show.name", "show")
                .hasSize(12);
        assertThat(entries)
                .containsAllEntriesOf(new TreeMap<>(Map.of(
                        "game.description", "Game commands",
                        "game.setup.description", "Set up a game",
                        "game.setup.options.faction.description", "Faction to play",
                        "game.setup.options.faction.choices.big_choice.name", "Big Choice",
                        "game.setup.options.faction.choices.small.name", "small",
                        "game.map.description", "Map commands",
                        "game.map.show.description", "Show the map")));
    }

    @Test
    void everyEmittedKeyIsOneJdaRequests() {
        assertThat(CommandKeys.keysJdaRequests(sample()))
                .containsAll(CommandKeys.localizableEntries(sample()).keySet())
                .contains("game.name", "game.setup.options.faction.name");
    }

    @Test
    void contextCommandsContributeNothing() {
        assertThat(CommandKeys.localizableEntries(Commands.context(Command.Type.MESSAGE, "Delete Message")))
                .isEmpty();
    }

    @Test
    void choicesDifferingOnlyInCaseFail() {
        // Both choices map to the key ...choices.yes.name but carry different English text.
        CommandData data = Commands.slash("vote", "Vote")
                .addOptions(new OptionData(OptionType.STRING, "answer", "Answer")
                        .addChoice("Yes", "a")
                        .addChoice("YES", "b"));

        assertThatThrownBy(() -> CommandKeys.localizableEntries(data))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("vote.options.answer.choices.yes.name");
    }

    @Test
    void renderedTextRoundTripsThroughPropertyResourceBundle() throws IOException {
        SortedMap<String, String> entries = new TreeMap<>(Map.of(
                "a.description", " leading space and trailing ",
                "b key:with=odd#chars!.description", "back\\slash",
                "c.description", "line one\nline two",
                "d.description", "Ünïcödé — stays as is",
                "e.description", "= # ! : inside a value"));

        String text = CommandKeys.render(entries);

        assertThat(text)
                .startsWith(CommandKeys.HEADER + "\n")
                .doesNotContain("\r")
                .doesNotContain("\\u");
        PropertyResourceBundle loaded = new PropertyResourceBundle(new StringReader(text));
        SortedMap<String, String> roundTripped = new TreeMap<>();
        loaded.keySet().forEach(key -> roundTripped.put(key, loaded.getString(key)));
        assertThat(roundTripped).isEqualTo(entries);
    }
}
