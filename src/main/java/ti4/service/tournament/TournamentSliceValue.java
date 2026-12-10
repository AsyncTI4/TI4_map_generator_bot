package ti4.service.tournament;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.model.MapTemplateModel;
import ti4.model.MapTemplateModel.MapTemplateTile;
import ti4.model.Mapper;
import ti4.model.TileHelper;
import ti4.service.draft.DraftTileManager;
import ti4.service.milty.MiltyDraftTile;

@UtilityClass
public class TournamentSliceValue {

    public enum Anomaly {
        ASTEROID_FIELD("asteroid field"),
        NEBULA("nebula"),
        GRAVITY_RIFT("gravity rift"),
        SUPERNOVA("supernova");

        public final String label;

        Anomaly(String label) {
            this.label = label;
        }
    }

    public record Slice(
            int optimalValue,
            int resources,
            int influence,
            int techSkips,
            int wormholes,
            int legendaries,
            Set<Anomaly> anomalies) {}

    public static Map<String, Slice> byUserId(Game game) {
        MapTemplateModel template = Mapper.getMapTemplate(game.getMapTemplateID());
        Map<String, Slice> slices = new LinkedHashMap<>();
        if (template == null || template.getTemplateTiles() == null) return slices;
        for (Player player : game.getRealAndEliminatedPlayers()) {
            Integer seat = seat(template, player.getHomeSystemTile());
            if (seat == null) continue;
            List<MiltyDraftTile> tiles = sliceTiles(game, template, seat);
            if (!tiles.isEmpty()) slices.put(player.getUserID(), describe(tiles));
        }
        return slices;
    }

    private static Integer seat(MapTemplateModel template, Tile home) {
        if (home == null) return null;
        return template.getTemplateTiles().stream()
                .filter(tile -> Boolean.TRUE.equals(tile.getHome()))
                .filter(tile -> home.getPosition().equals(tile.getPos()))
                .map(MapTemplateTile::getPlayerNumber)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private static List<MiltyDraftTile> sliceTiles(Game game, MapTemplateModel template, int seat) {
        List<MiltyDraftTile> tiles = new ArrayList<>();
        for (MapTemplateTile templateTile : template.getTemplateTiles()) {
            if (templateTile.getMiltyTileIndex() == null || !Objects.equals(templateTile.getPlayerNumber(), seat)) {
                continue;
            }
            Tile tile = game.getTileByPosition(templateTile.getPos());
            if (tile == null || TileHelper.getTileById(tile.getTileID()) == null) continue;
            tiles.add(DraftTileManager.findTile(tile.getTileID()));
        }
        return tiles;
    }

    static Slice describe(List<MiltyDraftTile> tiles) {
        int optimal = 0;
        int resources = 0;
        int influence = 0;
        int skips = 0;
        int wormholes = 0;
        int legendaries = 0;
        Set<Anomaly> anomalies = EnumSet.noneOf(Anomaly.class);
        for (MiltyDraftTile draftTile : tiles) {
            optimal += draftTile.getMiltyRes() + draftTile.getMiltyInf() + draftTile.getMiltyFlex();
            resources += draftTile.getResources();
            influence += draftTile.getInfluence();
            if (draftTile.hasAnyWormhole()) wormholes++;
            if (draftTile.isLegendary()) legendaries++;
            Tile tile = draftTile.getTile();
            for (Planet planet : tile.getPlanetUnitHolders()) {
                skips += planet.getTechSpecialities().size();
            }
            if (tile.isAsteroidField()) anomalies.add(Anomaly.ASTEROID_FIELD);
            if (tile.isNebula()) anomalies.add(Anomaly.NEBULA);
            if (tile.isGravityRift()) anomalies.add(Anomaly.GRAVITY_RIFT);
            if (tile.isSupernova()) anomalies.add(Anomaly.SUPERNOVA);
        }
        return new Slice(optimal, resources, influence, skips, wormholes, legendaries, anomalies);
    }
}
