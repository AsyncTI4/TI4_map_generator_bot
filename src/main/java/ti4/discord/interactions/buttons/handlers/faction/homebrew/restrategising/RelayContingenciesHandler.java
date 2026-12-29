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
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tech.PlayerTechService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService.RemovedUnit;

@UtilityClass
public class RelayContingenciesHandler {
    private static final String TECH = "ressaay";
    private static final String STORED = "relayContingenciesDocks_";
    private static final String SYSTEM = "relayContingenciesSystem_";
    private static final String LOCATION = "relayContingenciesLocation_";

    public static int storedDocks(Game game, Player player) {
        return NumberUtils.toInt(game.getStoredValue(STORED + player.getFaction()));
    }

    public static void offerAfterDestruction(Game game, Player player, RemovedUnit unit) {
        if (player == null || !player.hasTechReady(TECH) || unit.unitKey().unitType() != UnitType.Spacedock) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", your space dock was destroyed. You may exhaust _Relay Contingencies_ to place it on the technology card.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "relayContingenciesExhaust",
                                "Use Relay Contingencies",
                                FactionEmojis.Saar),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    @ButtonHandler("relayContingenciesExhaust")
    public static void exhaust(Game game, Player player, ButtonInteractionEvent event) {
        if (!player.hasTechReady(TECH)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "_Relay Contingencies_ is no longer ready.");
            return;
        }
        PlayerTechService.exhaustTechAndResolve(event, game, player, TECH + "_destroyed");
        ButtonHelper.deleteMessage(event);
    }

    public static void storeDock(Game game, Player player) {
        game.setStoredValue(STORED + player.getFaction(), String.valueOf(storedDocks(game, player) + 1));
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " placed 1 destroyed space dock on _Relay Contingencies_.");
    }

    public static void offerPlacement(Game game, Player player) {
        if (game == null || !player.hasTech(TECH) || storedDocks(game, player) < 1) return;
        List<Button> buttons = systemButtons(game, player);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", _Relay Contingencies_ readied, but you have no systems containing your ships in which to place its space dock.");
            return;
        }
        NewStuffHelper.sendPaginated(
                player.getCorrectChannel(),
                systemMessage(player),
                buttons,
                List.of(Buttons.DONE_RED_DELETE_BUTTONS),
                player.factionButtonChecker() + SYSTEM);
    }

    private static String systemMessage(Player player) {
        return player.getRepresentation()
                + ", choose a system containing your ships for a space dock on _Relay Contingencies_.";
    }

    private static List<Button> systemButtons(Game game, Player player) {
        return game.getTileMap().values().stream()
                .filter(tile -> FoWHelper.playerHasActualShipsInSystem(player, tile))
                .sorted(Comparator.comparing(Tile::getPosition))
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + SYSTEM + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
    }

    @ButtonHandler(SYSTEM)
    public static void chooseSystem(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                systemMessage(player),
                () -> systemButtons(game, player),
                List.of(Buttons.DONE_RED_DELETE_BUTTONS),
                player.factionButtonChecker() + SYSTEM)) return;
        Tile tile = game.getTileByPosition(buttonID.substring(SYSTEM.length()));
        if (!isEligible(game, player, tile)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "That system is no longer eligible for _Relay Contingencies_.");
            return;
        }
        List<Button> buttons = new ArrayList<>();
        String prefix = player.factionButtonChecker() + LOCATION + tile.getPosition() + "|";
        buttons.add(Buttons.green(prefix + "space", "Space"));
        tile.getPlanetUnitHolders()
                .forEach(planet -> buttons.add(Buttons.green(
                        prefix + planet.getName(), Helper.getPlanetRepresentation(planet.getName(), game))));
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + ", choose where to place the space dock from _Relay Contingencies_.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(LOCATION)
    public static void placeDock(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(LOCATION.length()).split("\\|", 2);
        Tile tile = parts.length == 2 ? game.getTileByPosition(parts[0]) : null;
        if (!isEligible(game, player, tile) || !tile.getUnitHolders().containsKey(parts[1])) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "That location is no longer eligible for _Relay Contingencies_.");
            return;
        }
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 sd " + parts[1]);
        int remaining = storedDocks(game, player) - 1;
        if (remaining == 0) game.removeStoredValue(STORED + player.getFaction());
        else game.setStoredValue(STORED + player.getFaction(), String.valueOf(remaining));
        String location = "space".equals(parts[1])
                ? tile.getRepresentationForButtons(game, player)
                : Helper.getPlanetRepresentation(parts[1], game);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " placed 1 space dock from _Relay Contingencies_ in " + location
                        + ".");
        ButtonHelper.deleteMessage(event);
        if (remaining > 0) offerPlacement(game, player);
    }

    private static boolean isEligible(Game game, Player player, Tile tile) {
        return tile != null
                && player.hasTech(TECH)
                && storedDocks(game, player) > 0
                && FoWHelper.playerHasActualShipsInSystem(player, tile);
    }
}
