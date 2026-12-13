package ti4.service.tournament;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;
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
import ti4.service.statistics.milty.MiltySeatRing;
import ti4.service.statistics.milty.SliceProfile;
import ti4.service.statistics.milty.SliceShapes;
import ti4.service.statistics.milty.SliceShapes.Shape;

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
            double value,
            int resources,
            int influence,
            int techSkips,
            int wormholes,
            int legendaries,
            Set<Anomaly> anomalies,
            Map<Shape, SliceProfile> shapes) {

        public Slice(
                double value,
                int resources,
                int influence,
                int techSkips,
                int wormholes,
                int legendaries,
                Set<Anomaly> anomalies) {
            this(value, resources, influence, techSkips, wormholes, legendaries, anomalies, Map.of());
        }

        Slice withShapes(Map<Shape, SliceProfile> shapes) {
            return new Slice(value, resources, influence, techSkips, wormholes, legendaries, anomalies, shapes);
        }
    }

    public static Map<String, Slice> byUserId(Game game) {
        MapTemplateModel template = Mapper.getMapTemplate(game.getMapTemplateID());
        Map<String, Slice> slices = new LinkedHashMap<>();
        if (template == null || template.getTemplateTiles() == null) return slices;
        for (Player player : game.getRealAndEliminatedPlayers()) {
            Integer seat = seat(template, player);
            if (seat == null) continue;
            List<MiltyDraftTile> tiles = sliceTiles(game, template, seat);
            if (!tiles.isEmpty()) {
                slices.put(player.getUserID(), describe(tiles).withShapes(shapes(game, template, seat)));
            }
        }
        return slices;
    }

    private static Integer seat(MapTemplateModel template, Player player) {
        return Stream.<Supplier<String>>of(
                        player::getHomeSystemPosition,
                        player::getPlayerStatsAnchorPosition,
                        () -> homeTilePosition(player))
                .map(Supplier::get)
                .filter(Objects::nonNull)
                .map(position -> templateSeat(template, position))
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private static String homeTilePosition(Player player) {
        Tile home = player.getHomeSystemTile();
        return home == null ? null : home.getPosition();
    }

    private static Integer templateSeat(MapTemplateModel template, String position) {
        return template.getTemplateTiles().stream()
                .filter(tile -> Boolean.TRUE.equals(tile.getHome()))
                .filter(tile -> position.equals(tile.getPos()))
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

    private static Map<Shape, SliceProfile> shapes(Game game, MapTemplateModel template, int seat) {
        int seats = Objects.requireNonNullElse(template.getPlayerCount(), 0);
        Integer flank = MiltySeatRing.flankingSeat(seat, seats, template, SliceShapes.FIFTH_TILE_INDEX);
        return SliceShapes.of(
                tileIdsInDraftOrder(game, template, seat),
                flank == null ? null : tileIdsInDraftOrder(game, template, flank));
    }

    private static List<String> tileIdsInDraftOrder(Game game, MapTemplateModel template, int seat) {
        String[] tileIds = new String[SliceShapes.SLICE_SIZE];
        for (MapTemplateTile templateTile : template.getTemplateTiles()) {
            Integer index = templateTile.getMiltyTileIndex();
            if (index == null || !Objects.equals(templateTile.getPlayerNumber(), seat)) continue;
            if (index < 0 || index >= tileIds.length) return null;
            Tile tile = game.getTileByPosition(templateTile.getPos());
            if (tile == null) return null;
            tileIds[index] = tile.getTileID();
        }
        return Arrays.stream(tileIds).anyMatch(Objects::isNull) ? null : List.of(tileIds);
    }

    static Slice describe(List<MiltyDraftTile> tiles) {
        double value = 0;
        int resources = 0;
        int influence = 0;
        int skips = 0;
        int wormholes = 0;
        int legendaries = 0;
        Set<Anomaly> anomalies = EnumSet.noneOf(Anomaly.class);
        for (MiltyDraftTile draftTile : tiles) {
            value += draftTile.abstractValue();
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
        return new Slice(Math.round(value * 10) / 10.0, resources, influence, skips, wormholes, legendaries, anomalies);
    }
}
