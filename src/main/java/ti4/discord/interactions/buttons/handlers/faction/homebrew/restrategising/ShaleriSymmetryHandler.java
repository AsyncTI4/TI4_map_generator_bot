package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.Collections;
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
import ti4.helpers.AliasHandler;
import ti4.helpers.FoWHelper;
import ti4.helpers.NewStuffHelper;
import ti4.model.UnitModel;
import ti4.model.WormholeModel.Wormhole;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class ShaleriSymmetryHandler {
    private static final String PAGE = "shaleriSymmetryPage_";

    public static void offer(Game game, Player player, Tile tile, String unitName, int count) {
        if (!player.hasTech("resghoy") || tile == null || !tile.getPosition().equals(game.getActiveSystem())) return;
        String asyncId = AliasHandler.resolveUnit(unitName.replaceFirst("^[0-9]+", ""));
        UnitModel unit = player.getUnitFromAsyncID(asyncId);
        if (unit == null || !unit.getIsShip()) return;
        List<Button> buttons = destinations(game, player, tile, asyncId);
        if (buttons.isEmpty()) return;
        for (int i = 0; i < count; i++) {
            NewStuffHelper.sendPaginated(
                    player.getCorrectChannel(),
                    message(player, unit),
                    buttons,
                    List.of(Buttons.DECLINE_DELETE_BUTTONS),
                    player.factionButtonChecker() + PAGE + asyncId + "|");
        }
    }

    private static String message(Player player, UnitModel unit) {
        return player.getRepresentation() + ", you may use _Shaleri Symmetry_ to produce 1 " + unit.getName()
                + " in another system with a matching wormhole (cost " + unit.getCost()
                + "). Finish paying for your current production before using these buttons.";
    }

    private static List<Button> destinations(Game game, Player player, Tile active, String asyncId) {
        List<Wormhole> wormholes = active.getWormholes(game);
        if (wormholes.isEmpty()) return List.of();
        return game.getTileMap().values().stream()
                .filter(tile -> tile != active && !Collections.disjoint(wormholes, tile.getWormholes(game)))
                .filter(tile -> !game.isFowMode()
                        || FoWHelper.getTilePositionsToShow(game, player).contains(tile.getPosition()))
                .sorted(Comparator.comparing(Tile::getPosition))
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + "placeOneNDone_dontskip_" + asyncId + "_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player),
                        FactionEmojis.Ghost))
                .toList();
    }

    @ButtonHandler(PAGE)
    public static void page(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(PAGE.length()).split("\\|", 2);
        Tile active = game.getTileByPosition(game.getActiveSystem());
        UnitModel unit = player.getUnitFromAsyncID(parts[0]);
        if (!player.hasTech("resghoy") || active == null || unit == null || parts.length != 2) return;
        NewStuffHelper.turnPage(
                event,
                buttonID,
                message(player, unit),
                () -> destinations(game, player, active, parts[0]),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + PAGE + parts[0] + "|");
    }
}
