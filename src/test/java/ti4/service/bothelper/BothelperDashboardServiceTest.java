package ti4.service.bothelper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.interactions.InteractionHook;
import net.dv8tion.jda.api.requests.restaction.WebhookMessageEditAction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import ti4.cron.CronManager;
import ti4.discord.JdaService;
import ti4.testUtils.BaseTi4Test;

class BothelperDashboardServiceTest extends BaseTi4Test {

    private final Guild hub = mock(Guild.class);
    private final Guild server = mock(Guild.class, RETURNS_DEEP_STUBS);
    private final Role hubRole = mock(Role.class);
    private final Role serverRole = mock(Role.class);
    private final User user = mock(User.class);
    private final Member hubMember = mock(Member.class);
    private final Member serverMember = mock(Member.class);
    private Guild previousHub;
    private MockedStatic<CronManager> cron;

    @BeforeEach
    void servers() {
        cron = Mockito.mockStatic(CronManager.class);
        previousHub = JdaService.guildPrimary;
        JdaService.guildPrimary = hub;
        JdaService.serversToCreateNewGamesOn.add(server);
        when(hub.getRoleById("1585327334129405963")).thenReturn(hubRole);
        when(hub.getMember(user)).thenReturn(hubMember);
        when(hubMember.getGuild()).thenReturn(hub);
        when(server.getId()).thenReturn("201");
        when(server.getName()).thenReturn("Game Server");
        when(server.getRolesByName("Помощник бота", false)).thenReturn(List.of(serverRole));
        when(server.getMembersWithRoles(serverRole)).thenReturn(List.of(serverMember));
        when(server.getMember(user)).thenReturn(serverMember);
        when(serverMember.getId()).thenReturn("301");
        when(serverMember.getRoles()).thenReturn(List.of());
    }

    @AfterEach
    void restoreServers() {
        cron.close();
        JdaService.guildPrimary = previousHub;
        JdaService.serversToCreateNewGamesOn.remove(server);
    }

    @Test
    void primaryRussianHelperCanTakeTheRoleOnAGameServer() {
        when(hubMember.getRoles()).thenReturn(List.of(hubRole));

        BothelperDashboardService.handleManageRussianRolesSelection(selecting("201"));

        verify(server).addRoleToMember(serverMember, serverRole);
    }

    // Anyone could otherwise forge or reuse the menu to give themselves the role.
    @Test
    void someoneWithoutThePrimaryRoleCannotTakeIt() {
        when(hubMember.getRoles()).thenReturn(List.of());

        BothelperDashboardService.handleManageRussianRolesSelection(selecting("201"));
        BothelperDashboardService.handleManageRolesSelection(selecting("201"));

        verify(server, never()).addRoleToMember(any(), any());
    }

    @Test
    void dashboardListsRussianHelpersOnlyWhereTheRoleExists() {
        assertThat(BothelperDashboardService.buildDashboardContent())
                .contains("Total Помощник бота: 1\n- Game Server (1)");

        when(server.getRolesByName(anyString(), anyBoolean())).thenReturn(List.of());
        assertThat(BothelperDashboardService.buildDashboardContent()).doesNotContain("Помощник бота");
    }

    @SuppressWarnings("unchecked")
    private StringSelectInteractionEvent selecting(String serverId) {
        StringSelectInteractionEvent event = mock(StringSelectInteractionEvent.class);
        InteractionHook hook = mock(InteractionHook.class);
        WebhookMessageEditAction<Message> edit = mock(WebhookMessageEditAction.class, RETURNS_SELF);
        when(event.getHook()).thenReturn(hook);
        when(hook.editOriginal(anyString())).thenReturn(edit);
        when(event.getUser()).thenReturn(user);
        when(event.getMember()).thenReturn(serverMember);
        when(event.getValues()).thenReturn(List.of(serverId));
        return event;
    }
}
