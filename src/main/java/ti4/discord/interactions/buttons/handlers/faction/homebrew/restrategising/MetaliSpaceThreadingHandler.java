package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ComponentActionHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.NewStuffHelper;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.map.FractureService;

@UtilityClass
public class MetaliSpaceThreadingHandler {
    private static final String SOURCE = "metaliThreadSource_";
    private static final String DESTINATION = "metaliThreadDestination_";
    private static final String FRONTIER = "metaliThreadFrontier_";

    public static void onGain(GenericInteractionCreateEvent event, Game game, Player player, String tech) {
        if ("resempg".equals(tech) && !FractureService.isFractureInPlay(game)) {
            FractureService.enterPlayOrExplain(event, game, player, null);
        }
    }

    private static List<Tile> visibleTiles(Game game, Player player) {
        Set<String> visible = game.isFowMode()
                ? FoWHelper.getTilePositionsToShow(game, player)
                : game.getTileMap().keySet();
        return game.getTileMap().values().stream()
                .filter(tile -> visible.contains(tile.getPosition()))
                .sorted(Comparator.comparing(Tile::getPosition))
                .toList();
    }

    private static List<Button> sources(Game game, Player player) {
        return visibleTiles(game, player).stream()
                .filter(tile -> tile.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_INGRESS))
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + SOURCE + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
    }

    public static void start(GenericInteractionCreateEvent event, Game game, Player player) {
        List<Button> buttons = sources(game, player);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    "There are no visible ingress tokens to move for _Metali Space Threading_.");
            ComponentActionHelper.serveNextComponentActionButtons(event, game, player);
            return;
        }
        NewStuffHelper.sendPaginated(
                player.getCorrectChannel(),
                "Choose an ingress token to move for _Metali Space Threading_:",
                buttons,
                List.of(),
                player.factionButtonChecker() + SOURCE);
    }

    @ButtonHandler(SOURCE)
    public static void chooseSource(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                "Choose an ingress token to move for _Metali Space Threading_:",
                () -> sources(game, player),
                List.of(),
                player.factionButtonChecker() + SOURCE)) return;
        Tile source = game.getTileByPosition(buttonID.substring(SOURCE.length()));
        if (!player.hasTech("resempg")
                || source == null
                || !source.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_INGRESS)) return;
        List<Button> buttons = destinations(game, player, source);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "There are no visible eligible systems for the ingress token.");
            return;
        }
        NewStuffHelper.sendPaginated(
                event.getMessageChannel(),
                "Choose a non-Fracture system with no planets:",
                buttons,
                List.of(),
                player.factionButtonChecker() + DESTINATION + source.getPosition() + "|");
        ButtonHelper.deleteMessage(event);
    }

    private static boolean canReceiveIngress(Tile tile) {
        return !tile.isFracture()
                && tile.getPlanetUnitHolders().isEmpty()
                && (tile.getTileModel() == null || !tile.getTileModel().isHyperlane())
                && !tile.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_INGRESS);
    }

    private static List<Button> destinations(Game game, Player player, Tile source) {
        return visibleTiles(game, player).stream()
                .filter(tile -> tile != source && canReceiveIngress(tile))
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + DESTINATION + source.getPosition() + "|" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
    }

    @ButtonHandler(DESTINATION)
    public static void moveIngress(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(DESTINATION.length()).split("\\|", 2);
        Tile source = game.getTileByPosition(parts[0]);
        if (source == null || parts.length != 2) return;
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                "Choose a non-Fracture system with no planets:",
                () -> destinations(game, player, source),
                List.of(),
                player.factionButtonChecker() + DESTINATION + parts[0] + "|")) return;
        Tile destination = game.getTileByPosition(parts[1]);
        if (!player.hasTech("resempg")
                || destination == null
                || source == destination
                || !canReceiveIngress(destination)
                || !source.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_INGRESS)) return;
        source.getSpaceUnitHolder().removeToken(Constants.TOKEN_INGRESS);
        destination.addToken(Constants.TOKEN_INGRESS, Constants.SPACE);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " moved an ingress token from "
                        + source.getRepresentationForButtons(game, player) + " to "
                        + destination.getRepresentationForButtons(game, player)
                        + " using _Metali Space Threading_.");
        ButtonHelper.deleteMessage(event);
        List<Button> buttons = frontiers(game, player);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "There are no visible eligible Fracture systems for a frontier token.");
            ComponentActionHelper.serveNextComponentActionButtons(event, game, player);
            return;
        }
        NewStuffHelper.sendPaginated(
                player.getCorrectChannel(),
                "Choose a planetless Fracture system for a frontier token:",
                buttons,
                List.of(),
                player.factionButtonChecker() + FRONTIER);
    }

    private static boolean canReceiveFrontier(Tile tile) {
        return tile.isFracture()
                && tile.getPlanetUnitHolders().isEmpty()
                && !tile.getSpaceUnitHolder().getTokenList().contains(Mapper.getTokenID(Constants.FRONTIER));
    }

    private static List<Button> frontiers(Game game, Player player) {
        return visibleTiles(game, player).stream()
                .filter(MetaliSpaceThreadingHandler::canReceiveFrontier)
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + FRONTIER + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
    }

    @ButtonHandler(FRONTIER)
    public static void placeFrontier(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                "Choose a planetless Fracture system for a frontier token:",
                () -> frontiers(game, player),
                List.of(),
                player.factionButtonChecker() + FRONTIER)) return;
        Tile tile = game.getTileByPosition(buttonID.substring(FRONTIER.length()));
        if (!player.hasTech("resempg") || tile == null || !canReceiveFrontier(tile)) return;
        tile.addToken(Mapper.getTokenID(Constants.FRONTIER), Constants.SPACE);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " placed a frontier token in "
                        + tile.getRepresentationForButtons(game, player) + " using _Metali Space Threading_.");
        ButtonHelper.deleteMessage(event);
        ComponentActionHelper.serveNextComponentActionButtons(event, game, player);
    }
}
