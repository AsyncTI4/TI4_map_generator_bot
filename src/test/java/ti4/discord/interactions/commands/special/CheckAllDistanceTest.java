package ti4.discord.interactions.commands.special;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class CheckAllDistanceTest extends BaseTi4Test {

    // The mocked MessageHelper never sends the file, so it stays in the working directory.
    @AfterEach
    void deleteTheFile() throws IOException {
        Files.deleteIfExists(Path.of("distances.csv"));
    }

    @Test
    void isRefusedForPlayersInFogOfWar() {
        runInFog(false);
    }

    @Test
    void worksForTheGmInTheGmRoom() {
        runInFog(true);
    }

    private static void runInFog(boolean gmInGmRoom) {
        Game game = new Game();
        game.setFowMode(true);
        CheckAllDistance command = spy(new CheckAllDistance());
        doReturn(game).when(command).getGame();
        doReturn(mock(Player.class)).when(command).getPlayer();
        SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class);
        when(event.getOption(eq(Constants.MAX_DISTANCE), anyInt(), any())).thenReturn(10);

        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class);
                MockedStatic<FoWHelper> fog = mockStatic(FoWHelper.class, CALLS_REAL_METHODS)) {
            fog.when(() -> FoWHelper.isGameMasterInGmRoom(game, event)).thenReturn(gmInGmRoom);
            command.execute(event);

            messages.verify(() -> MessageHelper.replyToMessage(any(), anyString()), times(gmInGmRoom ? 0 : 1));
            messages.verify(() -> MessageHelper.sendFileToChannel(any(), any(File.class)), times(gmInGmRoom ? 1 : 0));
        }
    }
}
