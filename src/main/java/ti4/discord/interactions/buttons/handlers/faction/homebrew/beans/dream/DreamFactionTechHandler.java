package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream;

import java.util.Set;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.message.MessageHelper;

@UtilityClass
public class DreamFactionTechHandler {
    private static final String NON_EUCLIDEAN_GEOMETRIES = "bedreamneg";
    private static final String NON_EUCLIDEAN_GEOMETRIES_ACTIVE = "dreamNonEuclideanGeometriesActive";

    public static boolean getsNonEuclideanMoveBonus(Game game, Player player, Tile tile) {
        return DreamAbilitiesHandler.hasNexusTokenOrDreamFlagship(game, tile);
    }

    public static boolean treatsNebulasAsAdjacent(Game game, Player player, Tile tile) {
        return game != null
                && player != null
                && "true".equals(game.getStoredValue(activeKey(player)))
                && tile != null
                && tile.isNebula(game);
    }

    public static void offerNonEuclideanGeometries(Game game, Player player) {
        if (!player.hasTechReady(NON_EUCLIDEAN_GEOMETRIES)) {
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + ", you may exhaust _Non-Euclidean Geometries_ to treat nebulae as adjacent to each other this tactical action.",
                java.util.List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "exhaustTech_" + NON_EUCLIDEAN_GEOMETRIES,
                                "Use Non-Euclidean Geometries"),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    public static void activateNonEuclideanGeometries(GenericInteractionCreateEvent event, Game game, Player player) {
        game.setStoredValue(activeKey(player), "true");
        ButtonHelper.deleteTheOneButton(event);
    }

    public static void clearNonEuclideanGeometries(Game game, Player player) {
        game.removeStoredValue(activeKey(player));
    }

    public static Set<String> getNebulaAdjacencies(Game game, Player player, Tile tile) {
        if (!treatsNebulasAsAdjacent(game, player, tile)) {
            return Set.of();
        }

        return game.getTileMap().values().stream()
                .filter(candidate -> !candidate.getPosition().equals(tile.getPosition()))
                .filter(candidate -> candidate.isNebula(game))
                .map(Tile::getPosition)
                .collect(Collectors.toSet());
    }

    private static String activeKey(Player player) {
        return NON_EUCLIDEAN_GEOMETRIES_ACTIVE + player.getFaction();
    }
}
