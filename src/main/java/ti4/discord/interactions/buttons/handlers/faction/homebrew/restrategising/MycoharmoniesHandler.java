package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.Comparator;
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
import ti4.helpers.NewStuffHelper;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class MycoharmoniesHandler {
    private static final String TECH = "resarby";
    private static final String SELECT = "mycoharmoniesSystem_";

    public static void offer(Game game, Player player) {
        if (!player.hasTech(TECH)) return;
        NewStuffHelper.sendPaginated(
                player.getCardsInfoThread(),
                player.getRepresentation()
                        + ", you may use _Mycoharmonies_ to resolve PRODUCTION in a system containing your ground forces.",
                systemButtons(game, player),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + SELECT);
    }

    private static List<Tile> eligibleSystems(Game game, Player player) {
        return ButtonHelper.getTilesOfUnitsWithProduction(player, game).stream()
                .filter(tile -> tile.containsPlayersUnitsWithModelCondition(player, UnitModel::getIsGroundForce))
                .filter(tile -> Helper.getProductionValue(player, game, tile, false) > 0)
                .sorted(Comparator.comparing(Tile::getPosition))
                .toList();
    }

    private static List<Button> systemButtons(Game game, Player player) {
        return eligibleSystems(game, player).stream()
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + SELECT + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player),
                        FactionEmojis.Arborec))
                .toList();
    }

    @ButtonHandler(SELECT)
    public static void selectSystem(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                player.getRepresentationNoPing() + ", choose a system for _Mycoharmonies_ or decline.",
                () -> systemButtons(game, player),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + SELECT)) return;
        Tile tile = game.getTileByPosition(buttonID.substring(SELECT.length()));
        if (!player.hasTech(TECH)
                || tile == null
                || !eligibleSystems(game, player).contains(tile)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "That system is no longer eligible for _Mycoharmonies_.");
            return;
        }
        List<Button> buttons = Helper.getPlaceUnitButtons(event, player, game, tile, "mycoharmonies", "place");
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + " is using _Mycoharmonies_ to resolve PRODUCTION in "
                        + tile.getRepresentationForButtons(game, player) + ". PRODUCTION value: "
                        + Helper.getProductionValue(player, game, tile, false) + ".",
                buttons);
        ButtonHelper.deleteMessage(event);
    }
}
