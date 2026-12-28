package ti4.discord.interactions.buttons.handlers.faction.discordantstars.kollecc;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepUnitHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.CaptureUnitService;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class KolleccUnitHandler {
    private static String retreatKey(Player player) {
        return "kolleccFlagshipRetreat_" + player.getFaction();
    }

    public static void clearRetreat(Game game, Player player) {
        game.removeStoredValue(retreatKey(player));
    }

    public static boolean hasRetreat(Game game, Player player, String from, String to) {
        return game.getStoredValue(retreatKey(player)).startsWith(from + "|" + to + "|");
    }

    public static void startRetreat(
            Game game, Player player, String from, String to, Map<UnitKey, List<Integer>> before, UnitHolder source) {
        boolean flagshipMoved = before.entrySet().stream()
                .anyMatch(entry -> entry.getKey().unitType() == UnitType.Flagship
                        && count(entry.getValue()) > source.getUnitCount(entry.getKey()));
        if (!flagshipMoved) return;
        game.setStoredValue(retreatKey(player), from + "|" + to + "|");
        recordRetreat(game, player, from, to, before, source);
    }

    public static void recordRetreat(
            Game game, Player player, String from, String to, Map<UnitKey, List<Integer>> before, UnitHolder source) {
        if (!hasRetreat(game, player, from, to)) return;
        Map<String, Integer> units = getRetreatedUnits(game, player);
        for (Map.Entry<UnitKey, List<Integer>> entry : before.entrySet()) {
            for (UnitState state : UnitState.values()) {
                int index = state.ordinal();
                int beforeCount =
                        index < entry.getValue().size() ? entry.getValue().get(index) : 0;
                int moved = beforeCount - source.getUnitCountForState(entry.getKey(), state);
                if (moved > 0) {
                    units.merge(entry.getKey().asyncID() + "." + index, moved, Integer::sum);
                }
            }
        }
        String counts = units.entrySet().stream()
                .map(entry -> entry.getKey() + ":" + entry.getValue())
                .collect(Collectors.joining(","));
        game.setStoredValue(retreatKey(player), from + "|" + to + "|" + counts);
    }

    private static int count(List<Integer> states) {
        return states.stream().mapToInt(Integer::intValue).sum();
    }

    private static Map<String, Integer> getRetreatedUnits(Game game, Player player) {
        Map<String, Integer> units = new LinkedHashMap<>();
        String[] parts = game.getStoredValue(retreatKey(player)).split("\\|", 3);
        if (parts.length < 3 || parts[2].isEmpty()) return units;
        for (String unit : parts[2].split(",")) {
            String[] pair = unit.split(":", 2);
            if (pair.length == 2) units.put(pair[0], Integer.parseInt(pair[1]));
        }
        return units;
    }

    @ButtonHandler("kolleccFinishRetreat_")
    public static void finishRetreat(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("kolleccFinishRetreat_".length()).split("_", 2);
        if (parts.length != 2 || !hasRetreat(game, player, parts[0], parts[1])) return;
        List<Button> buttons = List.of(
                Buttons.green(
                        player.factionButtonChecker() + "kolleccCaptureRetreat_" + parts[0] + "_" + parts[1],
                        "Capture Retreating Units",
                        FactionEmojis.kollecc),
                Buttons.red(
                        player.factionButtonChecker() + "kolleccDeclineCapture_" + parts[0] + "_" + parts[1],
                        "Decline"));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation()
                        + ", you may capture your units that retreated with the Nightingale V (the Kollecc flagship).",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("kolleccDeclineCapture_")
    public static void declineCapture(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("kolleccDeclineCapture_".length()).split("_", 2);
        if (parts.length == 2 && hasRetreat(game, player, parts[0], parts[1])) clearRetreat(game, player);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("kolleccCaptureRetreat_")
    public static void captureRetreat(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("kolleccCaptureRetreat_".length()).split("_", 2);
        if (parts.length != 2 || !hasRetreat(game, player, parts[0], parts[1])) return;
        Tile destination = game.getTileByPosition(parts[1]);
        if (destination == null) {
            clearRetreat(game, player);
            ButtonHelper.deleteMessage(event);
            return;
        }
        Map<String, Integer> units = getRetreatedUnits(game, player);
        clearRetreat(game, player);
        for (Map.Entry<String, Integer> entry : units.entrySet()) {
            String[] unitAndState = entry.getKey().split("\\.", 2);
            if (unitAndState.length != 2) continue;
            UnitState state = UnitState.values()[Integer.parseInt(unitAndState[1])];
            UnitKey key = destination.getSpaceUnitHolder().getUnitKeysForPlayer(player).stream()
                    .filter(unit -> unit.asyncID().equals(unitAndState[0]))
                    .findFirst()
                    .orElse(null);
            if (key == null || DeepUnitHandler.isDeepUnit(player, key)) continue;
            int amount =
                    Math.min(entry.getValue(), destination.getSpaceUnitHolder().getUnitCountForState(key, state));
            if (amount == 0) continue;
            List<RemoveUnitService.RemovedUnit> removed = RemoveUnitService.removeUnit(
                    event, destination, game, player, destination.getSpaceUnitHolder(), key.unitType(), amount, state);
            for (RemoveUnitService.RemovedUnit unit : removed) {
                if (key.unitType() == UnitType.Pds || key.unitType() == UnitType.Spacedock) {
                    AddUnitService.addUnits(
                            event,
                            player.getNomboxTile(),
                            game,
                            player.getColor(),
                            unit.getTotalRemoved() + " " + unitAndState[0]);
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            player.getRepresentation() + " captured " + unit.getTotalRemoved() + " "
                                    + key.humanReadableName() + ".");
                } else {
                    CaptureUnitService.executeCapture(event, game, player, unit);
                }
            }
        }
        ButtonHelper.deleteMessage(event);
    }
}
