package ti4.discord.interactions.commands.fow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.FoWHelper;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class CheckChannelsTest extends BaseTi4Test {

    @Test
    void playersSeeNamesWithoutFactions() {
        assertThat(outputFor(false)).contains("Alice").doesNotContain(identity());
    }

    @Test
    void theGmSeesFactionsInTheGmRoom() {
        assertThat(outputFor(true)).contains("Alice").contains(identity());
    }

    private static String identity() {
        return seat(fogGame()).getFactionEmojiOrColor();
    }

    private static String outputFor(boolean gm) {
        CheckChannels command = spy(new CheckChannels());
        doReturn(fogGame()).when(command).getGame();
        ArgumentCaptor<String> output = ArgumentCaptor.forClass(String.class);

        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class);
                MockedStatic<FoWHelper> fog = mockStatic(FoWHelper.class, CALLS_REAL_METHODS)) {
            SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class);
            fog.when(() -> FoWHelper.isPrivateGame(event)).thenReturn(false);
            fog.when(() -> FoWHelper.isGameMasterInGmRoom(any(), any())).thenReturn(gm);
            command.execute(event);
            messages.verify(
                    () -> MessageHelper.sendMessageToChannelWithButtons(any(), output.capture(), any(List.class)));
        }
        return output.getValue();
    }

    private static Game fogGame() {
        Game game = new Game();
        game.newGameSetup();
        game.setName("fow1");
        game.setFowMode(true);
        seat(game);
        return game;
    }

    private static Player seat(Game game) {
        Player player = game.addPlayer("alice", "Alice");
        player.setFaction("arborec");
        player.setColor("green");
        return player;
    }
}
