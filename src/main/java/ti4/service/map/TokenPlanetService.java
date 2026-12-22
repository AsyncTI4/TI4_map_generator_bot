package ti4.service.map;

import java.awt.Point;
import java.util.Map;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.TokenModel;

public final class TokenPlanetService {
    public enum TokenPlanets {
        mirage,

        cradle,
        oasis,
        charontoken,
        avernus,
        oceanus,
        thundersedge,
        illusion,
        phantasm,

        // Luminous
        brokenplanet1,
        brokenplanet2,
        brokenplanet3,
        brokenplanet4,
        brokenplanet5,
        brokenplanet6,

        // Theodisi
        cineron,
        skarnath,
        lethara,
        gyraxis,
        loststation,
        illustrion,
        apollo,
        minerva,
        terminus,
    }

    public static String adsf() {
        return TokenPlanets.mirage.name();
    }

    private static boolean isTokenPlanet(String tokenOrPlanetName) {
        if (tokenOrPlanetName == null || tokenOrPlanetName.isBlank()) return false;
        if (Constants.TOKEN_PLANETS.contains(tokenOrPlanetName)) return true;

        TokenModel token = Mapper.getToken(tokenOrPlanetName);
        return token != null
                && token.getTokenPlanetName() != null
                && Constants.TOKEN_PLANETS.contains(token.getTokenPlanetName());
    }

    public static void moveTokenPlanet(Game game, Player player, Tile destination, String planetName) {
        Tile oldTile = game.getTileFromPlanet(planetName);
        if (oldTile == null) return;

        Planet oldPlanet = oldTile.getUnitHolderFromPlanet(planetName);
        if (oldPlanet == null) return;
        PlanetModel model = oldPlanet.getPlanetModel();

        // Move the UnitHolder over
        oldTile.getUnitHolders().remove(planetName);
        destination.getUnitHolders().put(planetName, oldPlanet);
        game.clearPlanetsCache();

        // Move the token over
        addTokenPlanetToTile(game, destination, planetName);
        String tokenID = Mapper.getTokenID(planetName);
        if (tokenID != null) {
            oldTile.getSpaceUnitHolder().removeToken(tokenID);
            destination.getSpaceUnitHolder().addToken(tokenID);
        }

        // Inform the player
        if (player != null) {
            String message = Msg.of("common.tokenPlanet.movedFromTo")
                    .with("player", player.getRepresentation())
                    .with("name", model.localizedName(Lang.of(game)))
                    .with("system", oldTile.getRepresentationForButtons(game, player))
                    .with("system2", destination.getRepresentationForButtons(game, player))
                    .build(game);
            if (Constants.AVERNUS.equalsIgnoreCase(planetName)
                    && !oldTile.getPosition().equals(destination.getPosition())) {
                message += "\n-# "
                        + Msg.of("common.stellarGenesis.fighterTransportReminder")
                                .build(game);
            }
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        }
    }

    public static void addTokenPlanetToTile(Game game, Tile tile, String planetName) {
        if (!isTokenPlanet(planetName) || tile.getUnitHolderFromPlanet(planetName) != null) return;

        Map<String, UnitHolder> unitHolders = tile.getUnitHolders();
        Point tokenPlanetPosition = Constants.TOKEN_PLANET_POSITION;
        if (tile.getTileModel().getNumPlanets() == 3) {
            tokenPlanetPosition = Constants.MIRAGE_TRIPLE_POSITION;
        }

        PlanetModel planetModel = Mapper.getPlanet(planetName);
        Point tokenPlanetCenter = new Point(71, 59);
        if (planetModel != null
                && planetModel.getPlanetLayout() != null
                && planetModel.getPlanetLayout().getCenterPosition() != null) {
            tokenPlanetCenter = planetModel.getPlanetLayout().getCenterPosition();
        }

        Point planetCenter =
                new Point(tokenPlanetPosition.x + tokenPlanetCenter.x, tokenPlanetPosition.y + tokenPlanetCenter.y);
        if ("thundersedge".equalsIgnoreCase(planetName)) {
            planetCenter = Constants.SPACE_CENTER_POSITION;
        }
        Planet planetObject = new Planet(planetName, planetCenter);
        unitHolders.put(planetName, planetObject);
    }

    public static void removeTokenPlanetFromTile(Game game, String planetName) {
        Tile tile = game.getTileFromPlanet(planetName);
        if (!isTokenPlanet(planetName) || tile == null) return;

        String tokenPath = Mapper.getTokenID(planetName);
        tile.getUnitHolders().remove(planetName);
        if (tokenPath != null) {
            tile.getSpaceUnitHolder().removeToken(tokenPath);
        }
    }
}
