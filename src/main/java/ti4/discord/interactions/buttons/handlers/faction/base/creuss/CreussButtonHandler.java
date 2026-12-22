package ti4.discord.interactions.buttons.handlers.faction.base.creuss;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.map.TileBoundData;

@UtilityClass
class CreussButtonHandler {

    @ButtonHandler("creussHeroStep2_")
    public static void resolveGhostHeroStep2(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String position = buttonID.split("_")[1];
        String position2 = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(position);
        Tile tile2 = game.getTileByPosition(position2);

        tile.setPosition(position2);
        tile2.setPosition(position);
        game.setTile(tile);
        game.setTile(tile2);
        TileBoundData.move(game, position, position2, true);
        for (Player p2 : game.getRealPlayers()) {
            if (p2.getHomeSystemPosition().equals(tile2.getPosition())) {
                p2.setHomeSystemPosition(tile.getPosition());
            } else if (p2.getHomeSystemPosition().equals(tile.getPosition())) {
                p2.setHomeSystemPosition(tile2.getPosition());
            }
        }
        game.rebuildTilePositionAutoCompleteList();
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("common.faction.creuss.hero.swapped")
                        .with("player", player.getRepresentationUnfogged())
                        .with("from", tile2.getRepresentationForButtons(game, player))
                        .with("to", tile.getRepresentationForButtons(game, player))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("creussHeroStep1_")
    public static void getGhostHeroTilesStep2(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos1 = buttonID.split("_")[1];
        List<Button> buttons = new ArrayList<>();
        Tile tile1 = game.getTileByPosition(pos1);
        for (Tile tile : game.getTileMap().values()) {
            if (tile.getPosition().contains("t")
                    || tile.getPosition().contains("b")
                    || tile == tile1
                    || tile.isFracture()) {
                continue;
            }
            if (FoWHelper.doesTileHaveWHs(game, tile.getPosition()) || FoWHelper.playerHasUnitsInSystem(player, tile)) {
                buttons.add(Buttons.gray(
                        "creussHeroStep2_" + pos1 + "_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("common.faction.creuss.hero.chooseSwap")
                        .with("player", player.getRepresentationUnfogged())
                        .with("system", tile1.getRepresentationForButtons(game, player))
                        .build(game),
                buttons);
        ButtonHelper.deleteMessage(event);
    }
}
