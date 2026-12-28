package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class KolleccPromissoryButtonsTest extends BaseTi4Test {

    // The buttons are posted in the shared actions channel, so without an owner anyone could take the look.
    @Test
    @SuppressWarnings("unchecked")
    void aiSurveyLooksBelongToThePlayerWhoPlayedIt() {
        Game game = new Game();
        Player player = game.addPlayer("1", "Player");
        player.setFaction("sol");

        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            ButtonHelperFactionSpecific.offerKolleccPNButtons(game, player);

            ArgumentCaptor<List<Button>> buttons = ArgumentCaptor.forClass(List.class);
            messages.verify(() -> MessageHelper.sendMessageToChannelWithButtons(any(), anyString(), buttons.capture()));
            assertThat(buttons.getValue())
                    .extracting(Button::getCustomId)
                    .contains("FFCC_sol_explore_look_All", "FFCC_sol_relic_look_top");
        }
    }
}
