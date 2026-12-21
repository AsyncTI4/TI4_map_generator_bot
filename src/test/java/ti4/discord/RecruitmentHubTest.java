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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.i18n.SupportedLanguage;

class RecruitmentHubTest {
    private final Map<String, String> config = Map.of(
            "TI4_RU_FORUM_ID", "102",
            "TI4_RU_BOTHELPER_ROLE_ID", "103",
            "TI4_RU_BOTHELPER_LOG_ID", "104",
            "TI4_RU_CHRONICLES_ID", "106");
    private final RecruitmentHub hub = RecruitmentHub.fromEnvironment(config);
    private final Guild guild = mock(Guild.class);
    private final Guild satellite = mock(Guild.class);
    private Guild previous;

    @BeforeEach
    void primaryGuild() {
        JdaService.serversToCreateNewGamesOn.add(satellite);
        previous = JdaService.guildPrimary;
        JdaService.guildPrimary = guild;
        when(guild.getId()).thenReturn("101");
    }

    @AfterEach
    void restoreGuild() {
        JdaService.serversToCreateNewGamesOn.remove(satellite);
        JdaService.guildPrimary = previous;
    }

    @Test
    void separatesRussianAndEnglishPanelsInTheSameHub() {
        var category = mock(Category.class);
        var forum = mock(ForumChannel.class);
        when(guild.getForumChannelById("102")).thenReturn(forum);
        when(forum.getGuild()).thenReturn(guild);
        when(forum.getId()).thenReturn("102");
        when(forum.getParentCategory()).thenReturn(category);
        var panel = mock(TextChannel.class);
        when(panel.getGuild()).thenReturn(guild);
        when(panel.getParentCategory()).thenReturn(category);
        assertTrue(hub.contains(panel));
        assertTrue(hub.contains(forum));
        when(panel.getParentCategory()).thenReturn(mock(Category.class));
        assertFalse(hub.contains(panel));
        when(panel.getGuild()).thenReturn(mock(Guild.class));
        when(panel.getParentCategory()).thenReturn(category);
        assertFalse(hub.contains(panel));
    }

    @Test
    void bilingualHelperOnlyHasLaunchPrivilegesInTheRussianSection() {
        Member member = mock(Member.class);
        Role role = mock(Role.class);
        when(guild.getRoleById("103")).thenReturn(role);
        when(member.getGuild()).thenReturn(guild);
        when(member.getRoles()).thenReturn(List.of(role));
        ThreadChannel thread = mock(ThreadChannel.class);
        IThreadContainerUnion forum = mock(IThreadContainerUnion.class);
        when(thread.getGuild()).thenReturn(guild);
        when(thread.getParentChannel()).thenReturn(forum);
        when(forum.getId()).thenReturn("102");
        assertTrue(hub.canLaunch(member, thread));
        when(forum.getId()).thenReturn("201");
        assertFalse(hub.canLaunch(member, thread));
    }

    @Test
    void languageFollowsGameAcrossHosts() {
        Game game = mock(Game.class);
        when(game.getLanguage()).thenReturn("ru");
        when(game.getGuild()).thenReturn(guild);
        assertTrue(hub.supports(game));
        when(game.getGuild()).thenReturn(mock(Guild.class));
        assertFalse(hub.supports(game));
        when(game.getGuild()).thenReturn(satellite);
        assertTrue(hub.supports(game));
        when(game.getLanguage()).thenReturn("en");
        assertFalse(hub.supports(game));
    }

    @Test
    void linksOnlyToTheRussianReplacementForumInTheLocalGuild() {
        when(guild.getId()).thenReturn("101");
        ForumChannel forum = mock(ForumChannel.class);
        when(forum.getId()).thenReturn("107");
        when(guild.getForumChannelsByName("поиск-замены", true)).thenReturn(List.of(forum));
        assertEquals("https://discord.com/channels/101/107", hub.replacementLink());
        assertNull(hub.replacements(mock(Guild.class)));
    }

    @Test
    void requiresBothGuildAndForumAndIgnoresNames() {
        ThreadChannel post = mock(ThreadChannel.class);
        IThreadContainerUnion forum = mock(IThreadContainerUnion.class);
        when(post.getGuild()).thenReturn(guild);
        when(post.getParentChannel()).thenReturn(forum);
        when(guild.getId()).thenReturn("101");
        when(forum.getId()).thenReturn("102");
        assertTrue(hub.isForum(post));
        assertTrue(hub.contains(post));
        assertEquals(SupportedLanguage.RU, hub.language());
        when(forum.getId()).thenReturn("777");
        assertFalse(hub.isForum(post));
        when(forum.getId()).thenReturn("102");
        when(post.getGuild()).thenReturn(mock(Guild.class));
        assertFalse(hub.isForum(post));
        verify(forum, never()).getName();
    }

