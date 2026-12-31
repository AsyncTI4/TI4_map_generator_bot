package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;

@UtilityClass
public class AsynchronousLeviesHandler {
    private static final String SYSTEM = "asynchronousLeviesSystem_";

    public static void offer(Game game, Player player) {
        if (game == null || !player.hasTech("resnomg")) return;
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Spacedock)) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + SYSTEM + tile.getPosition(),
                    "Produce in " + tile.getRepresentationForButtons(game, player)));
        }
        if (buttons.isEmpty()) return;
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", you may use _Asynchronous Levies_ to produce 1 unit in a system containing your space dock.",
                buttons);
    }

    @ButtonHandler(SYSTEM)
    public static void selectSystem(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.substring(SYSTEM.length()));
        if (tile == null
                || !player.hasTech("resnomg")
                || !ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Spacedock)
                        .contains(tile)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        String prefix = player.factionButtonChecker() + "placeOneNDone_dontskip_";
        List<Button> buttons =
                Helper.getPlaceUnitButtons(event, player, game, tile, "asynchronousLevies", "placeOneNDone_dontskip")
                        .stream()
                        .filter(button -> button.getCustomId() != null
                                && button.getCustomId().startsWith(prefix))
                        .filter(button ->
                                !button.getCustomId().substring(prefix.length()).startsWith("2"))
                        .toList();
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + ", choose 1 unit to produce with _Asynchronous Levies_. You must pay its cost.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }
}
