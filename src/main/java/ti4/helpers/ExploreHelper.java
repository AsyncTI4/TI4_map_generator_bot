package ti4.helpers;

import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.model.Mapper;

public final class ExploreHelper {

    public static boolean checkForMech(String planetName, Game game, Player player) {
        UnitHolder unitHolder = findUnitHolder(planetName, game);
        if (unitHolder == null) {
            return false;
        }
        UnitKey mechKey = Units.getUnitKey(UnitType.Mech, player.getColorID());
        return unitHolder.getUnitCount(mechKey) > 0;
    }

    public static boolean checkForInf(String planetName, Game game, Player player) {
        UnitHolder unitHolder = findUnitHolder(planetName, game);
        if (unitHolder == null) {
            return false;
        }
        UnitKey infKey = Units.getUnitKey(UnitType.Infantry, player.getColorID());
        return unitHolder.getUnitCount(infKey) > 0;
    }

    private static UnitHolder findUnitHolder(String planetName, Game game) {
        if (planetName == null) {
            return null;
        }
        Tile tile = game.getTile(AliasHandler.resolveTile(planetName));
        return tile == null ? null : tile.getUnitHolders().get(planetName);
    }

    public static String getUnitListEmojisOnPlanetForHazardousExplorePurposes(
            Game game, Player player, String planetID) {
        return getUnitListEmojisOnPlanetForHazardousExplorePurposes(game, player, planetID, SupportedLanguage.EN);
    }

    public static String getUnitListEmojisOnPlanetForHazardousExplorePurposes(
            Game game, Player player, String planetID, SupportedLanguage lang) {
        Planet planet = game.getUnitHolderFromPlanet(planetID);
        if (planet == null) {
            return "";
        }
        String planetName = Mapper.getPlanet(planetID) == null
                ? "`error?`"
                : Mapper.getPlanet(planetID).getName();
        String unitList = planet.getPlayersUnitListEmojisOnHolder(player);
        Msg units = unitList.isEmpty()
                ? Msg.of("explore.units.none")
                : Msg.of("explore.units.list").with("units", Arg.raw(unitList));
        String message = render(units.with("planet", Arg.raw(planetName)), lang, game);
        if (message.length() > 100) {
            return render(Msg.of("explore.units.many").with("planet", Arg.raw(planetName)), lang, game);
        }
        return message;
    }

    private static String render(Msg msg, SupportedLanguage lang, Game game) {
        return Texts.getBean().render(msg, lang, game);
    }
}