    @Test
    void resolvesLocalRoleByIdAndDisplaysItsCurrentNameWithoutPinging() {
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
        when(guild.getId()).thenReturn("101");
        assertFalse(RecruitmentHub.fromEnvironment(Map.of()).complete());
        for (String badId : new String[] {"", "abc", "9999999999999999999", "101"}) {
            RecruitmentHub local = RecruitmentHub.fromEnvironment(Map.of("TI4_RU_BOTHELPER_ROLE_ID", badId));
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
            partial.put(key, "102".equals(config.get(key)) ? "103" : "102");
            assertFalse(RecruitmentHub.fromEnvironment(partial).complete(), key);
        }
    }

    @Test
    void missingDiscordResourcesBlockRecruitmentWithoutUsingEnglishChannels() {
        when(guild.getId()).thenReturn("101");
        ForumChannel forum = mock(ForumChannel.class);
        Role helper = mock(Role.class);
        TextChannel staff = mock(TextChannel.class);
        TextChannel chronicles = mock(TextChannel.class);
        when(guild.getForumChannelById("102")).thenReturn(forum);
        when(guild.getRoleById("103")).thenReturn(helper);
        when(guild.getTextChannelById("104")).thenReturn(staff);
        assertFalse(hub.ready(guild));
        when(guild.getTextChannelById("106")).thenReturn(chronicles);
        assertFalse(hub.ready(guild));
        TextChannel replacements = mock(TextChannel.class);
        when(replacements.getId()).thenReturn("107");
        when(guild.getTextChannelsByName("поиск-замены", true)).thenReturn(List.of(replacements));
        assertEquals("https://discord.com/channels/101/107", hub.replacementLink());
        assertTrue(hub.ready(guild));
        when(guild.getForumChannelsByName("поиск-замены", true)).thenReturn(List.of(forum));
        assertFalse(hub.ready(guild));
        when(guild.getForumChannelsByName("поиск-замены", true)).thenReturn(List.of());
        when(replacements.getId()).thenReturn("104");
        assertFalse(hub.ready(guild));
        when(replacements.getId()).thenReturn("107");
        assertTrue(hub.ready(guild));
        assertSame(staff, hub.staffLog(guild));
        assertSame(chronicles, hub.chronicles(guild));
        Guild foreign = mock(Guild.class);
        assertNull(hub.staffLog(foreign));
        assertNull(hub.chronicles(foreign));
    }

    @Test
    void helperPrivilegeRequiresBothLocalMembershipAndALocalGame() {
        Guild foreign = mock(Guild.class);
        Member member = mock(Member.class);
        Role helper = mock(Role.class);
        when(guild.getId()).thenReturn("101");
        when(guild.getRoleById("103")).thenReturn(helper);
        when(member.getGuild()).thenReturn(guild);
        assertFalse(hub.canRepair(member, guild, SupportedLanguage.RU));
        when(member.getRoles()).thenReturn(List.of(helper));
        assertTrue(hub.canRepair(member, guild, SupportedLanguage.RU));
        assertFalse(hub.canRepair(member, guild, SupportedLanguage.EN));
        assertFalse(hub.canRepair(member, foreign, SupportedLanguage.RU));
        when(member.getGuild()).thenReturn(foreign);
        assertFalse(hub.canRepair(member, guild, SupportedLanguage.RU));
        assertFalse(hub.canRepair(member, foreign, SupportedLanguage.RU));
        var withSatellite = new HashMap<>(config);
        withSatellite.put("TI4_RU_SATELLITE_HELPER_IDS", "108, 109");
        var configured = RecruitmentHub.fromEnvironment(withSatellite);
        when(foreign.getRoleById("109")).thenReturn(helper);
        assertFalse(configured.canRepair(member, foreign, SupportedLanguage.RU));
        when(member.getGuild()).thenReturn(satellite);
        when(satellite.getRoleById("109")).thenReturn(helper);
        assertTrue(configured.canRepair(member, satellite, SupportedLanguage.RU));
        assertFalse(configured.canRepair(member, satellite, SupportedLanguage.EN));
        assertFalse(configured.canRepair(null, foreign, SupportedLanguage.RU));
    }
}
