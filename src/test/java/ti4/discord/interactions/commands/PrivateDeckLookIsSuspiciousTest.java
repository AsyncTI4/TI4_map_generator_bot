package ti4.discord.interactions.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Looking at hidden cards or draft picks from a private thread must be announced to the table, which only suspicious commands are. */
class PrivateDeckLookIsSuspiciousTest {

    @ParameterizedTest
    @ValueSource(strings = {"relic", "explore"})
    void lookAtTopIsSuspicious(String commandName) {
        ParentCommand command = CommandTreeFixture.slashCommands().stream()
                .filter(parent -> commandName.equals(parent.getName()))
                .findFirst()
                .orElseThrow();
        Subcommand lookAtTop = command.getSubcommands().get("look_at_top");

        assertThat(lookAtTop).isNotNull();
        assertThat(lookAtTop.isSuspicious(mock(SlashCommandInteractionEvent.class)))
                .isTrue();
    }

    @Test
    void draftDebugIsSuspicious() {
        ParentCommand draft = CommandTreeFixture.slashCommands().stream()
                .filter(parent -> "draft".equals(parent.getName()))
                .findFirst()
                .orElseThrow();
        Subcommand debug =
                draft.getSubcommandGroups().get("manage").getGroupSubcommands().get("debug");

        assertThat(debug).isNotNull();
        assertThat(debug.isSuspicious(mock(SlashCommandInteractionEvent.class))).isTrue();
    }
}
