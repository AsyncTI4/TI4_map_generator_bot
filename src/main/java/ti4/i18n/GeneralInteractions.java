package ti4.i18n;

import java.util.Set;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.interactions.commands.CommandInteractionPayload;
import net.dv8tion.jda.api.interactions.components.ComponentInteraction;
import ti4.discord.interactions.commands.SlashCommandManager;

@UtilityClass
public class GeneralInteractions {

    private static final Set<String> GENERAL_BUTTON_PREFIXES =
            Set.of("searchMyGames", "playerPref_personalPingInterval", "UserSetPersonalPingIntervalTo");

    public static boolean isGeneral(@Nullable GenericInteractionCreateEvent event) {
        return switch (event) {
            case CommandInteractionPayload command -> isGeneralCommand(command.getFullCommandName());
            case ComponentInteraction component -> isGeneralComponent(component.getComponentId());
            case null, default -> false;
        };
    }

    private static boolean isGeneralCommand(@Nullable String fullCommandName) {
        return fullCommandName != null && SlashCommandManager.isWithoutGame(fullCommandName);
    }

    private static boolean isGeneralComponent(@Nullable String componentId) {
        return componentId != null && GENERAL_BUTTON_PREFIXES.stream().anyMatch(componentId::startsWith);
    }
}
