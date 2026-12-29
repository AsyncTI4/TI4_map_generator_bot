package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.unit.MoveUnitService;

@UtilityClass
public class AquatransferenceHandler {
    private static final String START = "aquatransferenceStart";
    private static final String PLANET = "aquatransferencePlanet_";
    private static final String SOURCE = "aquatransferenceSource_";
    private static final String UNIT = "aquatransferenceUnit_";
    private static final String DESTINATION = "aquatransferenceDestination_";
    private static final String PLACE = "aquatransferencePlace_";

    public static Button startButton(Player player) {
        return Buttons.gray(player.factionButtonChecker() + START, "Use Aquatransference", FactionEmojis.Deepwrought);
    }

    private static void send(
            ButtonInteractionEvent event, Player player, String message, List<Button> buttons, String prefix) {
        NewStuffHelper.sendPaginated(
                event.getMessageChannel(),
                message,
                buttons,
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + prefix);
    }

    private static boolean page(
            ButtonInteractionEvent event,
            Player player,
            String buttonID,
            String message,
            List<Button> buttons,
            String prefix) {
        return NewStuffHelper.turnPage(
                event,
                buttonID,
                message,
                () -> buttons,
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + prefix);
    }

    @ButtonHandler(START)
    public static void start(Game game, Player player, ButtonInteractionEvent event) {
        if (!player.hasTech("resdwsb")) return;
        List<Button> buttons = player.getReadiedPlanets().stream()
                .map(planet -> Buttons.green(
                        player.factionButtonChecker() + PLANET + planet, Helper.getPlanetRepresentation(planet, game)))
                .toList();
        if (buttons.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "You have no ready planets to exhaust.");
            return;
        }
        send(event, player, "Choose a planet to exhaust for _Aquatransference_:", buttons, PLANET);
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler(PLANET)
    public static void exhaustPlanet(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        List<Button> planets = player.getReadiedPlanets().stream()
                .map(planet -> Buttons.green(
                        player.factionButtonChecker() + PLANET + planet, Helper.getPlanetRepresentation(planet, game)))
                .toList();
        if (page(event, player, buttonID, "Choose a planet to exhaust for _Aquatransference_:", planets, PLANET))
            return;
        String planet = buttonID.substring(PLANET.length());
        if (!player.hasTech("resdwsb") || !player.getReadiedPlanets().contains(planet)) return;
        player.exhaustPlanet(planet);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " exhausted " + Helper.getPlanetRepresentation(planet, game)
                        + " to use _Aquatransference_.");
        send(event, player, "Choose a system containing your ground forces:", sourceButtons(game, player), SOURCE);
        ButtonHelper.deleteMessage(event);
    }

    private static List<Tile> tiles(Game game) {
        return game.getTileMap().values().stream()
                .sorted(Comparator.comparing(Tile::getPosition))
                .toList();
    }

    private static boolean isGroundForce(Player player, UnitKey key) {
        UnitModel model = player.getUnitFromUnitKey(key);
        return model != null && model.getIsGroundForce();
    }

    private static List<Button> sourceButtons(Game game, Player player) {
        return tiles(game).stream()
                .filter(tile -> tile.getUnitHolders().values().stream()
                        .anyMatch(holder -> holder.getUnitKeysForPlayer(player).stream()
                                .anyMatch(key -> isGroundForce(player, key))))
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + SOURCE + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
    }

    @ButtonHandler(SOURCE)
    public static void source(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        if (page(
                event,
                player,
                buttonID,
                "Choose a system containing your ground forces:",
                sourceButtons(game, player),
                SOURCE)) return;
        Tile tile = game.getTileByPosition(buttonID.substring(SOURCE.length()));
        if (!player.hasTech("resdwsb") || tile == null) return;
        send(
                event,
                player,
                "Choose a ground force to move:",
                unitButtons(game, player, tile),
                UNIT + tile.getPosition() + "|");
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> unitButtons(Game game, Player player, Tile tile) {
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder holder : tile.getUnitHolders().values()) {
            for (UnitKey key : holder.getUnitKeysForPlayer(player)) {
                if (!isGroundForce(player, key)) continue;
                UnitModel model = player.getUnitFromUnitKey(key);
                for (UnitState state : holder.getNonZeroUnitStates(key)) {
                    String data = tile.getPosition() + "|" + holder.getName() + "|" + key.asyncID() + "|" + state;
                    String location = "space".equals(holder.getName())
                            ? "space"
                            : Helper.getPlanetRepresentation(holder.getName(), game);
                    String stateText = state == UnitState.none ? "" : " (" + state.humanDescr() + ")";
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + UNIT + data,
                            model.getName() + " on " + location + stateText,
                            key.unitEmoji()));
                }
            }
        }
        return buttons;
    }

    @ButtonHandler(UNIT)
    public static void unit(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(UNIT.length()).split("\\|", 4);
        Tile source = game.getTileByPosition(parts[0]);
        if (source == null) return;
        if (page(
                event,
                player,
                buttonID,
                "Choose a ground force to move:",
                unitButtons(game, player, source),
                UNIT + source.getPosition() + "|")) return;
        if (parts.length != 4 || !player.hasTech("resdwsb")) return;
        String selection = String.join("|", parts);
        send(
                event,
                player,
                "Choose a system containing your units on a planet:",
                destinationButtons(game, player, selection),
                DESTINATION + selection + "|");
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> destinationButtons(Game game, Player player, String selection) {
        return tiles(game).stream()
                .filter(tile -> tile.getPlanetUnitHolders().stream()
                        .anyMatch(planet -> !planet.getUnitKeysForPlayer(player).isEmpty()))
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + DESTINATION + selection + "|" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
    }

    @ButtonHandler(DESTINATION)
    public static void destination(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(DESTINATION.length()).split("\\|", 5);
        if (parts.length != 5) return;
        String selection = String.join("|", parts[0], parts[1], parts[2], parts[3]);
        if (page(
                event,
                player,
                buttonID,
                "Choose a system containing your units on a planet:",
                destinationButtons(game, player, selection),
                DESTINATION + selection + "|")) return;
        Tile tile = game.getTileByPosition(parts[4]);
        if (!player.hasTech("resdwsb") || tile == null) return;
        String data = selection + "|" + tile.getPosition();
        send(
                event,
                player,
                "Choose a planet containing your units:",
                planetButtons(game, player, tile, selection),
                PLACE + data + "|");
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> planetButtons(Game game, Player player, Tile tile, String selection) {
        return tile.getPlanetUnitHolders().stream()
                .filter(planet -> !planet.getUnitKeysForPlayer(player).isEmpty())
                .map(planet -> Buttons.green(
                        player.factionButtonChecker() + PLACE + selection + "|" + tile.getPosition() + "|"
                                + planet.getName(),
                        Helper.getPlanetRepresentation(planet.getName(), game)))
                .toList();
    }

    @ButtonHandler(PLACE)
    public static void place(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(PLACE.length()).split("\\|", 6);
        if (parts.length != 6) return;
        String selection = String.join("|", parts[0], parts[1], parts[2], parts[3]);
        Tile destination = game.getTileByPosition(parts[4]);
        if (destination == null) return;
        if (page(
                event,
                player,
                buttonID,
                "Choose a planet containing your units:",
                planetButtons(game, player, destination, selection),
                PLACE + selection + "|" + parts[4] + "|")) return;
        Tile source = game.getTileByPosition(parts[0]);
        UnitHolder holder = source == null ? null : source.getUnitHolders().get(parts[1]);
        UnitHolder planet = destination.getUnitHolders().get(parts[5]);
        UnitKey key = Units.getUnitKey(parts[2], player.getColorID());
        UnitState state = Units.findUnitState(parts[3]);
        if (!player.hasTech("resdwsb")
                || holder == null
                || !(planet instanceof Planet)
                || key == null
                || state == null
                || !isGroundForce(player, key)
                || holder.getUnitCountForState(key, state) < 1
                || planet.getUnitKeysForPlayer(player).isEmpty()) return;
        String previous = game.getStoredValue("coexistFlag");
        game.setStoredValue("coexistFlag", "yes");
        try {
            MoveUnitService.moveUnits(
                    event,
                    source,
                    game,
                    player.getColor(),
                    "1 " + key.asyncID() + " " + holder.getName(),
                    destination,
                    planet.getName(),
                    state);
        } finally {
            if (previous.isEmpty()) game.removeStoredValue("coexistFlag");
            else game.setStoredValue("coexistFlag", previous);
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + " moved 1 "
                        + player.getUnitFromUnitKey(key).getName() + " to "
                        + Helper.getPlanetRepresentation(planet.getName(), game)
                        + " using _Aquatransference_.");
        ButtonHelper.deleteMessage(event);
    }
}
