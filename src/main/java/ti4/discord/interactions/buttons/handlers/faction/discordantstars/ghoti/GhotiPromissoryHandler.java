package ti4.discord.interactions.buttons.handlers.faction.discordantstars.ghoti;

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
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.message.MessageHelper;

@UtilityClass
public class GhotiPromissoryHandler {
    public static final String NOTE = "dspnghot";

    public static void offerAtTurnStart(Player player) {
        if (!player.hasPlayablePromissoryInHand(NOTE)
                || player.getPromissoryNotesInPlayArea().contains(NOTE)) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged() + ", you may play _Ghoti Relay_ at the start of your turn.",
                List.of(
                        Buttons.green(player.factionButtonChecker() + "resolvePNPlay_" + NOTE, "Play Ghoti Relay"),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    public static void offerSystems(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.playerHasShipsInSystem(player, tile)) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "ghotiRelayProduce_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        buttons.add(Buttons.DONE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", select a system containing your ships to produce up to 2 ships using _Ghoti Relay_.",
                buttons);
    }

    @ButtonHandler("ghotiRelayProduce_")
    public static void produce(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.replace("ghotiRelayProduce_", ""));
        if (tile == null || !FoWHelper.playerHasShipsInSystem(player, tile)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "You no longer have ships in that system.");
            return;
        }
        List<Button> buttons = Helper.getPlaceUnitButtons(event, player, game, tile, "sling", "place");
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", produce up to 2 ships in "
                        + tile.getRepresentationForButtons(game, player) + " using _Ghoti Relay_.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }
}
