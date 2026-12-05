package ti4.discord.interactions.context;

import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.events.interaction.command.MessageContextInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.logging.BotLogger;
import ti4.service.message.MessageDeletionService;
import ti4.spring.service.messagecache.SavedBotMessagesService;

class DeleteMessage extends MessageCommand {

    DeleteMessage() {
        super("Delete Message", Permission.PIN_MESSAGES);
    }

    @Override
    public void execute(MessageContextInteractionEvent event) {
        Message target = event.getTarget();
        SavedBotMessagesService savedBotMessages = SavedBotMessagesService.getBean();
        boolean important = savedBotMessages.isImportantMessage(target);
        // Preemptively remove this message from the saved message cache
        savedBotMessages.remove(target.getIdLong());
        target.delete().queue(Consumers.nop(), BotLogger::catchRestError);
        if (important) {
            MessageDeletionService.handleContextMenuDelete(event);
        }
    }

    @Override
    public void postExecute(MessageContextInteractionEvent event) {
        event.getHook().deleteOriginal().queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
