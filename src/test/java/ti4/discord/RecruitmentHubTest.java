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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.ForumChannel;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.unions.IThreadContainerUnion;
import org.junit.jupiter.api.Test;
import ti4.i18n.SupportedLanguage;

class RecruitmentHubTest {
    private final Map<String, String> config = Map.of(
            "TI4_RU_GUILD_ID",
            "101",
            "TI4_RU_FORUM_ID",
            "102",
            "TI4_RU_BOTHELPER_ROLE_ID",
            "103",
            "TI4_RU_BOTHELPER_LOG_ID",
            "104",
            "TI4_RU_ARCHIVE_CATEGORY_ID",
            "105",
            "TI4_RU_CHRONICLES_ID",
            "106");
    private final RecruitmentHub hub = RecruitmentHub.fromEnvironment(config);

    @Test
    void linksOnlyToTheRussianReplacementForumInTheLocalGuild() {
        Guild guild = mock(Guild.class);
        when(guild.getId()).thenReturn("101");
        ForumChannel forum = mock(ForumChannel.class);
        when(forum.getId()).thenReturn("107");
        when(guild.getForumChannelsByName("поиск-замены", true)).thenReturn(List.of(forum));
        assertEquals("https://discord.com/channels/101/107", hub.replacementLink(guild));
        when(guild.getId()).thenReturn("999");
        assertNull(hub.replacements(guild));
    }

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

    @Test
    void everySettingIsRequiredAndDestinationsMustDiffer() {
        assertTrue(hub.complete());
        for (String key : config.keySet()) {
            var partial = new HashMap<>(config);
            partial.remove(key);
            assertFalse(RecruitmentHub.fromEnvironment(partial).complete(), key);
            partial.put(key, "101".equals(config.get(key)) ? "102" : "101");
            assertFalse(RecruitmentHub.fromEnvironment(partial).complete(), key);
        }
    }

    @Test
    void missingDiscordResourcesBlockRecruitmentWithoutUsingEnglishChannels() {
        Guild guild = mock(Guild.class);
        when(guild.getId()).thenReturn("101");
        ForumChannel forum = mock(ForumChannel.class);
        Category archive = mock(Category.class);
        Role helper = mock(Role.class);
        TextChannel staff = mock(TextChannel.class);
        TextChannel chronicles = mock(TextChannel.class);
        when(guild.getForumChannelById("102")).thenReturn(forum);
        when(guild.getRoleById("103")).thenReturn(helper);
        when(guild.getTextChannelById("104")).thenReturn(staff);
        when(guild.getCategoryById("105")).thenReturn(archive);
        assertFalse(hub.ready(guild));
        when(guild.getTextChannelById("106")).thenReturn(chronicles);
        assertFalse(hub.ready(guild));
        TextChannel replacements = mock(TextChannel.class);
        when(replacements.getId()).thenReturn("107");
        when(guild.getTextChannelsByName("поиск-замены", true)).thenReturn(List.of(replacements));
        assertEquals("https://discord.com/channels/101/107", hub.replacementLink(guild));
        assertTrue(hub.ready(guild));
        when(guild.getForumChannelsByName("поиск-замены", true)).thenReturn(List.of(forum));
        assertFalse(hub.ready(guild));
        when(guild.getForumChannelsByName("поиск-замены", true)).thenReturn(List.of());
        when(replacements.getId()).thenReturn("104");
        assertFalse(hub.ready(guild));
        when(replacements.getId()).thenReturn("107");
        assertTrue(hub.ready(guild));
        assertSame(staff, hub.staffLog(guild));
        assertSame(staff, hub.moderationLog(guild, "moderation-log"));
        assertSame(staff, hub.moderationLog(guild, "deletion-log"));
        assertSame(chronicles, hub.chronicles(guild));
        assertSame(archive, hub.archive(guild));
        when(guild.getCategoryById("105")).thenReturn(null);
        assertFalse(hub.ready(guild));
        assertNull(hub.archive(guild));
        verify(guild, never()).getCategoriesByName("The in-limbo PBD Archive", true);
        Guild foreign = mock(Guild.class);
        assertNull(hub.staffLog(foreign));
        assertNull(hub.chronicles(foreign));
    }

    @Test
    void helperPrivilegeRequiresBothLocalMembershipAndALocalGame() {
        Guild guild = mock(Guild.class);
        Guild foreign = mock(Guild.class);
        Member member = mock(Member.class);
        Role helper = mock(Role.class);
        when(guild.getId()).thenReturn("101");
        when(guild.getRoleById("103")).thenReturn(helper);
        when(member.getGuild()).thenReturn(guild);
        assertFalse(hub.canRepair(member, guild));
        when(member.getRoles()).thenReturn(List.of(helper));
        assertTrue(hub.canRepair(member, guild));
        assertFalse(hub.canRepair(member, foreign));
        assertFalse(hub.canRepair(member, null));
        when(member.getGuild()).thenReturn(foreign);
        assertFalse(hub.canRepair(member, guild));
        assertFalse(hub.canRepair(null, guild));
    }
}
