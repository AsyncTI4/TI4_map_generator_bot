package ti4.spring.service.statistics.matchmaking.queue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import ti4.game.persistence.DatabasePersistenceGate;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedPlayer;
import ti4.message.MessageHelper;
import ti4.spring.service.statistics.UserGameInfoService;
import ti4.testUtils.BaseTi4Test;

class NewPlayerConfirmationServiceTest extends BaseTi4Test {

    private final UnconfirmedPlayerRepository repository = mock(UnconfirmedPlayerRepository.class);
    private final NewPlayerConfirmationService service = new NewPlayerConfirmationService(repository);
    private final Message launchPost = mock(Message.class);
    private final MessageChannelUnion channel = mock(MessageChannelUnion.class);

    private MockedStatic<GameManager> games;
    private MockedStatic<UserGameInfoService> stats;
    private MockedStatic<MessageHelper> sent;
    private MockedStatic<DatabasePersistenceGate> gate;

    @BeforeEach
    void setUp() {
        games = mockStatic(GameManager.class);
        stats = mockStatic(UserGameInfoService.class);
        sent = mockStatic(MessageHelper.class);
        gate = mockStatic(DatabasePersistenceGate.class);
        when(launchPost.getId()).thenReturn("900");
        when(launchPost.getChannel()).thenReturn(channel);
    }

    @AfterEach
    void tearDown() {
        gate.close();
        sent.close();
        stats.close();
        games.close();
    }

    @Test
    @SuppressWarnings("unchecked")
    void asksOnlyPlayersWithoutCompletedGames() {
        service.askNewPlayersToConfirm(launchPost, List.of(member("1", 0), member("2", 4), member("3", 0)));

        ArgumentCaptor<Iterable<UnconfirmedPlayer>> saved = ArgumentCaptor.forClass(Iterable.class);
        verify(repository).saveAll(saved.capture());
        assertThat(saved.getValue()).extracting(UnconfirmedPlayer::getId).containsExactly("900:1", "900:3");
        ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
        sent.verify(() -> MessageHelper.sendMessageToChannel(any(), text.capture()));
        assertThat(text.getValue())
                .startsWith("<@1> <@3>, please press **Join Game**")
                .doesNotContain("<@2>");
    }

    @Test
    void staysSilentWhenEveryoneHasCompletedAGame() {
        service.askNewPlayersToConfirm(launchPost, List.of(member("1", 1)));

        verifyNoInteractions(repository);
        sent.verify(() -> MessageHelper.sendMessageToChannel(any(), anyString()), never());
    }

    @Test
    void joiningConfirmsOnlyThatPlayerOnThatPost() {
        service.confirm("900", "1");

        verify(repository).deleteById("900:1");
    }

    @Test
    void onlyWaitsForUnconfirmedPlayersStillSignedUp() {
        Member present = member("1", 0);
        Member confirmed = member("2", 0);
        // Player 3 never confirmed, but was removed from the roster.
        when(repository.findByLaunchPostId("900"))
                .thenReturn(List.of(new UnconfirmedPlayer("900", "1"), new UnconfirmedPlayer("900", "3")));

        assertThat(service.findUnconfirmed("900", List.of(present, confirmed))).containsExactly(present);
    }

    private Member member(String id, int completedGames) {
        Member member = mock(Member.class);
        when(member.getId()).thenReturn(id);
        when(member.getAsMention()).thenReturn("<@" + id + ">");
        ManagedPlayer player = mock(ManagedPlayer.class);
        games.when(() -> GameManager.getManagedPlayer(id)).thenReturn(player);
        stats.when(() -> UserGameInfoService.countCompletedGamesThatAffectJoinLimit(player))
                .thenReturn(completedGames);
        return member;
    }
}
