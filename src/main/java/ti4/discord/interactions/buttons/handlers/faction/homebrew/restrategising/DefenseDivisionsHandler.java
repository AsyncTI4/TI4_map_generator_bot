package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.math.NumberUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ComponentActionHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;
import ti4.service.unit.RemoveUnitService.RemovedUnit;

@UtilityClass
public class DefenseDivisionsHandler {
    private static final String STORED = "defenseDivisions_";
    private static final String SOURCE = "defenseDivisionsSource_";
    private static final String SHIP = "defenseDivisionsShip_";
    private static final String DESTINATION = "defenseDivisionsDestination_";
    private static final String DONE = "defenseDivisionsDone";
    private static final String CANCEL = "defenseDivisionsCancel";

    public static void start(GenericInteractionCreateEvent event, Game game, Player player) {
        if (!game.getStoredValue(STORED + player.getFaction()).isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", finish the previous _Defense Divisions_ selection first.");
            return;
        }
        NewStuffHelper.sendPaginated(
                player.getCorrectChannel(),
                sourceMessage(player),
                sourceButtons(game, player),
                List.of(Buttons.red(player.factionButtonChecker() + CANCEL, "Cancel")),
                player.factionButtonChecker() + SOURCE);
    }

    private static String sourceMessage(Player player) {
        return player.getRepresentation()
                + ", choose a system containing your units with PRODUCTION for _Defense Divisions_.";
    }

    private static boolean hasUnitWithProduction(Game game, Player player, Tile tile) {
        return tile.getUnitHolders().values().stream()
                .anyMatch(holder -> holder.getUnitKeysForPlayer(player).stream()
                        .anyMatch(key -> Helper.getProductionValueOfUnit(player, game, tile, holder, key) > 0));
    }

    private static List<Tile> productionSystems(Game game, Player player) {
        return game.getTileMap().values().stream()
                .filter(tile -> hasUnitWithProduction(game, player, tile))
                .sorted(Comparator.comparing(Tile::getPosition))
                .toList();
    }

    private static List<Button> sourceButtons(Game game, Player player) {
        return productionSystems(game, player).stream()
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + SOURCE + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
    }

    @ButtonHandler(SOURCE)
    public static void chooseSource(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                sourceMessage(player),
                () -> sourceButtons(game, player),
                List.of(Buttons.red(player.factionButtonChecker() + CANCEL, "Cancel")),
                player.factionButtonChecker() + SOURCE)) return;
        Tile tile = game.getTileByPosition(buttonID.substring(SOURCE.length()));
        if (tile == null
                || !hasUnitWithProduction(game, player, tile)
                || !game.getStoredValue(STORED + player.getFaction()).isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "That system is no longer available for _Defense Divisions_.");
            return;
        }
        game.setStoredValue(STORED + player.getFaction(), tile.getPosition());
        offerShips(game, player, tile);
        ButtonHelper.deleteMessage(event);
    }

    private static void offerShips(Game game, Player player, Tile tile) {
        String[] selected = selection(game, player);
        List<Button> pinned = new ArrayList<>();
        if (selected.length > 1)
            pinned.add(Buttons.green(player.factionButtonChecker() + DONE, "Done Selecting Ships"));
        pinned.add(Buttons.red(player.factionButtonChecker() + CANCEL, "Cancel"));
        NewStuffHelper.sendPaginated(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + ", choose 1 or 2 of your ships to remove from "
                        + tile.getRepresentationForButtons(game, player) + " using _Defense Divisions_.",
                shipButtons(game, player, tile),
                pinned,
                player.factionButtonChecker() + SHIP);
    }

    private static List<Button> shipButtons(Game game, Player player, Tile tile) {
        List<Button> buttons = new ArrayList<>();
        UnitHolder space = tile.getSpaceUnitHolder();
        for (UnitKey key : space.getUnitKeysForPlayer(player)) {
            UnitModel model = player.getUnitFromUnitKey(key);
            if (model == null || !model.getIsShip()) continue;
            for (UnitState state : space.getNonZeroUnitStates(key)) {
                String description = state == UnitState.none ? "" : " (" + state.humanDescr() + ")";
                buttons.add(Buttons.gray(
                        player.factionButtonChecker() + SHIP + key.asyncID() + "|" + state.ordinal(),
                        "Remove " + model.getName() + description,
                        key.unitEmoji()));
            }
        }
        return buttons;
    }

    @ButtonHandler(SHIP)
    public static void removeShip(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] selected = selection(game, player);
        Tile tile = selected.length == 0 ? null : game.getTileByPosition(selected[0]);
        if (tile == null || selected.length > 2) return;
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                player.getRepresentationNoPing() + ", choose a ship to remove.",
                () -> shipButtons(game, player, tile),
                shipPinnedButtons(player, selected.length),
                player.factionButtonChecker() + SHIP)) return;
        String[] parts = buttonID.substring(SHIP.length()).split("\\|", 2);
        UnitKey key = parts.length == 2 ? Units.getUnitKey(parts[0], player.getColorID()) : null;
        int stateIndex = parts.length == 2 ? NumberUtils.toInt(parts[1], -1) : -1;
        UnitHolder space = tile.getSpaceUnitHolder();
        UnitModel model = key == null ? null : player.getUnitFromUnitKey(key);
        if (model == null
                || !model.getIsShip()
                || stateIndex < 0
                || stateIndex >= UnitState.values().length
                || space.getUnitCountForState(key, UnitState.values()[stateIndex]) < 1) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That ship is no longer available.");
            return;
        }
        List<RemovedUnit> removed = RemoveUnitService.removeUnit(
                event, tile, game, player, space, key.unitType(), 1, UnitState.values()[stateIndex]);
        if (removed.isEmpty()) return;
        int actualState = removed.getFirst().states().indexOf(1);
        game.setStoredValue(
                STORED + player.getFaction(), String.join("|", selected) + "|" + key.asyncID() + "." + actualState);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " removed 1 " + model.getName() + " from " + tile.getRepresentationForButtons(game, player)
                        + " using _Defense Divisions_.");
        ButtonHelper.deleteMessage(event);
        if (selected.length == 2) offerDestinations(game, player);
        else offerShips(game, player, tile);
    }

    private static List<Button> shipPinnedButtons(Player player, int selectionLength) {
        List<Button> buttons = new ArrayList<>();
        if (selectionLength > 1)
            buttons.add(Buttons.green(player.factionButtonChecker() + DONE, "Done Selecting Ships"));
        buttons.add(Buttons.red(player.factionButtonChecker() + CANCEL, "Cancel"));
        return buttons;
    }

    @ButtonHandler(DONE)
    public static void finishSelecting(Game game, Player player, ButtonInteractionEvent event) {
        if (selection(game, player).length < 2) return;
        offerDestinations(game, player);
        ButtonHelper.deleteMessage(event);
    }

    private static String[] selection(Game game, Player player) {
        String value = game.getStoredValue(STORED + player.getFaction());
        return value.isEmpty() ? new String[0] : value.split("\\|");
    }

    private static boolean hasOtherPlayersShips(Game game, Player player, Tile tile) {
        return game.getPlayers().values().stream()
                .filter(other -> other != player)
                .anyMatch(other -> FoWHelper.playerHasActualShipsInSystem(other, tile));
    }

    private static List<Button> destinationButtons(Game game, Player player) {
        String[] selected = selection(game, player);
        if (selected.length < 2) return List.of();
        return productionSystems(game, player).stream()
                .filter(tile -> !tile.getPosition().equals(selected[0]) && !hasOtherPlayersShips(game, player, tile))
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + DESTINATION + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
    }

    private static void offerDestinations(Game game, Player player) {
        NewStuffHelper.sendPaginated(
                player.getCorrectChannel(),
                destinationMessage(player),
                destinationButtons(game, player),
                List.of(Buttons.red(player.factionButtonChecker() + CANCEL, "Cancel and Return Ships")),
                player.factionButtonChecker() + DESTINATION);
    }

    private static String destinationMessage(Player player) {
        return player.getRepresentationNoPing()
                + ", choose another system containing your units with PRODUCTION and no other players' ships.";
    }

    @ButtonHandler(DESTINATION)
    public static void placeShips(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                destinationMessage(player),
                () -> destinationButtons(game, player),
                List.of(Buttons.red(player.factionButtonChecker() + CANCEL, "Cancel and Return Ships")),
                player.factionButtonChecker() + DESTINATION)) return;
        String[] selected = selection(game, player);
        Tile tile = game.getTileByPosition(buttonID.substring(DESTINATION.length()));
        if (selected.length < 2
                || tile == null
                || tile.getPosition().equals(selected[0])
                || !hasUnitWithProduction(game, player, tile)
                || hasOtherPlayersShips(game, player, tile)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "That system is no longer eligible for _Defense Divisions_.");
            return;
        }
        restoreShips(event, game, player, tile, selected);
        game.removeStoredValue(STORED + player.getFaction());
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + " placed " + (selected.length - 1) + " ship(s) in "
                        + tile.getRepresentationForButtons(game, player)
                        + " using _Defense Divisions_.");
        ButtonHelper.deleteMessage(event);
        ComponentActionHelper.serveNextComponentActionButtons(event, game, player);
    }

    @ButtonHandler(CANCEL)
    public static void cancel(Game game, Player player, ButtonInteractionEvent event) {
        String[] selected = selection(game, player);
        Tile source = selected.length == 0 ? null : game.getTileByPosition(selected[0]);
        if (selected.length > 1 && source == null) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "The original system is no longer available.");
            return;
        }
        if (selected.length > 1) {
            restoreShips(event, game, player, source, selected);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing()
                            + " returned the removed ships to " + source.getRepresentationForButtons(game, player)
                            + " after canceling _Defense Divisions_.");
        }
        game.removeStoredValue(STORED + player.getFaction());
        ButtonHelper.deleteMessage(event);
        ComponentActionHelper.serveNextComponentActionButtons(event, game, player);
    }

    private static void restoreShips(
            GenericInteractionCreateEvent event, Game game, Player player, Tile tile, String[] selected) {
        List<RemovedUnit> units = new ArrayList<>();
        for (int i = 1; i < selected.length; i++) {
            String[] parts = selected[i].split("\\.", 2);
            UnitKey key = Units.getUnitKey(parts[0], player.getColorID());
            List<Integer> states = UnitState.emptyList();
            states.set(Integer.parseInt(parts[1]), 1);
            units.add(new RemovedUnit(key, tile, tile.getSpaceUnitHolder(), states));
        }
        AddUnitService.addUnits(event, tile, game, player.getColor(), units);
    }
}
