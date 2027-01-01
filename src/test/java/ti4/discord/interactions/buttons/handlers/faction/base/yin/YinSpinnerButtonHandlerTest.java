package ti4.discord.interactions.buttons.handlers.faction.base.yin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import java.util.HashSet;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Helper;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class YinSpinnerButtonHandlerTest extends BaseTi4Test {

    // Yin Spinner is pressed on the production message, before Done Producing Units adds up the cost.
    @Test
    void unitsAlreadyProducedStayOnTheBill() {
        Game game = new Game();
        game.newGameSetup();
        game.setName("yin-spinner-test");
        Player yin = game.addPlayer("yinUser", "Yin Player");
        yin.setFaction(game, "yin");
        yin.setColor("red");
        yin.setUnitsOwned(new HashSet<>(Mapper.getFaction("yin").getUnits()));
        game.setTile(new Tile("03", "101"));
        yin.addPlanet("darien");
        yin.produceUnit("fs_101_space");
        int costBefore = Helper.calculateCostOfProducedUnits(yin, game, true);
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);

        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            YinSpinnerButtonHandler.startYinSpinner(event, yin, game);

            ArgumentCaptor<List<Button>> buttons = ArgumentCaptor.captor();
            messages.verify(() -> MessageHelper.sendMessageToChannelWithButtons(
                    any(MessageChannel.class), anyString(), buttons.capture()));
            assertThat(buttons.getValue())
                    .extracting(Button::getCustomId)
                    .anyMatch(id -> id.endsWith("placeOneNDone_skipbuild_2gf_darien"));
        }

        assertThat(costBefore).isEqualTo(8);
        assertThat(Helper.calculateCostOfProducedUnits(yin, game, true)).isEqualTo(costBefore);
        assertThat(yin.getCurrentProducedUnits()).containsOnlyKeys("fs_101_space");
    }
}
