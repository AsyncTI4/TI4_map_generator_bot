package ti4.model;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.apache.commons.collections4.CollectionUtils;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.helpers.AliasHandler;
import ti4.helpers.PatternHelper;
import ti4.helpers.Storage;
import ti4.i18n.FracturePositions;
import ti4.i18n.Msg;
import ti4.json.JsonMapperManager;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Source.ComponentSource;

public final class TileHelper {

    private static final Pattern TILE_WITH_NAME_PATTERN = Pattern.compile("^\\s*\\d{3} \\(\\w+\\)\\s*$");
    private static final Map<String, TileModel> tileIdsToTileModels = new HashMap<>();
    private static final Map<String, PlanetModel> planetIdsToPlanetModels = new HashMap<>();
    private static final Map<String, List<PlanetModel>> tileIdsToPlanetModels = new HashMap<>();

    public static void init() {
        initPlanetsFromJson();
        initTilesFromJson();
    }

    public static PlanetModel getPlanetById(String planetId) {
        return planetIdsToPlanetModels.get(planetId);
    }

    public static List<PlanetModel> getPlanetsByTileId(String tileId) {
        return tileIdsToPlanetModels.get(tileId);
    }

    public static TileModel getTileById(String tileId) {
        return tileIdsToTileModels.get(tileId);
    }

    public static Collection<String> getAllTileIds() {
        return tileIdsToTileModels.keySet();
    }

    public static Collection<TileModel> getAllTileModels() {
        return tileIdsToTileModels.values();
    }

    public static Collection<PlanetModel> getAllPlanetModels() {
        return planetIdsToPlanetModels.values();
    }

    private static void initPlanetsFromJson() {
        String resourcePath = Storage.getResourcePath() + File.separator + "planets" + File.separator;
        String storagePath = Storage.getStoragePath() + File.separator + "planets" + File.separator;
        List<File> files = new ArrayList<>();
        File[] storedFiles = new File(storagePath).listFiles();

        if (Optional.ofNullable(storedFiles).isPresent() && CollectionUtils.isNotEmpty(List.of(storedFiles))) {
            files.addAll(
                    Stream.of(storedFiles).filter(file -> !file.isDirectory()).toList());
        }
        files.addAll(Stream.of(new File(resourcePath).listFiles())
                .filter(file -> !file.isDirectory())
                .toList());

        List<String> badObjects = new ArrayList<>();
        files.forEach(file -> {
            try (FileInputStream fileInputStream = new FileInputStream(file)) {
                PlanetModel planet = JsonMapperManager.basic().readValue(fileInputStream, PlanetModel.class);
                planetIdsToPlanetModels.put(planet.getId(), planet);
                tileIdsToPlanetModels
                        .computeIfAbsent(planet.getTileId(), _ -> new ArrayList<>())
                        .add(planet);
                if (!planet.isValid()) {
                    badObjects.add(planet.getAlias());
                }
            } catch (Exception e) {
                BotLogger.error("Error reading planet from file:\n> " + file.getPath(), e);
            }
        });
        if (!badObjects.isEmpty())
            BotLogger.warning("The following **PlanetModel** are improperly formatted, but were imported anyway:\n> "
                    + String.join("\n> ", badObjects));
    }

    private static void initTilesFromJson() {
        String resourcePath = Storage.getResourcePath() + File.separator + "systems" + File.separator;
        String storagePath = Storage.getStoragePath() + File.separator + "systems" + File.separator;
        List<File> files = new ArrayList<>();
        File[] storedFiles = new File(storagePath).listFiles();

        if (Optional.ofNullable(storedFiles).isPresent() && CollectionUtils.isNotEmpty(List.of(storedFiles))) {
            files.addAll(Stream.of(storedFiles)
                    .filter(File::exists)
                    .filter(file -> !file.isDirectory())
                    .toList());
        }
        files.addAll(Stream.of(new File(resourcePath).listFiles())
                .filter(file -> !file.isDirectory())
                .toList());
        List<String> badObjects = new ArrayList<>();
        files.forEach(file -> {
            try (FileInputStream fileInputStream = new FileInputStream(file)) {
                TileModel tile = JsonMapperManager.basic().readValue(fileInputStream, TileModel.class);
                tileIdsToTileModels.put(tile.getId(), tile);
                if (!tile.isValid()) {
                    badObjects.add(tile.getAlias());
                }

                if (isDraftTile(tile)) {
                    duplicateDraftTiles(tile);
                }
            } catch (Exception e) {
                BotLogger.warning("Error reading tile from file:\n> " + file.getPath(), e);
            }
        });
        if (!badObjects.isEmpty())
            BotLogger.warning("The following **TileModel** are improperly formatted, but were imported anyway:\n> "
                    + String.join("\n> ", badObjects));
    }

    private static void duplicateDraftTiles(TileModel tile) {
        String color = PatternHelper.BLANK_WORD_PATTERN.matcher(tile.getAlias()).replaceAll("");
        String namePre =
                Character.toUpperCase(color.charAt(0)) + color.substring(1).toLowerCase() + ", draft tile ";

        for (int i = 0; i < 13; i++) {
            TileModel newTile = new TileModel();
            newTile.setId(color + i);
            newTile.setName(namePre + i);
            newTile.setAliases(new ArrayList<>(List.of(color + i)));
            newTile.setImagePath(tile.getImagePath());
            newTile.setWormholes(Collections.emptySet());
            newTile.setPlanets(Collections.emptyList());
            newTile.setSource(tile.getSource());
            tileIdsToTileModels.put(newTile.getId(), newTile);
        }
    }

    public static boolean isDraftTile(TileModel tile) {
        return tile.getImagePath().startsWith("draft_");
    }

    public static boolean isValidTile(String tileID) {
        return tileIdsToTileModels.containsKey(tileID);
    }

    public static boolean isLostLegaciesTile(TileModel tileModel) {
        if (tileModel == null || tileModel.getSource() != ComponentSource.theodisi) return false;
        String tileId = tileModel.getId();
        if (tileId == null || !tileId.startsWith("th")) return false;
        try {
            int tileNumber = Integer.parseInt(tileId.substring(2));
            return tileNumber >= 19 && tileNumber <= 48;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static boolean isValidPlanet(String planetID) {
        return planetIdsToPlanetModels.containsKey(planetID);
    }

    public static Tile getTile(GenericInteractionCreateEvent event, String tileNameOrPos, Game game) {
        tileNameOrPos = FracturePositions.canonical(tileNameOrPos);
        if (TILE_WITH_NAME_PATTERN.matcher(tileNameOrPos).matches()) {
            // If the tileNameOrPos is in the format "123 (XYZ)", we extract the position only
            tileNameOrPos = tileNameOrPos
                    .trim()
                    .substring(0, tileNameOrPos.indexOf(' '))
                    .trim();
        }

        String tileAlias = AliasHandler.resolveTile(tileNameOrPos);
        if (game.isTileDuplicated(tileAlias)) {
            if (event != null)
                MessageHelper.replyToMessage(
                        event,
                        Msg.of("cardsinfo.duplicateTileNameFoundPosition")
                                .with("tile", tileAlias)
                                .build(game));
            return null;
        }

        if (game.getTileByPosition(tileNameOrPos) != null) {
            return game.getTileByPosition(tileNameOrPos);
        }

        Tile tile = game.getTile(tileAlias);
        if (tile == null) {
            if (event != null)
                MessageHelper.replyToMessage(
                        event,
                        Msg.of("cardsinfo.tileMapNotFound")
                                .with("tile", String.valueOf(tileNameOrPos))
                                .build(game));
            return null;
        }
        return tile;
    }
}
