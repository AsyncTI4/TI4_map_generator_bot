package ti4.discord.interactions.commands;

import static org.mockito.Answers.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import java.util.List;
import org.mockito.MockedStatic;
import ti4.contest.replay.core.CombatContestSettings;
import ti4.discord.interactions.context.ContextCommand;
import ti4.discord.interactions.context.ContextCommandManager;
import ti4.spring.context.SpringContext;

/**
 * Builds the bot's slash-command and context-command trees without a Spring application context, once per JVM.
 *
 * <p>Building the slash-command list instantiates every command, and CombatCommand asks Spring whether replay
 * debugging is on. That lookup is stubbed to the production answer (off) while the tree is built.
 */
public final class CommandTreeFixture {

    private static List<ParentCommand> slashCommands;
    private static List<ContextCommand> contextCommands;

    private CommandTreeFixture() {}

    public static synchronized List<ParentCommand> slashCommands() {
        if (slashCommands == null) {
            buildWithoutSpring();
        }
        return slashCommands;
    }

    public static synchronized List<ContextCommand> contextCommands() {
        if (contextCommands == null) {
            buildWithoutSpring();
        }
        return contextCommands;
    }

    private static void buildWithoutSpring() {
        CombatContestSettings settings = mock(CombatContestSettings.class, RETURNS_DEEP_STUBS);
        try (MockedStatic<SpringContext> spring = mockStatic(SpringContext.class)) {
            spring.when(() -> SpringContext.getBean(CombatContestSettings.class))
                    .thenReturn(settings);
            slashCommands = List.copyOf(SlashCommandManager.getCommands());
            contextCommands = List.copyOf(ContextCommandManager.getCommands());
        }
    }
}
