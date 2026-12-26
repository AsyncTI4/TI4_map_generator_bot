package ti4.service.async;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.util.List;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Mentions;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.ForumChannel;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.unions.IThreadContainerUnion;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.discord.JdaService;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class LfgPingServiceTest extends BaseTi4Test {

    private final Role english = mock(Role.class);
    private final Role russian = mock(Role.class);

    private final Guild hub = mock(Guild.class);
    private final TextChannel englishPings = mock(TextChannel.class);
    private final TextChannel russianPings = mock(TextChannel.class);
    private Guild previousHub;
    private MockedStatic<MessageHelper> sent;
    private MockedStatic<BanCleanupService> bans;

    @BeforeEach
    void hubWithBothRoles() {
        previousHub = JdaService.guildPrimary;
        JdaService.guildPrimary = hub;
        when(russian.getAsMention()).thenReturn("<@&2>");
        when(hub.getRolesByName("LFG", true)).thenReturn(List.of(english));
        when(hub.getRolesByName("Ищу партию", true)).thenReturn(List.of(russian));
        when(hub.getTextChannelsByName("lfg-pings", true)).thenReturn(List.of(englishPings));
        when(hub.getTextChannelsByName("поиск-игроков", true)).thenReturn(List.of(russianPings));
        ForumChannel russianForum = mock(ForumChannel.class);
        when(russianForum.getId()).thenReturn("102");
        when(russianForum.getParentCategory()).thenReturn(mock(Category.class));
        when(hub.getForumChannelsByName("создание-игр", true)).thenReturn(List.of(russianForum));
        sent = mockStatic(MessageHelper.class);
        bans = mockStatic(BanCleanupService.class);
    }

    @AfterEach
    void restore() {
        bans.close();
        sent.close();
        JdaService.guildPrimary = previousHub;
    }

    @Test
    void eachSectionCopiesItsOwnRoleToItsOwnChannel() {
        assertThat(LfgPingService.handle(ping(english, thread("900"), false))).isTrue();
        sent.verify(() -> MessageHelper.sendMessageToChannel(eq(englishPings), contains("looking for more members")));

        assertThat(LfgPingService.handle(ping(russian, thread("102"), false))).isTrue();
        sent.verify(() -> MessageHelper.sendMessageToChannel(russianPings, "<@&2> https://jump"));
    }

    @Test
    void theOtherSectionsRoleIsNotCopied() {
        assertThat(LfgPingService.handle(ping(english, thread("102"), false))).isFalse();
        assertThat(LfgPingService.handle(ping(russian, thread("900"), false))).isFalse();

        sent.verifyNoInteractions();
    }

    @Test
    void newAccountsPingingEitherRoleWithAttachmentsOutsideAThreadAreBanned() {
        for (Role role : List.of(english, russian)) {
            MessageReceivedEvent spam = ping(role, mock(MessageChannelUnion.class), true);

            assertThat(LfgPingService.handle(spam)).isTrue();
            bans.verify(() -> BanCleanupService.banSpamAccount(spam, spam.getAuthor()));
        }
    }

    @Test
    void ordinaryPingsAreNeverBanned() {
        assertThat(LfgPingService.handle(ping(russian, mock(MessageChannelUnion.class), false)))
                .isFalse();
        LfgPingService.handle(ping(russian, thread("102"), true));
        LfgPingService.handle(ping(null, mock(MessageChannelUnion.class), true));

        bans.verify(() -> BanCleanupService.banSpamAccount(any(MessageReceivedEvent.class), any()), never());
    }

    private MessageReceivedEvent ping(Role role, MessageChannelUnion channel, boolean attachment) {
        User author = mock(User.class);
        when(author.getId()).thenReturn("nobody-with-a-game");
        Message message = mock(Message.class);
        when(message.getGuild()).thenReturn(hub);
        when(message.getAuthor()).thenReturn(author);
        when(message.getChannel()).thenReturn(channel);
        Mentions mentions = mock(Mentions.class);
        when(mentions.getRoles()).thenReturn(role == null ? List.of() : List.of(role));
        when(message.getMentions()).thenReturn(mentions);
        when(message.getJumpUrl()).thenReturn("https://jump");
        List<Message.Attachment> attachments = attachment ? List.of(mock(Message.Attachment.class)) : List.of();
        when(message.getAttachments()).thenReturn(attachments);
        MessageReceivedEvent event = mock(MessageReceivedEvent.class);
        when(event.getMessage()).thenReturn(message);
        when(event.getAuthor()).thenReturn(author);
        when(event.getChannel()).thenReturn(channel);
        return event;
    }

    private MessageChannelUnion thread(String forumId) {
        IThreadContainerUnion forum = mock(IThreadContainerUnion.class);
        when(forum.getId()).thenReturn(forumId);
        ThreadChannel thread = mock(ThreadChannel.class, withSettings().extraInterfaces(MessageChannelUnion.class));
        when(thread.getGuild()).thenReturn(hub);
        when(thread.getParentChannel()).thenReturn(forum);
        return (MessageChannelUnion) thread;
    }
}
