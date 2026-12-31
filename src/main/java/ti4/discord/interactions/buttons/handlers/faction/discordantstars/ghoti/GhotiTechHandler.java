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
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class GhotiTechHandler {
    private static final String FIRST_PAYMENT = "placeOneNDone_dontskipparallelfirst_";

    public static void offerParallelProduction(Game game, Player player) {
        if (!player.hasTech("dsghoty")) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", you may use _Parallel Production_ to produce 1 ship in each of up to 2 different systems containing your ships and command token. Resolve this **AFTER** paying for your current production for best results.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "parallelProductionStart",
                                "Use Parallel Production",
                                FactionEmojis.ghoti),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    @ButtonHandler("parallelProductionStart")
    public static void start(Game game, Player player, ButtonInteractionEvent event) {
        offerSystems(game, player, "none");
        ButtonHelper.deleteMessage(event);
    }

    public static void offerSecondSystem(Game game, Player player, String paymentContext) {
        if (!paymentContext.startsWith(FIRST_PAYMENT)) return;
        String firstPosition = paymentContext.substring(paymentContext.lastIndexOf('_') + 1);
        offerSystems(game, player, firstPosition);
    }

    private static void offerSystems(Game game, Player player, String firstPosition) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (!tile.getPosition().equals(firstPosition)
                    && CommandCounterHelper.hasCC(player, tile)
                    && FoWHelper.playerHasShipsInSystem(player, tile)) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "parallelProductionSystem_" + firstPosition + "_"
                                + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        if ("none".equals(firstPosition)) {
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", select a system to produce 1 ship using _Parallel Production_.",
                buttons);
    }

    @ButtonHandler("parallelProductionSystem_")
    public static void selectSystem(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("parallelProductionSystem_", "").split("_");
        Tile tile = game.getTileByPosition(parts[1]);
        if (tile == null
                || !CommandCounterHelper.hasCC(player, tile)
                || !FoWHelper.playerHasShipsInSystem(player, tile)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "That system no longer contains your ships and command token.");
            return;
        }
        String prefix = "placeOneNDone_dontskipparallel" + ("none".equals(parts[0]) ? "first" : "second");
        String expected = player.factionButtonChecker() + prefix + "_";
        List<Button> buttons = new ArrayList<>(Helper.getPlaceUnitButtons(event, player, game, tile, "sling", prefix));
        buttons.removeIf(button -> {
            String id = button.getCustomId();
            if (id == null || !id.startsWith(expected)) return true;
            String placement = id.substring(expected.length());
            return placement.startsWith("2") || !placement.endsWith("_" + tile.getPosition());
        });
        if ("none".equals(parts[0])) {
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        }
        MessageHelper.sendSpendSummaryToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", produce 1 ship in " + tile.getRepresentationForButtons(game, player)
                        + " using _Parallel Production_.\n> "
                        + ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile),
                buttons);
        ButtonHelper.deleteMessage(event);
    }
}
