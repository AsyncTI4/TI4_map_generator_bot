package ti4.service.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class PhoenixStandardButtonTest extends BaseTi4Test {

    // The button offers only units in the place where the combat happened: not the infantry on the planet below.
    @Test
    void offersOnlyTheUnitsThatTookPart() {
        Game game = new Game();
        game.setName("galvanize");
        Player bastion = game.addPlayer("bastion-user", "bastion-user");
        bastion.setFaction("bastion");
        bastion.setColor("red");
        Tile tile = new Tile("26", "101");
        game.setTile(tile);
        tile.getSpaceUnitHolder().addUnit(Units.getUnitKey(UnitType.Cruiser, bastion.getColorID()), 1);
        tile.getUnitHolders().get("lodor").addUnit(Units.getUnitKey(UnitType.Infantry, bastion.getColorID()), 1);
        String id =
                GalvanizeService.phoenixStandardButton(bastion, tile, "space").getCustomId();
        assertThat(id).isEqualTo("FFCC_bastion_phoenixStandard_101_space");

        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            GalvanizeService.offerPhoenixStandard(
                    mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS),
                    bastion,
                    game,
                    id.replace("FFCC_bastion_", ""));

            ArgumentCaptor<List<Button>> buttons = ArgumentCaptor.captor();
            messages.verify(() -> MessageHelper.sendMessageToCorrectChannelWithButtons(
                    eq(bastion), any(Msg.class), buttons.capture()));
            assertThat(buttons.getValue())
                    .extracting(Button::getCustomId)
                    .containsExactly("FFCC_bastion_galvanize_101_ca_space", "deleteButtons");
        }
    }
}
