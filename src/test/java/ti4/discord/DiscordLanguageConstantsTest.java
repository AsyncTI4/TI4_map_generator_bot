package ti4.discord;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.util.List;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.attribute.ICategorizableChannel;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.ForumChannel;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.entities.channel.unions.IThreadContainerUnion;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.i18n.SupportedLanguage;
import ti4.service.game.CreateGameService;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;

class DiscordLanguageConstantsTest {
    private final DiscordLanguageConstants hub = DiscordLanguageConstants.RUSSIAN;
    private final ForumChannel recruitment = mock(ForumChannel.class);
    private final Role helper = mock(Role.class);
    private final TextChannel staff = mock(TextChannel.class);
    private final TextChannel chronicles = mock(TextChannel.class);
    private final Guild guild = mock(Guild.class);
    private final Guild satellite = mock(Guild.class);
    private Guild previous;

    @BeforeEach
    void primaryGuild() {
        JdaService.serversToCreateNewGamesOn.add(satellite);
        previous = JdaService.guildPrimary;
        JdaService.guildPrimary = guild;
        when(guild.getId()).thenReturn("101");
        when(recruitment.getId()).thenReturn("102");
        when(recruitment.getGuild()).thenReturn(guild);
        when(recruitment.getParentCategory()).thenReturn(mock(Category.class));
        when(guild.getForumChannelsByName("создание-игр", true)).thenReturn(List.of(recruitment));
        when(guild.getRoleById("1585327334129405963")).thenReturn(helper);
        when(guild.getTextChannelsByName("журнал-обращений", true)).thenReturn(List.of(staff));
        when(guild.getTextChannelsByName("летопись-партий", true)).thenReturn(List.of(chronicles));
        when(guild.getTextChannelsByName("поиск-замены", true)).thenReturn(List.of(mock(TextChannel.class)));
    }

    @AfterEach
    void restoreGuild() {
        JdaService.serversToCreateNewGamesOn.remove(satellite);
        JdaService.guildPrimary = previous;
    }

