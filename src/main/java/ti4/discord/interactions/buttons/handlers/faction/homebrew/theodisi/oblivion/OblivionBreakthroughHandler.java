package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion;

import java.util.List;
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
import ti4.helpers.Constants;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.map.AddTileService;

@UtilityClass
public class OblivionBreakthroughHandler {
    private static final String COSMIC_MANIFESTATIONS = "oblivionbt";
    private static final String COSMIC_MANIFESTATIONS_SYSTEM = "cosmicManifestationsSystem_";

    public static void startCosmicManifestations(GenericInteractionCreateEvent event, Game game, Player player) {
        List<Button> buttons = cosmicManifestationsButtons(game, player);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing() + " has no eligible system for _Cosmic Manifestations_.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationNoPing()
                        + ", choose a system adjacent to your home system to replace with a random red-backed tile.",
                NewStuffHelper.buttonPagination(
                        buttons, player.factionButtonChecker() + COSMIC_MANIFESTATIONS_SYSTEM, 0));
    }

    @ButtonHandler(COSMIC_MANIFESTATIONS_SYSTEM)
    public static void resolveCosmicManifestations(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String message = player.getRepresentationNoPing()
                + ", choose a system adjacent to your home system to replace with a random red-backed tile.";
        List<Button> buttons = cosmicManifestationsButtons(game, player);
        String buttonPrefix = player.factionButtonChecker() + COSMIC_MANIFESTATIONS_SYSTEM;
        if (NewStuffHelper.checkAndHandlePaginationChange(
                event, event.getMessageChannel(), buttons, message, buttonPrefix, buttonID)) {
            return;
        }
        String position = buttonID.substring(COSMIC_MANIFESTATIONS_SYSTEM.length());
        Tile replacedTile = game.getTileByPosition(position);
        if (!player.hasUnlockedBreakthrough(COSMIC_MANIFESTATIONS)
                || !isCosmicManifestationsTarget(game, player, replacedTile)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<String> drawnTiles = OblivionTileHelper.drawUnusedTiles(game, 1, null);
        if (drawnTiles.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("homebrew.oblivionBreakthrough.thereNoUnusedRedBacked")
                            .build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        String replacedTileId = replacedTile.getTileID();
        String replacedTileRepresentation = replacedTile.getRepresentationForButtons(game, player);
        Tile newTile = new Tile(drawnTiles.getFirst(), replacedTile.getPosition(), replacedTile.getSpaceUnitHolder());
        newTile.inheritFogData(replacedTile);
        newTile.removeToken(Mapper.getTokenID(Constants.FRONTIER), Constants.SPACE);
        AddTileService.addTile(game, newTile);
        OblivionTileHelper.purgeTiles(game, List.of(replacedTileId));
        if (newTile.getPlanetUnitHolders().isEmpty()) {
            newTile.addToken(Mapper.getTokenID(Constants.FRONTIER), Constants.SPACE);
        }
        game.clearPlanetsCache();

        message = Msg.of("homebrew.oblivionBreakthrough.replacedWithUsingCosmicManifestations")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("replacedTileRepresentation", replacedTileRepresentation)
                .with("system", newTile.getRepresentationForButtons(game, player))
                .build(game);
        if (newTile.getPlanetUnitHolders().isEmpty()) {
            message += Msg.of("homebrew.oblivionBreakthrough.frontier").build(game);
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> cosmicManifestationsButtons(Game game, Player player) {
        return game.getTileMap().values().stream()
                .filter(tile -> isCosmicManifestationsTarget(game, player, tile))
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + COSMIC_MANIFESTATIONS_SYSTEM + tile.getPosition(),
                        Msg.of("homebrew.oblivionBreakthrough.replace.button")
                                .with("system", tile.getRepresentationForButtons(game, player))
                                .build(game)))
                .toList();
    }

    private static boolean isCosmicManifestationsTarget(Game game, Player player, Tile tile) {
        Tile homeSystem = player.getHomeSystemTile();
        return tile != null
                && homeSystem != null
                && (tile.getTileModel() == null || !tile.getTileModel().isHyperlane())
                && tile.getPlanetUnitHolders().isEmpty()
                && Adjacency.of(game, player)
                        .forEffects()
                        .from(homeSystem.getPosition())
                        .contains(tile.getPosition());
    }
}
