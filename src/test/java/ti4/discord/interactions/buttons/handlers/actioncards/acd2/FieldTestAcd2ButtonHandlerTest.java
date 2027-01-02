package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class FieldTestAcd2ButtonHandlerTest extends BaseTi4Test {

    @Test
    void techTypeButtonsHaveReadableLabelsColorsAndEmojis() {
        Game game = new Game();
        Player player = new Player("user", "name", game);
        List<Button> sent = new ArrayList<>();

        try (MockedStatic<ButtonHelper> buttonHelper = mockStatic(ButtonHelper.class);
                MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            messages.when(() -> MessageHelper.sendMessageToChannelWithButtons(any(), anyString(), any()))
                    .thenAnswer(call -> sent.addAll(call.getArgument(2)));

            FieldTestAcd2ButtonHandler.resolveFieldTest(player, game, mock(ButtonInteractionEvent.class));
        }

        List<Button> types = sent.subList(0, 5);
        assertThat(types)
                .extracting(Button::getLabel)
                .containsExactly(
                        "Propulsion Technologies",
                        "Biotic Technologies",
                        "Cybernetic Technologies",
                        "Warfare Technologies",
                        "Unit Upgrade Technologies");
        assertThat(types)
                .extracting(Button::getStyle)
                .containsExactly(
                        ButtonStyle.PRIMARY,
                        ButtonStyle.SUCCESS,
                        ButtonStyle.SECONDARY,
                        ButtonStyle.DANGER,
                        ButtonStyle.SECONDARY);
        assertThat(types).allSatisfy(button -> assertThat(button.getEmoji()).isNotNull());
        assertThat(types.getLast().getCustomId()).endsWith("fieldTestType_UNITUPGRADE");
    }
}
