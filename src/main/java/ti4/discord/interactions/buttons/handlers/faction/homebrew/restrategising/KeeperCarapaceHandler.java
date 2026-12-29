package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class KeeperCarapaceHandler {
    private static final List<String> ATTACHMENTS = List.of(
            "attachment_keepercarapace.png",
            "attachment_keepercarapace2.png",
            "attachment_keepercarapace3.png",
            "attachment_keepercarapace4.png",
            "attachment_keepercarapace5.png",
            "attachment_keepercarapace6.png");

    public static boolean hasKeeper(Player player) {
        return player.hasAnyUnit("xxcha_pds", "xxcha_pds2");
    }

    public static boolean isCoexistencePlacement(Game game, Player player, String planetName) {
        Player controller = game.getPlayerThatControlsPlanet(planetName);
        return hasKeeper(player) && controller != null && controller != player;
    }

    public static void syncAttachments(Game game) {
        for (Tile tile : game.getTileMap().values()) {
            for (Planet planet : tile.getPlanetUnitHolders()) {
                int count = game.getRealPlayers().stream()
                        .filter(KeeperCarapaceHandler::hasKeeper)
                        .mapToInt(player -> planet.getUnitCount(UnitType.Pds, player))
                        .sum();
                for (int i = 0; i < ATTACHMENTS.size(); i++) {
                    if (i < count) planet.addToken(ATTACHMENTS.get(i));
                    else planet.removeToken(ATTACHMENTS.get(i));
                }
            }
        }
    }
}
