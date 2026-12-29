package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.math.NumberUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.unit.MoveUnitService;

@UtilityClass
public class RuptureNetworksHandler {
    private static final String TECH = "rescrir";
    private static final String START = "ruptureNetworksStart_";
    private static final String SOURCE = "ruptureNetworksSource_";
    private static final String UNIT = "ruptureNetworksUnit_";

    public static void addStartButton(List<Button> buttons, Player player, Tile combatTile) {
        if (player == null || !player.hasTech(TECH) || !hasActiveBreach(combatTile)) return;
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + START + combatTile.getPosition(),
                "Use Rupture Networks",
                FactionEmojis.Crimson));
    }

    private static boolean hasActiveBreach(Tile tile) {
        return tile != null && tile.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_BREACH_ACTIVE);
    }

    private static List<Tile> sourceSystems(Game game, Player player, Tile combatTile, Tile destination) {
        if (combatTile == null || destination == null) return List.of();
        return game.getTileMap().values().stream()
                .filter(tile -> !tile.getPosition().equals(combatTile.getPosition()))
                .filter(tile -> !tile.getPosition().equals(destination.getPosition()))
                .filter(RuptureNetworksHandler::hasActiveBreach)
                .filter(tile -> tile.getUnitHolders().values().stream()
                        .anyMatch(holder -> !holder.getUnitKeysForPlayer(player).isEmpty()))
                .sorted(Comparator.comparing(Tile::getPosition))
                .toList();
    }

    private static String sourceMessage(Player player) {
        return player.getRepresentationNoPing()
                + ", choose another system with an active breach containing one of your units for _Rupture Networks_.";
    }

    private static List<Button> sourceButtons(Game game, Player player, Tile combatTile, Tile destination) {
        return sourceSystems(game, player, combatTile, destination).stream()
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + SOURCE + combatTile.getPosition() + "|" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
    }

    @ButtonHandler(START)
    public static void start(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        Tile combatTile = game.getTileByPosition(buttonID.substring(START.length()));
        Tile destination = game.getActiveSystem() == null ? null : game.getTileByPosition(game.getActiveSystem());
        if (!player.hasTech(TECH) || !hasActiveBreach(combatTile) || destination == null) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event,
                    "_Rupture Networks_ requires an active system and a combat system containing an active breach.");
            return;
        }
        List<Button> buttons = sourceButtons(game, player, combatTile, destination);
        if (buttons.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "You have no units in another system containing an active breach.");
            return;
        }
        NewStuffHelper.sendPaginated(
                event.getMessageChannel(),
                sourceMessage(player),
                buttons,
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + SOURCE + combatTile.getPosition() + "|");
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler(SOURCE)
    public static void chooseSource(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(SOURCE.length()).split("\\|", 2);
        Tile combatTile = parts.length == 2 ? game.getTileByPosition(parts[0]) : null;
        Tile destination = game.getActiveSystem() == null ? null : game.getTileByPosition(game.getActiveSystem());
        if (combatTile == null) return;
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                sourceMessage(player),
                () -> sourceButtons(game, player, combatTile, destination),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + SOURCE + combatTile.getPosition() + "|")) return;
        Tile source = game.getTileByPosition(parts[1]);
        if (!player.hasTech(TECH)
                || !hasActiveBreach(combatTile)
                || !sourceSystems(game, player, combatTile, destination).contains(source)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "That system is no longer eligible for _Rupture Networks_.");
            return;
        }
        NewStuffHelper.sendPaginated(
                event.getMessageChannel(),
                unitMessage(player),
                unitButtons(player, combatTile, source),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + UNIT + combatTile.getPosition() + "|" + source.getPosition() + "|");
        ButtonHelper.deleteMessage(event);
    }

    private static String unitMessage(Player player) {
        return player.getRepresentationNoPing()
                + ", choose 1 of your units to move into the active system with _Rupture Networks_.";
    }

    private static List<Button> unitButtons(Player player, Tile combatTile, Tile source) {
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder holder : source.getUnitHolders().values()) {
            for (UnitKey key : holder.getUnitKeysForPlayer(player)) {
                UnitModel model = player.getUnitFromUnitKey(key);
                if (model == null) continue;
                for (UnitState state : holder.getNonZeroUnitStates(key)) {
                    String id =
                            player.factionButtonChecker() + UNIT + combatTile.getPosition() + "|" + source.getPosition()
                                    + "|" + holder.getName() + "|" + key.asyncID() + "|" + state.ordinal();
                    String location = Constants.SPACE.equals(holder.getName())
                            ? "space"
                            : holder.getRepresentation(player.getGame());
                    String stateName = state == UnitState.none ? "" : " (" + state.humanDescr() + ")";
                    buttons.add(Buttons.green(
                            id, "Move " + model.getName() + " from " + location + stateName, key.unitEmoji()));
                }
            }
        }
        return buttons;
    }

    @ButtonHandler(UNIT)
    public static void moveUnit(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(UNIT.length()).split("\\|", 5);
        Tile combatTile = parts.length >= 2 ? game.getTileByPosition(parts[0]) : null;
        Tile source = parts.length >= 2 ? game.getTileByPosition(parts[1]) : null;
        Tile destination = game.getActiveSystem() == null ? null : game.getTileByPosition(game.getActiveSystem());
        if (combatTile == null || source == null) return;
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                unitMessage(player),
                () -> unitButtons(player, combatTile, source),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + UNIT + parts[0] + "|" + parts[1] + "|")) return;
        if (parts.length != 5
                || !player.hasTech(TECH)
                || !hasActiveBreach(combatTile)
                || !sourceSystems(game, player, combatTile, destination).contains(source)) return;
        UnitHolder holder = source.getUnitHolders().get(parts[2]);
        UnitKey key = Units.getUnitKey(parts[3], player.getColorID());
        int stateIndex = NumberUtils.toInt(parts[4], -1);
        if (holder == null
                || key == null
                || stateIndex < 0
                || stateIndex >= UnitState.values().length
                || holder.getUnitCountForState(key, UnitState.values()[stateIndex]) < 1) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That unit is no longer available.");
            return;
        }
        UnitModel model = player.getUnitFromUnitKey(key);
        if (model == null) return;
        MoveUnitService.moveUnits(
                event,
                source,
                game,
                player.getColor(),
                "1 " + key.asyncID() + " " + holder.getName(),
                destination,
                Constants.SPACE,
                UnitState.values()[stateIndex]);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation()
                        + " moved 1 " + model.getName() + " from " + source.getRepresentationForButtons(game, player)
                        + " to " + destination.getRepresentationForButtons(game, player)
                        + " using _Rupture Networks_.");
        ButtonHelper.deleteMessage(event);
    }
}
