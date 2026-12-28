package ti4.service.event;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import ti4.service.game.GameThreadNames;

@UtilityClass
public class EventAuditService {

    public static String getReason(GenericInteractionCreateEvent event) {
        if (event == null) {
            return null;
        }
        String username = event.getUser().getName();
        return switch (event) {
            case SlashCommandInteractionEvent slash -> username + " used: " + slash.getCommandString();
            case ButtonInteractionEvent button -> {
                boolean thread = button.getMessageChannel() instanceof ThreadChannel;
                boolean cardThread = thread
                        && GameThreadNames.isCardsInfo(
                                button.getMessageChannel().getName());
                boolean draftThread = thread
                        && GameThreadNames.isDraftBag(button.getMessageChannel().getName());
                if (cardThread
                        || draftThread
                        || button.getButton().getCustomId().contains("anonDeclare")
                        || button.getButton().getCustomId().contains("requestAllFollow")) {
                    yield "someone pressed button: [CLASSIFIED]";
                }
                yield username + " pressed button: " + button.getButton().getLabel() + " ("
                        + button.getButton().getCustomId() + ")";
            }
            case StringSelectInteractionEvent selectMenu ->
                username + " used string selection: " + selectMenu.getComponentId();
            case ModalInteractionEvent modal -> username + " used modal: " + modal.getModalId();
            default -> "Last Command Unknown";
        };
    }
}
