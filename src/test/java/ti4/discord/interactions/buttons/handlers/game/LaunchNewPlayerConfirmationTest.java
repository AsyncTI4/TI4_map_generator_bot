package ti4.discord.interactions.buttons.handlers.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.InteractionHook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import ti4.discord.JdaService;
import ti4.helpers.SearchGameHelper;
import ti4.spring.service.statistics.matchmaking.queue.MatchmakingQueueSearchService;
import ti4.spring.service.statistics.matchmaking.queue.NewPlayerConfirmationService;
import ti4.testUtils.BaseTi4Test;

class LaunchNewPlayerConfirmationTest extends BaseTi4Test {

    private final ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
    private final InteractionHook hook = mock(InteractionHook.class, RETURNS_DEEP_STUBS);
    private final NewPlayerConfirmationService confirmations = mock(NewPlayerConfirmationService.class);
    private final Member presser = mock(Member.class, RETURNS_DEEP_STUBS);
    private final Member newPlayer = mock(Member.class);
    private final Role bothelper = mock(Role.class);

    private MockedStatic<SearchGameHelper> search;
    private MockedStatic<MatchmakingQueueSearchService> queue;
    private MockedStatic<NewPlayerConfirmationService> confirmationBean;
    private MockedStatic<LaunchPostClaims> claims;

    @BeforeEach
    void setUp() {
        search = mockStatic(SearchGameHelper.class);
        queue = mockStatic(MatchmakingQueueSearchService.class);
        confirmationBean = mockStatic(NewPlayerConfirmationService.class);
        claims = mockStatic(LaunchPostClaims.class);

        search.when(() -> SearchGameHelper.searchGames(
                        any(),
                        any(),
                        anyBoolean(),
                        anyBoolean(),
                        anyBoolean(),
                        anyBoolean(),
                        anyBoolean(),
                        anyBoolean(),
                        anyBoolean(),
                        anyBoolean()))
                .thenReturn(1);
        MatchmakingQueueSearchService searches = mock(MatchmakingQueueSearchService.class);
        when(searches.findLaunchBlocker(any(), anyInt())).thenReturn(Optional.empty());
        queue.when(MatchmakingQueueSearchService::get).thenReturn(searches);
        confirmationBean.when(NewPlayerConfirmationService::getBean).thenReturn(confirmations);
        confirmationBean
                .when(() -> NewPlayerConfirmationService.mentions(any()))
                .thenCallRealMethod();
        claims.when(() -> LaunchPostClaims.launchOnce(any(), any())).thenReturn(true);

        when(newPlayer.getAsMention()).thenReturn("<@1>");
        when(event.getMember()).thenReturn(presser);
        when(event.getMessageId()).thenReturn("900");
        when(event.getMessage().getContentRaw()).thenReturn("1. <@1>");
        when(event.getGuild().getMemberById("1")).thenReturn(newPlayer);
        when(event.getHook()).thenReturn(hook);
        when(hook.setEphemeral(true)).thenReturn(hook);
        when(presser.getRoles()).thenReturn(List.of());
        JdaService.bothelperRoles.add(bothelper);
    }

    @AfterEach
    void tearDown() {
        JdaService.bothelperRoles.remove(bothelper);
        claims.close();
        confirmationBean.close();
        queue.close();
        search.close();
    }

    @Test
    void launchTellsThePresserPrivatelyWhoHasNotJoined() {
        when(confirmations.findUnconfirmed("900", List.of(newPlayer))).thenReturn(List.of(newPlayer));

        CreateGameButtonHandler.createGameChannelsButton(event);

        verify(hook).setEphemeral(true);
        ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
        verify(hook).sendMessage(text.capture());
        assertThat(text.getValue()).contains("Join Game").contains("<@1>");
        claims.verify(() -> LaunchPostClaims.launchOnce(any(), any()), never());
    }

    @Test
    void launchProceedsOnceEveryoneConfirmed() {
        when(confirmations.findUnconfirmed(any(), any())).thenReturn(List.of());

        CreateGameButtonHandler.createGameChannelsButton(event);

        claims.verify(() -> LaunchPostClaims.launchOnce(eq("900"), any()));
        verify(hook, never()).sendMessage(anyString());
    }

    @Test
    void bothelpersCanLaunchWithoutTheConfirmation() {
        when(confirmations.findUnconfirmed(any(), any())).thenReturn(List.of(newPlayer));
        when(presser.getRoles()).thenReturn(List.of(bothelper));

        CreateGameButtonHandler.createGameChannelsButton(event);

        claims.verify(() -> LaunchPostClaims.launchOnce(eq("900"), any()));
        verify(hook, never()).sendMessage(anyString());
    }
}
