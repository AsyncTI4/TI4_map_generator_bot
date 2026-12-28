package ti4.service.strategycard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.discord.utility.DiscordChannelUtility;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.GameMessage;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.model.metadata.AutoPingMetadataManager;
import ti4.testUtils.BaseTi4Test;

class StrategyCardCompletionServiceTest extends BaseTi4Test {

    private static final int WARFARE = 6;
    private static final String CARD_MESSAGE_ID = "123";

    private Game game;
    private Player holder;
    private Player active;
    private Player third;
    private MockedStatic<GameMessageManager> gameMessages;
    private MockedStatic<MessageHelper> messageHelper;
    private MockedStatic<AutoPingMetadataManager> autoPing;
    private MockedStatic<DiscordChannelUtility> discordChannels;

    @BeforeEach
    void playWarfareAndEndTurn() {
        TextChannel mainChannel = mock(TextChannel.class, RETURNS_DEEP_STUBS);
        game = new Game() {
            @Override
            public TextChannel getMainGameChannel() {
                return mainChannel;
            }
        };
        game.setName("completion");
        game.setPhaseOfGame("action");
        holder = seat("p1", "sol", "blue");
        active = seat("p2", "hacan", "yellow");
        third = seat("p3", "letnev", "red");

        gameMessages = mockStatic(GameMessageManager.class);
        messageHelper = mockStatic(MessageHelper.class);
        autoPing = mockStatic(AutoPingMetadataManager.class);
        discordChannels = mockStatic(DiscordChannelUtility.class, RETURNS_DEEP_STUBS);
        gameMessages
                .when(() -> GameMessageManager.getOne(
                        game.getName(),
                        GameMessageType.STRATEGY_CARD,
                        StrategyCardMessageService.getKey(game.getRound(), WARFARE)))
                .thenReturn(Optional.of(cardMessage()));

        holder.addFollowedSC(WARFARE);
        game.updateActivePlayer(active);
        autoPing.clearInvocations();
    }

    @AfterEach
    void closeMocks() {
        discordChannels.close();
        autoPing.close();
        messageHelper.close();
        gameMessages.close();
    }

    // The reported case: follows pressed inside the card's thread never reach the tracked message's reaction list,
    // so only the followed cards say that everyone is done.
    @Test
    void lastFollowAnnouncesAndResumesPingsWithoutTrackedReactions() {
        StrategyCardCompletionService.pausePingsUntilAllReact(game, WARFARE);

        active.addFollowedSC(WARFARE, null, false);
        assertThat(game.isTemporaryPingDisable()).isTrue();
        verifyAnnouncements(0);

        third.addFollowedSC(WARFARE, null, false);
        assertThat(game.isTemporaryPingDisable()).isFalse();
        verifyAnnouncements(1);
        verifyActivePlayerPings(1);
        autoPing.verify(() -> AutoPingMetadataManager.setupAutoPing(game.getName()));
    }

    @Test
    void trackedReactionsAfterTheLastFollowDoNotAnnounceAgain() {
        StrategyCardCompletionService.pausePingsUntilAllReact(game, WARFARE);
        everyoneFollows();

        StrategyCardCompletionService.complete(game, cardMessage());

        verifyAnnouncements(1);
        verifyActivePlayerPings(1);
    }

    @Test
    void withoutARequestTheCardIsAnnouncedButNobodyIsPinged() {
        everyoneFollows();

        verifyAnnouncements(1);
        verifyActivePlayerPings(0);
    }

    @Test
    void pingsDisabledByHandStayDisabled() {
        game.setTemporaryPingDisable(true);
        StrategyCardCompletionService.pausePingsUntilAllReact(game, WARFARE);

        everyoneFollows();

        assertThat(game.isTemporaryPingDisable()).isTrue();
        verifyActivePlayerPings(0);
    }

    @Test
    void pingsStayPausedUntilEveryRequestedCardIsDone() {
        StrategyCardCompletionService.pausePingsUntilAllReact(game, WARFARE);
        StrategyCardCompletionService.pausePingsUntilAllReact(game, 7);

        everyoneFollows();
        assertThat(game.isTemporaryPingDisable()).isTrue();

        List.of(holder, active, third).forEach(player -> player.addFollowedSC(7, null, false));
        assertThat(game.isTemporaryPingDisable()).isFalse();
        verifyActivePlayerPings(1);
    }

    @Test
    void turnChangeForgetsThePause() {
        StrategyCardCompletionService.pausePingsUntilAllReact(game, WARFARE);
        game.updateActivePlayer(third);

        everyoneFollows();

        verifyActivePlayerPings(0);
    }

    // The follow cron saves the game before it posts anything, so the state must change at once and the posts wait.
    @Test
    void deferredSenderChangesStateBeforePosting() {
        StrategyCardCompletionService.pausePingsUntilAllReact(game, WARFARE);
        active.addFollowedSC(WARFARE);
        third.addFollowedSC(WARFARE);
        List<Runnable> afterSave = new ArrayList<>();

        StrategyCardCompletionService.completeIfEveryoneFollowed(game, WARFARE, afterSave::add);

        assertThat(game.isTemporaryPingDisable()).isFalse();
        verifyAnnouncements(0);
        verifyActivePlayerPings(0);
        afterSave.forEach(Runnable::run);
        verifyAnnouncements(1);
        verifyActivePlayerPings(1);
    }

    private void everyoneFollows() {
        active.addFollowedSC(WARFARE, null, false);
        third.addFollowedSC(WARFARE, null, false);
    }

    private void verifyAnnouncements(int count) {
        discordChannels.verify(() -> DiscordChannelUtility.retrieveThreadChannelById(any(), anyString()), times(count));
    }

    private void verifyActivePlayerPings(int count) {
        messageHelper.verify(
                () -> MessageHelper.sendMessageToCorrectChannel(
                        any(), argThat(msg -> msg.build(game).contains("all players have reacted"))),
                count == 0 ? never() : times(count));
    }

    private GameMessage cardMessage() {
        return new GameMessage(
                CARD_MESSAGE_ID,
                GameMessageType.STRATEGY_CARD,
                0L,
                StrategyCardMessageService.getKey(game.getRound(), WARFARE));
    }

    private Player seat(String userId, String faction, String color) {
        Player player = game.addPlayer(userId, userId);
        player.setFaction(game, faction);
        player.setColor(color);
        return player;
    }
}
