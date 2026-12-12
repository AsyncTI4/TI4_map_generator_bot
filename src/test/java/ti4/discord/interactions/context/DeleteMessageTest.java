package ti4.discord.interactions.context;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.events.interaction.command.MessageContextInteractionEvent;
import net.dv8tion.jda.api.requests.restaction.AuditableRestAction;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.MockedStatic;
import ti4.service.message.MessageDeletionService;
import ti4.spring.service.messagecache.SavedBotMessagesService;

/**
 * Importance is now partly "is this id in the message cache", and execute() removes the id from that cache. The check
 * must therefore run before the removal, or a deleted notice would never reach #deletion-log.
 */
class DeleteMessageTest {

    private final SavedBotMessagesService savedBotMessages = mock(SavedBotMessagesService.class);
    private final MessageContextInteractionEvent event = mock(MessageContextInteractionEvent.class);
    private final Message target = mock(Message.class);

    @SuppressWarnings("unchecked")
    private void stubTarget() {
        when(event.getTarget()).thenReturn(target);
        when(target.getIdLong()).thenReturn(7L);
        when(target.delete()).thenReturn(mock(AuditableRestAction.class));
    }

    @Test
    void importanceIsDecidedBeforeTheCacheRowIsRemoved() {
        stubTarget();
        when(savedBotMessages.isImportantMessage(target)).thenReturn(true);

        try (MockedStatic<SavedBotMessagesService> bean = mockStatic(SavedBotMessagesService.class);
                MockedStatic<MessageDeletionService> deletion = mockStatic(MessageDeletionService.class)) {
            bean.when(SavedBotMessagesService::getBean).thenReturn(savedBotMessages);

            new DeleteMessage().execute(event);

            InOrder order = inOrder(savedBotMessages, target);
            order.verify(savedBotMessages).isImportantMessage(target);
            order.verify(savedBotMessages).remove(7L);
            order.verify(target).delete();
            deletion.verify(() -> MessageDeletionService.handleContextMenuDelete(event));
        }
    }

    @Test
    void unimportantMessageIsDeletedWithoutALog() {
        stubTarget();
        when(savedBotMessages.isImportantMessage(target)).thenReturn(false);

        try (MockedStatic<SavedBotMessagesService> bean = mockStatic(SavedBotMessagesService.class);
                MockedStatic<MessageDeletionService> deletion = mockStatic(MessageDeletionService.class)) {
            bean.when(SavedBotMessagesService::getBean).thenReturn(savedBotMessages);

            new DeleteMessage().execute(event);

            InOrder order = inOrder(savedBotMessages, target);
            order.verify(savedBotMessages).remove(7L);
            order.verify(target).delete();
            deletion.verify(() -> MessageDeletionService.handleContextMenuDelete(any()), never());
        }
    }
}