    @Test
    void separatesRussianAndEnglishPanelsInTheSameHub() {
        var category = mock(Category.class);
        var forum = recruitment;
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
        Role role = helper;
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
    void launchCooldownIsSkippedForHelpersOnlyInTheRussianSection() {
        Category russian = recruitment.getParentCategory();
        Member member = mock(Member.class);
        when(member.getGuild()).thenReturn(guild);
        when(member.getRoles()).thenReturn(List.of(helper));
        User user = mock(User.class);
        when(user.getId()).thenReturn("301");
        MessageChannelUnion channel = mock(
                MessageChannelUnion.class,
                withSettings().extraInterfaces(GuildChannel.class, ICategorizableChannel.class));
        when(((GuildChannel) channel).getGuild()).thenReturn(guild);
        when(((ICategorizableChannel) channel).getParentCategory()).thenReturn(russian);
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
        when(event.getUser()).thenReturn(user);
        when(event.getMember()).thenReturn(member);
        when(event.getChannel()).thenReturn(channel);
        UserSettings settings = mock(UserSettings.class);
        when(settings.isLockedFromCreatingGames()).thenReturn(true);
        try (var userSettings = mockStatic(UserSettingsManager.class)) {
            userSettings.when(() -> UserSettingsManager.get("301")).thenReturn(settings);
            assertFalse(CreateGameService.isLockedFromCreatingGames(event));
            when(((ICategorizableChannel) channel).getParentCategory()).thenReturn(mock(Category.class));
            assertTrue(CreateGameService.isLockedFromCreatingGames(event));
        }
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
        when(guild.getTextChannelsByName("поиск-замены", true)).thenReturn(List.of());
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
    void privateGamesForumTakesSignupsOnlyInsideTheRussianCategory() {
        Category russian = recruitment.getParentCategory();
        ThreadChannel post = mock(ThreadChannel.class);
        IThreadContainerUnion forum =
                mock(IThreadContainerUnion.class, withSettings().extraInterfaces(ICategorizableChannel.class));
        when(post.getGuild()).thenReturn(guild);
        when(post.getParentChannel()).thenReturn(forum);
        when(forum.getId()).thenReturn("103");
        when(forum.getName()).thenReturn("создание-закрытых-игр");
        when(((ICategorizableChannel) forum).getParentCategory()).thenReturn(russian);
        assertTrue(hub.isSignupForum(post));
        assertTrue(hub.isPrivateForum(post));
        assertFalse(hub.isForum(post));

        when(forum.getName()).thenReturn("поиск-замены");
        assertFalse(hub.isSignupForum(post));

        when(forum.getName()).thenReturn("создание-закрытых-игр");
        when(((ICategorizableChannel) forum).getParentCategory()).thenReturn(mock(Category.class));
        assertFalse(hub.isSignupForum(post));

        when(forum.getId()).thenReturn("102");
        assertTrue(hub.isSignupForum(post));
    }

    @Test
    void resolvesLocalRoleByIdAndDisplaysItsCurrentNameWithoutPinging() {
        when(guild.getId()).thenReturn("101");
        Role role = helper;
        when(role.getName()).thenReturn("Помощник", "Куратор");
        assertSame(role, hub.helper(guild));
        assertEquals("@Помощник", hub.helperLabel(guild));
        assertEquals("@Куратор", hub.helperLabel(guild));
        assertSame(staff, hub.staffLog(guild));
        verify(role, never()).getAsMention();
    }

    @Test
    void sameNameCannotReplacePrimaryHelperId() {
        when(guild.getRoleById("1585327334129405963")).thenReturn(null);
        when(guild.getRolesByName("Помощник бота", false)).thenReturn(List.of(helper));
        assertNull(hub.helper(guild));
        assertFalse(hub.ready(guild));
        assertTrue(hub.configured());
    }

    @Test
    void ambiguousDestinationsCannotReceiveReportsOrMatches() {
        assertTrue(hub.ready(guild));
        when(guild.getForumChannelsByName("создание-игр", true))
                .thenReturn(List.of(recruitment, mock(ForumChannel.class)));
        assertNull(hub.forum(guild));
        assertTrue(hub.contains(recruitment));
        assertFalse(hub.ready(guild));
        when(guild.getTextChannelsByName("журнал-обращений", true)).thenReturn(List.of(staff, mock(TextChannel.class)));
        when(guild.getTextChannelsByName("летопись-партий", true))
                .thenReturn(List.of(chronicles, mock(TextChannel.class)));
        assertNull(hub.staffLog(guild));
        assertNull(hub.chronicles(guild));
    }

    @Test
    void missingDiscordResourcesBlockRecruitmentWithoutUsingEnglishChannels() {
        assertTrue(hub.ready(guild));
        when(guild.getTextChannelsByName("летопись-партий", true)).thenReturn(List.of());
        assertFalse(hub.ready(guild));
        when(guild.getTextChannelsByName("летопись-партий", true)).thenReturn(List.of(chronicles));
        when(guild.getTextChannelsByName("поиск-замены", true)).thenReturn(List.of());
        assertFalse(hub.ready(guild));
        TextChannel replacements = mock(TextChannel.class);
        when(replacements.getId()).thenReturn("107");
        when(guild.getTextChannelsByName("поиск-замены", true)).thenReturn(List.of(replacements));
        assertEquals("https://discord.com/channels/101/107", hub.replacementLink());
        assertTrue(hub.ready(guild));
        when(guild.getForumChannelsByName("поиск-замены", true)).thenReturn(List.of(mock(ForumChannel.class)));
        assertFalse(hub.ready(guild));
        when(guild.getForumChannelsByName("поиск-замены", true)).thenReturn(List.of());
        when(recruitment.getParentCategory()).thenReturn(null);
        assertFalse(hub.ready(guild));
        assertSame(staff, hub.staffLog(guild));
        assertSame(chronicles, hub.chronicles(guild));
        Guild foreign = mock(Guild.class);
        assertNull(hub.staffLog(foreign));
        assertNull(hub.chronicles(foreign));
        assertNull(hub.forum(foreign));
    }

    @Test
    void helperPrivilegeRequiresBothLocalMembershipAndALocalGame() {
        Guild foreign = mock(Guild.class);
        Member member = mock(Member.class);
        when(member.getGuild()).thenReturn(guild);
        assertFalse(hub.canRepair(member, guild, SupportedLanguage.RU));
        when(member.getRoles()).thenReturn(List.of(helper));
        assertTrue(hub.canRepair(member, guild, SupportedLanguage.RU));
        assertFalse(hub.canRepair(member, guild, SupportedLanguage.EN));
        assertFalse(hub.canRepair(member, foreign, SupportedLanguage.RU));
        when(member.getGuild()).thenReturn(foreign);
        assertFalse(hub.canRepair(member, guild, SupportedLanguage.RU));
        assertFalse(hub.canRepair(member, foreign, SupportedLanguage.RU));
        when(foreign.getRolesByName("Помощник бота", false)).thenReturn(List.of(helper));
        assertFalse(hub.canRepair(member, foreign, SupportedLanguage.RU));
        when(member.getGuild()).thenReturn(satellite);
        assertFalse(hub.canRepair(member, satellite, SupportedLanguage.RU));
        Role local = mock(Role.class);
        when(satellite.getRolesByName("Помощник бота", false)).thenReturn(List.of(local));
        assertFalse(hub.canRepair(member, satellite, SupportedLanguage.RU));
        when(member.getRoles()).thenReturn(List.of(local));
        assertTrue(hub.canRepair(member, satellite, SupportedLanguage.RU));
        assertFalse(hub.canRepair(member, satellite, SupportedLanguage.EN));
        when(local.isManaged()).thenReturn(true);
        assertNull(hub.helper(satellite));
        when(local.isManaged()).thenReturn(false);
        when(satellite.getRolesByName("Помощник бота", false)).thenReturn(List.of(local, helper));
        assertFalse(hub.canRepair(member, satellite, SupportedLanguage.RU));
        assertFalse(hub.canRepair(null, foreign, SupportedLanguage.RU));
    }
}
