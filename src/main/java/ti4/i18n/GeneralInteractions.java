package ti4.i18n;

import java.util.Set;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.interactions.commands.CommandInteractionPayload;
import net.dv8tion.jda.api.interactions.components.ComponentInteraction;
import org.apache.commons.lang3.StringUtils;

@UtilityClass
public class GeneralInteractions {

    private static final Set<String> GENERAL_COMMAND_GROUPS =
            Set.of("async", "find", "help", "lazax", "rules", "search", "search2", "statistics", "statistics2", "user");

    private static final Set<String> GAME_COMMANDS_IN_GENERAL_GROUPS =
            Set.of("search for_game", "user fog_view", "user offer_afktime_options");

    private static final Set<String> GENERAL_COMMANDS_IN_GAME_GROUPS = Set.of(
            "fow ended_stats",
            "franken2 show_faction_draftables",
            "frankendraz help",
            "map preview_map_template",
            "special2 winning_path_counts",
            "special2 winning_path_games",
            "tigl change_nickname",
            "tigl games",
            "tigl user_ranks");

    private static final Set<String> GENERAL_BUTTON_PREFIXES =
            Set.of("searchMyGames", "playerPref_personalPingInterval", "UserSetPersonalPingIntervalTo");

    public static boolean isGeneral(@Nullable GenericInteractionCreateEvent event) {
        return switch (event) {
            case CommandInteractionPayload command -> isGeneralCommand(command.getFullCommandName());
            case ComponentInteraction component -> isGeneralComponent(component.getComponentId());
            case null, default -> false;
        };
    }

    public static boolean isGeneralCommand(@Nullable String fullCommandName) {
        if (fullCommandName == null || GAME_COMMANDS_IN_GENERAL_GROUPS.contains(fullCommandName)) return false;
        return GENERAL_COMMANDS_IN_GAME_GROUPS.contains(fullCommandName)
                || GENERAL_COMMAND_GROUPS.contains(StringUtils.substringBefore(fullCommandName, " "));
    }

    private static boolean isGeneralComponent(@Nullable String componentId) {
        return componentId != null && GENERAL_BUTTON_PREFIXES.stream().anyMatch(componentId::startsWith);
    }
}
