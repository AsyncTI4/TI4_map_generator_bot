package ti4.discord.interactions.buttons.handlers.faction.discordantstars.ghoti;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;
import ti4.service.unit.RemoveUnitService.RemovedUnit;

@UtilityClass
public class GhotiUnitHandler {
    public static void offerMechPlacement(Game game, Player player, Tile source, Map<String, Integer> producedUnits) {
        if (source == null || source != player.getHomeSystemTile() || !player.hasUnit("ghoti_mech")) return;
        boolean producedShip = producedUnits.entrySet().stream().anyMatch(entry -> {
            if (entry.getValue() <= 0) return false;
            UnitKey key = Mapper.getUnitKey(AliasHandler.resolveUnit(entry.getKey()), player.getColorID());
            UnitModel unit = key == null ? null : player.getUnitFromUnitKey(key);
            return unit != null && unit.getIsShip();
        });
        if (!producedShip) return;
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (hasUnblockadedMech(game, player, tile)) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "ghotiMechSystem_" + source.getPosition() + "_"
                                + tile.getPosition(),
                        "Place 1 Ship in " + tile.getRepresentationForButtons(game, player)));
            }
        }
        if (buttons.isEmpty()) return;
        buttons.add(Buttons.DONE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", when producing ships in your home system, each of your unblockaded _Tioleombp_ mechs may place 1 of those ships in its system. Select a system for each ship you wish to place.",
                buttons);
    }

    private static boolean hasUnblockadedMech(Game game, Player player, Tile tile) {
        if (tile.getUnitHolders().values().stream().noneMatch(holder -> holder.getUnitCount(UnitType.Mech, player) > 0))
            return false;
        for (UnitKey key : tile.getSpaceUnitHolder().getUnitKeys()) {
            if (player.unitBelongsToPlayer(key) || tile.getSpaceUnitHolder().getUnitCount(key) < 1) continue;
            Player other = game.getPlayerFromColorOrFaction(key.getColor());
            UnitModel unit = other == null ? null : other.getUnitFromUnitKey(key);
            if (unit != null && unit.getIsShip()) return false;
        }
        return true;
    }

    @ButtonHandler("ghotiMechSystem_")
    public static void selectSystem(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("ghotiMechSystem_", "").split("_");
        Tile source = game.getTileByPosition(parts[0]);
        Tile destination = game.getTileByPosition(parts[1]);
        if (source == null || destination == null || !hasUnblockadedMech(game, player, destination)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "That mech is no longer available or is blockaded.");
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (UnitKey key : source.getSpaceUnitHolder().getUnitKeys()) {
            if (!player.unitBelongsToPlayer(key) || source.getSpaceUnitHolder().getUnitCount(key) < 1) continue;
            UnitModel unit = player.getUnitFromUnitKey(key);
            if (unit == null || !unit.getIsShip()) continue;
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "ghotiMechShip_" + parts[0] + "_" + parts[1] + "_" + key.asyncID(),
                    "Place " + unit.getName(),
                    unit.getUnitEmoji()));
        }
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", select 1 ship you just produced to place in "
                        + destination.getRepresentationForButtons(game, player) + " with _Tioleombp_.",
                buttons);
    }

    @ButtonHandler("ghotiMechShip_")
    public static void placeShip(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("ghotiMechShip_", "").split("_");
        Tile source = game.getTileByPosition(parts[0]);
        Tile destination = game.getTileByPosition(parts[1]);
        UnitKey key = Mapper.getUnitKey(parts[2], player.getColorID());
        UnitModel unit = key == null ? null : player.getUnitFromUnitKey(key);
        if (source == null
                || destination == null
                || unit == null
                || !unit.getIsShip()
                || source.getSpaceUnitHolder().getUnitCount(key) < 1
                || !hasUnblockadedMech(game, player, destination)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That ship or mech is no longer available.");
            return;
        }
        List<RemovedUnit> removed = RemoveUnitService.removeUnit(
                event, source, game, player, source.getSpaceUnitHolder(), key.unitType(), 1, UnitState.none);
        AddUnitService.addUnits(
                event,
                destination,
                game,
                player.getColor(),
                removed.stream()
                        .map(unitRemoved -> unitRemoved.onUnitHolder(destination, "space"))
                        .toList());
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " placed 1 " + unit.getName() + " in "
                        + destination.getRepresentationForButtons(game, player) + " using _Tioleombp_.");
        ButtonHelper.deleteMessage(event);
    }
}
