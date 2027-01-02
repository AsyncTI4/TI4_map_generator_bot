package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.testUtils.BaseTi4Test;

/**
 * Queue announcements go to the player's channel and are repeated in the Imperial thread. When Imperial
 * is resolved from an agenda (Galactic Crisis Pact) no Imperial thread exists, and the announcement must
 * not land in the player's channel a second time: it pings.
 */
class QueuedSecretDrawsAnnouncementTest extends BaseTi4Test {

    private static final String QUEUE = "queueToDrawSOs";
    private static final String BLOCKERS = "potentialBlockers";

    private final List<String> sent = new ArrayList<>();
    private Game game;
    private Player sol;
    private MockedStatic<MessageHelper> messageHelper;
    private MockedStatic<ButtonHelper> buttonHelper;
    private MockedStatic<SecretObjectiveInfoService> secretObjectiveInfoService;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        sol = addPlayer("sol", "blue");
        addPlayer("hacan", "green");
        addPlayer("jolnar", "red");
        // In the agenda phase the speaker stands in for the Imperial holder.
        game.setPhaseOfGame("agenda");
        game.setSpeaker(sol);

        messageHelper = mockStatic(MessageHelper.class);
        messageHelper
                .when(() -> MessageHelper.sendMessageToChannel(any(), anyString()))
                .thenAnswer(call -> sent.add(call.getArgument(1)));
        messageHelper
                .when(() ->
                        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(any(), anyString(), any(), any(), any()))
                .thenAnswer(call -> sent.add(call.getArgument(1)));
        buttonHelper = mockStatic(ButtonHelper.class, CALLS_REAL_METHODS);
        secretObjectiveInfoService = mockStatic(SecretObjectiveInfoService.class);
    }

    @AfterEach
    void closeMocks() {
        secretObjectiveInfoService.close();
        buttonHelper.close();
        messageHelper.close();
    }

    @Test
    void blockerIsAnnouncedOnceWhenThereIsNoImperialThread() {
        imperialThreadIs(null);
        game.setStoredValue(QUEUE, "jolnar*");
        game.setStoredValue(BLOCKERS, "hacan*");

        Helper.resolveQueue(game).announce();

        assertThat(sent).filteredOn(message -> message.contains("waiting on")).hasSize(1);
    }

    @Test
    void queuedDrawIsAnnouncedOnceWhenThereIsNoImperialThread() {
        imperialThreadIs(null);
        game.setStoredValue(QUEUE, "sol*");

        Helper.resolveQueue(game).announce();

        assertThat(sent)
                .filteredOn(message -> message.contains("drew their queued secret objective"))
                .hasSize(1);
    }

    @Test
    void blockerIsAlsoAnnouncedInTheImperialThreadWhenOneExists() {
        imperialThreadIs(mock(ThreadChannel.class));
        game.setStoredValue(QUEUE, "jolnar*");
        game.setStoredValue(BLOCKERS, "hacan*");

        Helper.resolveQueue(game).announce();

        assertThat(sent).filteredOn(message -> message.contains("waiting on")).hasSize(2);
    }

    private void imperialThreadIs(ThreadChannel thread) {
        buttonHelper
                .when(() -> ButtonHelper.getRightStratThread(any(), anyString()))
                .thenReturn(thread);
    }

    private Player addPlayer(String faction, String color) {
        Player player = game.addPlayer(faction + "-id", faction);
        player.setFaction(faction);
        player.setColor(color);
        return player;
    }
}
