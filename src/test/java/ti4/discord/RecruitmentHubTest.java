package ti4.discord;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.unions.IThreadContainerUnion;
import org.junit.jupiter.api.Test;
import ti4.i18n.SupportedLanguage;

class RecruitmentHubTest {
    private final RecruitmentHub hub = RecruitmentHub.fromEnvironment(Map.of(
            "TI4_RU_GUILD_ID",
            "101",
            "TI4_RU_FORUM_ID",
            "102",
            "TI4_RU_BOTHELPER_ROLE_ID",
            "103",
            "TI4_RU_BOTHELPER_LOG_ID",
            "104"));

    @Test
    void requiresBothGuildAndForumAndIgnoresNames() {
        Guild guild = mock(Guild.class);
        ThreadChannel post = mock(ThreadChannel.class);
        IThreadContainerUnion forum = mock(IThreadContainerUnion.class);
        when(post.getGuild()).thenReturn(guild);
        when(post.getParentChannel()).thenReturn(forum);
        when(guild.getId()).thenReturn("101");
        when(forum.getId()).thenReturn("102");
        assertTrue(hub.isForum(post));
        assertEquals(SupportedLanguage.RU, hub.language());
        when(forum.getId()).thenReturn("777");
        assertFalse(hub.isForum(post));
        when(forum.getId()).thenReturn("102");
        when(guild.getId()).thenReturn("888");
        assertFalse(hub.isForum(post));
        verify(forum, never()).getName();
    }

    @Test
    void resolvesLocalRoleByIdAndDisplaysItsCurrentNameWithoutPinging() {
        Guild guild = mock(Guild.class);
        when(guild.getId()).thenReturn("101");
        Role role = mock(Role.class);
        when(guild.getRoleById("103")).thenReturn(role);
        when(role.getName()).thenReturn("Помощник", "Куратор");
        assertSame(role, hub.helper(guild));
        assertEquals("@Помощник", hub.helperLabel(guild));
        assertEquals("@Куратор", hub.helperLabel(guild));
        assertEquals("104", hub.logId());
        verify(role, never()).getAsMention();
    }

    @Test
    void missingOrInvalidConfigurationCannotGrantAccess() {
        Guild guild = mock(Guild.class);
        when(guild.getId()).thenReturn("101");
        assertFalse(RecruitmentHub.fromEnvironment(Map.of()).owns(guild));
        for (String badId : new String[] {"", "abc", "9999999999999999999", "101"}) {
            RecruitmentHub local =
                    RecruitmentHub.fromEnvironment(Map.of("TI4_RU_GUILD_ID", "101", "TI4_RU_BOTHELPER_ROLE_ID", badId));
            assertNull(local.helper(guild));
        }
        verify(guild, never()).getRoleById(anyString());
    }
}
