package ti4.discord.interactions.buttons.handlers.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import ti4.i18n.SupportedLanguage;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.service.statistics.UserGameInfoService;

class CreateGameButtonHandlerTest {

    @Test
    void russianRosterPreservesCyrillicAndCannotAddPlayersThroughTheName() {
        String roster = CreateGameButtonHandler.signupRoster(List.of(), "Звёздный путь <@111>", SupportedLanguage.RU);
        assertTrue(roster.contains("Звёздный путь"));
        assertTrue(roster.contains("Участники партии"));
        assertTrue(CreateGameButtonHandler.fetchMembersFromMessage(roster, mock(Guild.class))
                .isEmpty());
        assertTrue(!roster.contains("<@"));
    }

    @Test
    void rosterHasTheSameLayoutInBothLanguages() {
        Member player = mock(Member.class);
        when(player.getId()).thenReturn("111");
        when(player.getAsMention()).thenReturn("<@111>");
        UserGameInfoService stats = mock(UserGameInfoService.class);
        when(stats.getUsersThreeFastestDaysToComplete6PlayerGames("111")).thenReturn(List.of(3, 3, 8, 9));
        try (MockedStatic<UserGameInfoService> info = Mockito.mockStatic(UserGameInfoService.class);
                MockedStatic<UserSettingsManager> settings = Mockito.mockStatic(UserSettingsManager.class)) {
            info.when(UserGameInfoService::get).thenReturn(stats);
            info.when(() -> UserGameInfoService.countCompletedGamesThatAffectJoinLimit(any()))
                    .thenReturn(57);
            settings.when(() -> UserSettingsManager.get("111")).thenReturn(new UserSettings());

            assertEquals("""
                    ## Game Fun Name: test

                    Players Signed Up:
                    1. <@111> 57 games completed.  (`3`, `3`, `8`, fastest 6 player game length(s) in days)
                    ### Players Active Hours (starting from <t:1767225600:t>):

                    1. Not enough data.""", CreateGameButtonHandler.signupRoster(List.of(player), "test", SupportedLanguage.EN));
            assertEquals("""
                    ## Участники партии:

                    1. <@111> Завершено партий: 57.  (`3`, `3`, `8` — самые быстрые партии вшестером, в днях)
                    ### Часы активности игроков (начиная с <t:1767225600:t>):

                    1. Недостаточно данных.""", CreateGameButtonHandler.signupRoster(List.of(player), "", SupportedLanguage.RU));
        }
    }

    @Test
    void fetchMembersFromMessage_readsEveryMention() {
        Guild guild = mock(Guild.class);
        Member first = mock(Member.class);
        Member second = mock(Member.class);
        when(guild.getMemberById("111")).thenReturn(first);
        when(guild.getMemberById("222")).thenReturn(second);

        List<Member> members = CreateGameButtonHandler.fetchMembersFromMessage(
                "Players Signed Up:\n   1. <@111>\n   2. <@222>", guild);

        assertEquals(List.of(first, second), members);
    }

    @Test
    void fetchMembersFromMessage_ignoresAtSignsThatAreNotMentions() {
        // Regression: a stray "@" in the message used to be parsed as a user id and threw NumberFormatException.
        Guild guild = mock(Guild.class);
        Member member = mock(Member.class);
        when(guild.getMemberById("111")).thenReturn(member);

        List<Member> members = CreateGameButtonHandler.fetchMembersFromMessage(
                "Dr Hazard @ HS first\n\nPlayers Signed Up:\n   1. <@111>", guild);

        assertEquals(List.of(member), members);
        verify(guild, never()).getMemberById("Dr Hazard ");
    }

    @Test
    void fetchMembersFromMessage_acceptsNicknameMentionsAndSkipsUnknownMembers() {
        Guild guild = mock(Guild.class);
        Member member = mock(Member.class);
        when(guild.getMemberById("111")).thenReturn(member);

        List<Member> members = CreateGameButtonHandler.fetchMembersFromMessage("<@!111> <@999>", guild);

        assertEquals(List.of(member), members);
    }

    @Test
    void fetchMembersFromMessage_withoutMentionsLooksUpNobody() {
        Guild guild = mock(Guild.class);

        List<Member> members = CreateGameButtonHandler.fetchMembersFromMessage("no one signed up @ all", guild);

        assertTrue(members.isEmpty());
        verify(guild, never()).getMemberById(anyString());
    }
}
