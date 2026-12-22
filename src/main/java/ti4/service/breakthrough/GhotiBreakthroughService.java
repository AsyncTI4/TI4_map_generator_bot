package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.unit.MoveUnitService;

public final class GhotiBreakthroughService {
    private GhotiBreakthroughService() {}

    public static Button passButton(Player player) {
        return Buttons.gray(
                player.factionButtonChecker() + "ghotiBtUse", "Use Cult of the All-Mother", FactionEmojis.ghoti);
    }

    @ButtonHandler("ghotiBtUse")
    public static void use(ButtonInteractionEvent event, Game game, Player player) {
        if (!player.hasReadyBreakthrough("ghotibt")) {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "_Cult of the All-Mother_ is not ready.");
            return;
        }
        BreakthroughCommandHelper.exhaustBreakthrough(player, "ghotibt");
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose an effect of _Cult of the All-Mother_:",
                List.of(
                        Buttons.green(player.factionButtonChecker() + "ghotiBtChooseIngress", "Move an Ingress Token"),
                        Buttons.green(player.factionButtonChecker() + "ghotiBtChooseShip", "Move a Ship"),
                        Buttons.DONE_DELETE_BUTTONS));
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler("ghotiBtChooseIngress")
    public static void selectIngressSource(ButtonInteractionEvent event, Game game, Player player) {
        Set<String> visible = game.isFowMode()
                ? FoWHelper.getTilePositionsToShow(game, player)
                : game.getTileMap().keySet();
        List<Button> buttons = game.getTileMap().values().stream()
                .filter(tile -> visible.contains(tile.getPosition()))
                .filter(tile -> tile.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_INGRESS))
                .sorted(Comparator.comparing(Tile::getPosition))
                .map(tile -> Buttons.gray(
                        player.factionButtonChecker() + "ghotiBtIngressFrom_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "There are no visible ingress tokens to move.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), "Choose an ingress token to move:", buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("ghotiBtIngressFrom_")
    public static void selectIngressDestination(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String origin = buttonID.substring("ghotiBtIngressFrom_".length());
        Set<String> visible = game.isFowMode()
                ? FoWHelper.getTilePositionsToShow(game, player)
                : game.getTileMap().keySet();
        List<Button> buttons = game.getTileMap().values().stream()
                .filter(tile -> visible.contains(tile.getPosition())
                        && !tile.getPosition().equals(origin))
                .filter(tile ->
                        !tile.isFracture() && tile.getPlanetUnitHolders().isEmpty())
                .filter(tile ->
                        tile.getTileModel() == null || !tile.getTileModel().isHyperlane())
                .filter(tile -> !tile.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_INGRESS))
                .sorted(Comparator.comparing(Tile::getPosition))
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + "ghotiBtIngressMove_" + origin + "|" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "There are no visible eligible systems for that ingress token.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), "Choose a non-Fracture system with no planets:", buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("ghotiBtIngressMove_")
    public static void moveIngress(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("ghotiBtIngressMove_".length()).split("\\|", 2);
        Tile source = game.getTileByPosition(parts[0]);
        Tile destination = parts.length == 2 ? game.getTileByPosition(parts[1]) : null;
        if (source == null
                || destination == null
                || destination.isFracture()
                || !destination.getPlanetUnitHolders().isEmpty()
                || destination.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_INGRESS)
                || !source.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_INGRESS)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "That ingress token move is no longer available.");
            return;
        }
        source.getSpaceUnitHolder().removeToken(Constants.TOKEN_INGRESS);
        destination.addToken(Constants.TOKEN_INGRESS, Constants.SPACE);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " moved an ingress token from " + source.getRepresentationForButtons(game, player) + " to "
                        + destination.getRepresentationForButtons(game, player) + " with _Cult of the All-Mother_.");
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("ghotiBtChooseShip")
    public static void selectShipSource(ButtonInteractionEvent event, Game game, Player player) {
        List<Button> buttons = game.getTileMap().values().stream()
                .filter(tile -> FoWHelper.playerHasActualShipsInSystem(player, tile))
                .sorted(Comparator.comparing(Tile::getPosition))
                .map(tile -> Buttons.gray(
                        player.factionButtonChecker() + "ghotiBtShipFrom_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "You have no ships to move.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), "Choose a system to move a ship from:", buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("ghotiBtShipFrom_")
    public static void selectShipDestination(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String source = buttonID.substring("ghotiBtShipFrom_".length());
        List<Button> buttons = Adjacency.of(game, player).forMovement().from(source).stream()
                .map(game::getTileByPosition)
                .filter(tile -> tile != null && FoWHelper.playerHasActualShipsInSystem(player, tile))
                .filter(tile ->
                        tile.getTileModel() == null || !tile.getTileModel().isHyperlane())
                .sorted(Comparator.comparing(Tile::getPosition))
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + "ghotiBtShipTo_" + source + "|" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "There are no adjacent systems containing your ships.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), "Choose an adjacent system containing your ships:", buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("ghotiBtShipTo_")
    public static void selectShip(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("ghotiBtShipTo_".length()).split("\\|", 2);
        Tile source = game.getTileByPosition(parts[0]);
        if (source == null || parts.length != 2) return;
        UnitHolder space = source.getSpaceUnitHolder();
        List<Button> buttons = new ArrayList<>();
        for (UnitKey key : space.getUnitKeysForPlayer(player)) {
            UnitModel unit = player.getPriorityUnitByAsyncID(key.asyncID(), space);
            if (unit == null || !unit.getIsShip()) continue;
            for (UnitState state : space.getNonZeroUnitStates(key)) {
                String label =
                        "Move " + unit.getName() + (state == UnitState.none ? "" : " (" + state.humanDescr() + ")");
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "ghotiBtShipMove_" + parts[0] + "|" + parts[1] + "|"
                                + key.asyncID() + "|" + state.name(),
                        label,
                        key.unitEmoji()));
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "There are no ships in that system.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), "Choose one ship to move:", buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("ghotiBtShipMove_")
    public static void moveShip(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("ghotiBtShipMove_".length()).split("\\|", 4);
        if (parts.length != 4) return;
        Tile source = game.getTileByPosition(parts[0]);
        Tile destination = game.getTileByPosition(parts[1]);
        UnitHolder space = source == null ? null : source.getSpaceUnitHolder();
        UnitKey key = space == null
                ? null
                : space.getUnitKeysForPlayer(player).stream()
                        .filter(unit -> unit.asyncID().equals(parts[2]))
                        .findFirst()
                        .orElse(null);
        UnitState state = UnitState.valueOf(parts[3]);
        UnitModel unit = key == null ? null : player.getPriorityUnitByAsyncID(key.asyncID(), space);
        if (unit == null
                || !unit.getIsShip()
                || space.getUnitCountForState(key, state) < 1
                || destination == null
                || !FoWHelper.playerHasActualShipsInSystem(player, destination)
                || !Adjacency.of(game, player)
                        .forMovement()
                        .from(source.getPosition())
                        .contains(destination.getPosition())) {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "That ship move is no longer available.");
            return;
        }
        MoveUnitService.moveUnits(
                event, source, game, player.getColor(), "1 " + key.asyncID(), destination, Constants.SPACE, state);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " moved 1 "
                        + unit.getName() + " from " + source.getRepresentationForButtons(game, player) + " to "
                        + destination.getRepresentationForButtons(game, player) + " with _Cult of the All-Mother_.");
        if (unit.getCapacityValue() > 0) {
            offerTransport(game, player, source, destination, unit.getCapacityValue());
        }
        ButtonHelper.deleteMessage(event);
    }

    private static void offerTransport(Game game, Player player, Tile source, Tile destination, int capacity) {
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder holder : source.getUnitHolders().values()) {
            for (UnitKey key : holder.getUnitKeysForPlayer(player)) {
                UnitModel unit = player.getPriorityUnitByAsyncID(key.asyncID(), holder);
                if (unit == null
                        || !(key.unitType() == UnitType.Fighter || unit.getIsGroundForce() && !unit.getIsStructure()))
                    continue;
                for (UnitState state : holder.getNonZeroUnitStates(key)) {
                    String location = Constants.SPACE.equals(holder.getName()) ? "in space" : "on " + holder.getName();
                    String label = "Transport " + unit.getName() + " " + location
                            + (state == UnitState.none ? "" : " (" + state.humanDescr() + ")");
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "ghotiBtCargo_" + source.getPosition()
                                    + "|" + destination.getPosition() + "|" + holder.getName() + "|" + key.asyncID()
                                    + "|" + state.name() + "|" + capacity,
                            label,
                            key.unitEmoji()));
                }
            }
        }
        if (buttons.isEmpty()) return;
        buttons.add(Buttons.DONE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                "You may transport fighters and ground forces with the moved ship. Its capacity is " + capacity
                        + "; respect its capacity and the normal transport restrictions.",
                buttons);
    }

    @ButtonHandler("ghotiBtCargo_")
    public static void transport(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("ghotiBtCargo_".length()).split("\\|", 6);
        if (parts.length != 6) return;
        Tile source = game.getTileByPosition(parts[0]);
        Tile destination = game.getTileByPosition(parts[1]);
        UnitHolder holder = source == null ? null : source.getUnitHolders().get(parts[2]);
        UnitKey key = holder == null
                ? null
                : holder.getUnitKeysForPlayer(player).stream()
                        .filter(unit -> unit.asyncID().equals(parts[3]))
                        .findFirst()
                        .orElse(null);
        UnitState state = UnitState.valueOf(parts[4]);
        UnitModel unit = key == null ? null : player.getPriorityUnitByAsyncID(key.asyncID(), holder);
        if (destination == null
                || unit == null
                || holder.getUnitCountForState(key, state) < 1
                || !(key.unitType() == UnitType.Fighter || unit.getIsGroundForce() && !unit.getIsStructure())) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "That unit is no longer available to transport.");
            return;
        }
        String from = Constants.SPACE.equals(holder.getName()) ? "" : " " + holder.getName();
        MoveUnitService.moveUnits(
                event,
                source,
                game,
                player.getColor(),
                "1 " + key.asyncID() + from,
                destination,
                Constants.SPACE,
                state);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " transported 1 " + unit.getName() + " to "
                        + destination.getRepresentationForButtons(game, player)
                        + " with _Cult of the All-Mother_.");
        ButtonHelper.deleteMessage(event);
        offerTransport(game, player, source, destination, Integer.parseInt(parts[5]));
    }
}
