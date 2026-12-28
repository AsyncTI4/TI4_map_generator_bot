package ti4.spring.service.statistics.matchmaking.queue;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.junit.jupiter.api.Test;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class RussianLfgPingTest extends BaseTi4Test {

    @Test
    void pingsTheRussianRoleInRussianOnlyOnceItExists() {
        Guild hub = mock(Guild.class);
        ThreadChannel post = mock(ThreadChannel.class);
        when(post.getGuild()).thenReturn(hub);
        Role role = mock(Role.class);
        when(role.getAsMention()).thenReturn("<@&2>");
        try (var sent = mockStatic(MessageHelper.class)) {
            MatchmakingNotifier.postRussianLfgPing(post, 2);
            sent.verifyNoInteractions();

            when(hub.getRolesByName("Ищу партию", true)).thenReturn(List.of(role));
            MatchmakingNotifier.postRussianLfgPing(post, 2);
            sent.verify(() -> MessageHelper.sendMessageToChannel(post, "<@&2>, для этой партии нужны ещё игроки: 2."));
        }
    }
}
