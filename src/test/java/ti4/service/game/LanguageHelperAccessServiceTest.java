package ti4.service.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.function.Consumer;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.IPermissionHolder;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.PermissionOverride;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.requests.restaction.AuditableRestAction;
import net.dv8tion.jda.api.requests.restaction.PermissionOverrideAction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import ti4.discord.JdaService;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.SupportedLanguage;

class LanguageHelperAccessServiceTest {

    private final Guild server = mock(Guild.class);
    private final Role helperRole = mock(Role.class);
    private final Member playingHelper = member("playing");
    private final Member outsideHelper = member("outside");
    private final PermissionOverrideAction override = mock(PermissionOverrideAction.class, RETURNS_SELF);
    private final TextChannel tableTalk = channel();
    private final TextChannel actions = channel();
    private final Game game = mock(Game.class);

    @BeforeEach
    void russianGameOnAGameServer() {
        JdaService.serversToCreateNewGamesOn.add(server);
        when(server.getRolesByName("Помощник бота", false)).thenReturn(List.of(helperRole));
        when(server.getMembersWithRoles(helperRole)).thenReturn(List.of(playingHelper, outsideHelper));
        Player player = mock(Player.class);
        when(game.getPlayer("playing")).thenReturn(player);
        when(game.getGuild()).thenReturn(server);
        when(game.getLanguage()).thenReturn("ru");
        when(game.getTableTalkChannel()).thenReturn(tableTalk);
        when(game.getMainGameChannel()).thenReturn(actions);
    }

    @AfterEach
    void removeServer() {
        JdaService.serversToCreateNewGamesOn.remove(server);
    }

    @Test
    void helpersSeeBothChannelsButOnlyNonPlayersCanOpenPrivateThreads() {
        LanguageHelperAccessService.grant(game);

        for (TextChannel channel : List.of(tableTalk, actions)) {
            verify(channel).upsertPermissionOverride(helperRole);
            verify(channel).upsertPermissionOverride(outsideHelper);
            verify(channel, never()).upsertPermissionOverride(playingHelper);
        }
        verify(override, times(2)).grant(Permission.VIEW_CHANNEL);
        verify(override, times(2)).grant(Permission.MANAGE_THREADS);
        verify(override, times(4)).queueAfter(anyLong(), any(), any(), ArgumentMatchers.<Consumer<Throwable>>any());
    }

    @Test
    void englishAndFogGamesStayHidden() {
        when(game.getLanguage()).thenReturn("en");
        LanguageHelperAccessService.grant(game);
        when(game.getLanguage()).thenReturn("ru");
        when(game.isFowMode()).thenReturn(true);
        LanguageHelperAccessService.grant(game);

        verify(tableTalk, never()).upsertPermissionOverride(any());
        verify(actions, never()).upsertPermissionOverride(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void leavingRussianRemovesTheRussianHelperRole() {
        PermissionOverride existing = mock(PermissionOverride.class);
        AuditableRestAction<Void> deletion = mock(AuditableRestAction.class);
        when(existing.delete()).thenReturn(deletion);
        when(tableTalk.getPermissionOverride(helperRole)).thenReturn(existing);

        when(game.getLanguage()).thenReturn("en");
        LanguageHelperAccessService.moveToCurrentLanguage(game);

        verify(existing).delete();
        verify(deletion).queue(any(), any());
    }

    @Test
    void switchingToRussianAddsItsHelpersWithoutRemovingThem() {
        LanguageHelperAccessService.moveToCurrentLanguage(game);

        verify(tableTalk).upsertPermissionOverride(helperRole);
        verify(tableTalk, never()).getPermissionOverride(any());
    }

    // Bothelpers already see every game through the category permissions.
    @Test
    void englishHelpersNeedNoExtraAccess() {
        assertThat(LanguageHelperAccessService.helperNeedingAccess(server, SupportedLanguage.EN))
                .isNull();
        assertThat(LanguageHelperAccessService.helperNeedingAccess(server, SupportedLanguage.RU))
                .isSameAs(helperRole);
    }

    private static Member member(String id) {
        Member member = mock(Member.class);
        when(member.getId()).thenReturn(id);
        return member;
    }

    private TextChannel channel() {
        TextChannel channel = mock(TextChannel.class);
        when(channel.upsertPermissionOverride(any(IPermissionHolder.class))).thenReturn(override);
        return channel;
    }
}
