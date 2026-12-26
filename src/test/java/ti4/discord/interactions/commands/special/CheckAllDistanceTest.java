package ti4.discord.interactions.commands.special;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;

import java.io.File;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class CheckAllDistanceTest extends BaseTi4Test {

    @Test
    void isRefusedInFogOfWar() {
        Game game = new Game();
        game.setFowMode(true);
        CheckAllDistance command = spy(new CheckAllDistance());
        doReturn(game).when(command).getGame();

        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            command.execute(mock(SlashCommandInteractionEvent.class));

            messages.verify(() -> MessageHelper.replyToMessage(any(), anyString()));
            messages.verify(() -> MessageHelper.sendFileToChannel(any(), any(File.class)), never());
        }
    }
}
