package ti4.spring.service.messagecache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.User;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import ti4.game.persistence.DatabasePersistenceGate;

/**
 * The private-command and command-string notices are marked important by message id when the bot sends them, so their
 * (soon translated) text no longer decides anything. Only the "```sus" code-fence marker of the slash command log is
 * still matched, because it is a fixed, language-neutral marker.
 */
class SavedBotMessagesServiceTest {

    private static final long ID = 42L;

    private final BotDiscordMessageEntityRepository repository = mock(BotDiscordMessageEntityRepository.class);
    private final SavedBotMessagesService service = new SavedBotMessagesService(repository);

    private static Message message(boolean bot, boolean ephemeral, Duration age, String content) {
        Message message = mock(Message.class);
        User author = mock(User.class);
        when(author.isBot()).thenReturn(bot);
        when(message.getAuthor()).thenReturn(author);
        when(message.isEphemeral()).thenReturn(ephemeral);
        when(message.getIdLong()).thenReturn(ID);
        when(message.getContentRaw()).thenReturn(content);
        when(message.getTimeCreated())
                .thenReturn(OffsetDateTime.now(ZoneOffset.UTC).minus(age));
        return message;
    }

    private static Message recentBotMessage(String content) {
        return message(true, false, Duration.ofMinutes(5), content);
    }

    @Test
    void cachedRecentBotMessageIsImportantWhateverItsText() {
        when(repository.existsById(ID)).thenReturn(true);

        assertThat(service.isImportantMessage(recentBotMessage("anything at all")))
                .isTrue();
    }

    @Test
    void uncachedMessageWithoutMarkerIsNotImportantEvenWithTheOldNoticeText() {
        when(repository.existsById(ID)).thenReturn(false);

        assertThat(service.isImportantMessage(recentBotMessage("Bob privately used the command: `player cc`")))
                .isFalse();
        assertThat(service.isImportantMessage(recentBotMessage("**A command string message was deleted.")))
                .isFalse();
    }

    @Test
    void susMarkerIsImportantWithoutTheRepository() {
        when(repository.existsById(anyLong())).thenReturn(false);

        assertThat(service.isImportantMessage(recentBotMessage("```sus\nBob /player stats```")))
                .isTrue();
        assertThat(service.isImportantMessage(recentBotMessage("```notSus\nBob /player stats```")))
                .isFalse();
    }

    @Test
    void nonBotEphemeralOrExpiredMessagesAreNeverImportant() {
        when(repository.existsById(anyLong())).thenReturn(true);

        assertThat(service.isImportantMessage(null)).isFalse();
        assertThat(service.isImportantMessage(message(false, false, Duration.ofMinutes(5), "```sus")))
                .isFalse();
        assertThat(service.isImportantMessage(message(true, true, Duration.ofMinutes(5), "```sus")))
                .isFalse();
        assertThat(service.isImportantMessage(message(true, false, Duration.ofHours(13), "```sus")))
                .isFalse();
    }

    @Test
    void repositoryIsNotAskedWhileTheDatabaseIsPaused() {
        try (MockedStatic<DatabasePersistenceGate> gate = mockStatic(DatabasePersistenceGate.class)) {
            gate.when(DatabasePersistenceGate::isDisabled).thenReturn(true);

            assertThat(service.isImportantMessage(recentBotMessage("notice"))).isFalse();
            assertThat(service.isImportantMessage(recentBotMessage("```sus"))).isTrue();
            verify(repository, never()).existsById(anyLong());
        }
    }

    @Test
    void cacheFromTheListenerStoresOnlyTheSusMarker() {
        service.cache(recentBotMessage("Bob privately used the command: `player cc`"));
        verify(repository, never()).save(any());

        service.cache(recentBotMessage("```sus\nBob /player stats```"));
        ArgumentCaptor<BotDiscordMessageEntity> saved = ArgumentCaptor.forClass(BotDiscordMessageEntity.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getMessageId()).isEqualTo(ID);
        assertThat(saved.getValue().getContent()).isEqualTo("```sus\nBob /player stats```");
    }

    @Test
    void cacheImportantStoresAnyRecentBotMessage() {
        service.cacheImportant(recentBotMessage("any notice text"));

        ArgumentCaptor<BotDiscordMessageEntity> saved = ArgumentCaptor.forClass(BotDiscordMessageEntity.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getContent()).isEqualTo("any notice text");
    }

    @Test
    void cacheImportantSkipsUserExpiredAndPausedMessages() {
        service.cacheImportant(message(false, false, Duration.ofMinutes(5), "notice"));
        service.cacheImportant(message(true, false, Duration.ofHours(13), "notice"));
        try (MockedStatic<DatabasePersistenceGate> gate = mockStatic(DatabasePersistenceGate.class)) {
            gate.when(DatabasePersistenceGate::isDisabled).thenReturn(true);
            service.cacheImportant(recentBotMessage("notice"));
        }

        verify(repository, never()).save(any());
    }
}
