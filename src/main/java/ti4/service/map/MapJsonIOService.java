package ti4.service.map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.internal.utils.tuple.Pair;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.AliasHandler;
import ti4.helpers.Constants;
import ti4.helpers.URLReaderHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.image.io.ImageResources;
import ti4.json.JsonMapperManager;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.BorderAnomalyHolder;
import ti4.model.BorderAnomalyModel;
import ti4.model.MapPositionMapper;
import ti4.model.Mapper;
import ti4.service.fow.LoreService;
import ti4.service.fow.LoreService.LoreEntry;
import tools.jackson.databind.json.JsonMapper;

@UtilityClass
public class MapJsonIOService {
    private static final JsonMapper mapper = JsonMapperManager.basic()
            .rebuild()
            .changeDefaultPropertyInclusion(incl -> incl.withValueInclusion(JsonInclude.Include.NON_NULL))
            .build();

    @ModalHandler("importMapFromJSON")
    public void importMapFromJSON(ModalInteractionEvent event, Game game) {
        String url = event.getValue("url").getAsString();
        String jsonString = URLReaderHelper.readFromURL(url, event.getChannel());
        if (jsonString == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.mapJsonIO.failedReadJsonFromUrl"), Lang.of(game), game));
            return;
        }
        importMapFromJson(game, jsonString, event.getChannel());
    }

    public static String exportMapAsJson(
            GenericInteractionCreateEvent event,
            Game game,
            boolean includeTokens,
            boolean includeAttachments,
            boolean includeLore) {
        try {
            MapDataIO mapData = new MapDataIO();
            List<TileIO> tiles = new ArrayList<>();

            for (Tile tile : game.getTileMap().values()) {
                TileIO t = new TileIO();
                t.setPosition(tile.getPosition());
                t.setTileID(tile.getTileID());

                // tokens
                // NOTE: a fog-vision token's recipient grant (Space#getFowVisionGrant) is not exported, so a
                // restricted vision token round-trips as "visible to everyone". Export/import is GM-only in FoW.
                if (includeTokens
                        && tile.getSpaceUnitHolder() != null
                        && !tile.getSpaceUnitHolder().getTokenList().isEmpty()) {
                    t.setTokens(new ArrayList<>(tile.getSpaceUnitHolder().getTokenList()));
                }

                // custom hyperlane string if present
                String custom = game.getCustomHyperlaneData().get(tile.getPosition());
                if (custom != null) {
                    t.setCustomHyperlaneString(CustomHyperlaneService.toTypedMatrix(custom));
                }
                List<PortalSlot> portalSlots = HyperlanePortals.slotsOf(game, tile.getPosition());
                if (!portalSlots.isEmpty()) {
                    t.setPortals(HyperlanePortals.describe(portalSlots));
                }
                BridgeMatrix bridge = HyperlaneBridges.matrixOf(game, tile.getPosition());
                if (bridge != null) {
                    t.setBridgeLanes(CustomHyperlaneService.toTypedMatrix(bridge.stored()));
                }

                // border anomalies
                List<BorderAnomalyIO> baList = new ArrayList<>();
                for (BorderAnomalyHolder bah : game.getBorderAnomalies()) {
                    if (bah.getTile().equals(tile.getPosition())) {
                        BorderAnomalyIO bi = new BorderAnomalyIO();
                        bi.setDirection(bah.getDirection());
                        bi.setType(bah.getType());
                        baList.add(bi);
                    }
                }
                if (!baList.isEmpty()) {
                    t.setBorderAnomalies(baList);
                }

                // planets
                List<PlanetIO> pis = new ArrayList<>();
                for (Planet planet : tile.getPlanetUnitHolders()) {
                    boolean planetHasExportedData = false;
                    PlanetIO pi = new PlanetIO();
                    pi.setPlanetID(planet.getName());
                    if (includeAttachments
                            && planet.getAttachments() != null
                            && !planet.getAttachments().isEmpty()) {
                        pi.setAttachments(new ArrayList<>(planet.getAttachments()));
                        planetHasExportedData = true;
                    }
                    if (includeLore) {
                        List<LoreEntry> planetLore = LoreService.getEntriesForBase(game, planet.getName());
                        if (!planetLore.isEmpty()) {
                            pi.setPlanetLore(buildLoreIO(planetLore.getFirst()));
                            pi.setPlanetLoreEntries(buildLoreIOList(planetLore));
                            planetHasExportedData = true;
                        }
                    }
                    if (planetHasExportedData) {
                        pis.add(pi);
                    }
                }
                if (!pis.isEmpty()) {
                    t.setPlanets(pis);
                }

                // system lore
                if (includeLore) {
                    List<LoreEntry> systemLore = LoreService.getEntriesForBase(game, tile.getPosition());
                    if (!systemLore.isEmpty()) {
                        t.setSystemLore(buildLoreIO(systemLore.getFirst()));
                        t.setSystemLoreEntries(buildLoreIOList(systemLore));
                    }
                }

                // custom adjacencies / overrides
                if (game.getCustomAdjacentTiles().containsKey(tile.getPosition())) {
                    t.setCustomAdjacencies(
                            new ArrayList<>(game.getCustomAdjacentTiles().get(tile.getPosition())));
                }
                List<AdjacencyOverrideIO> overrides = new ArrayList<>();
                for (Pair<String, Integer> adjPair :
                        game.getAdjacentTileOverrides().keySet()) {
                    if (adjPair.getLeft().equals(tile.getPosition())) {
                        AdjacencyOverrideIO ai = new AdjacencyOverrideIO();
                        ai.setDirection(adjPair.getRight());
                        ai.setSecondary(game.getAdjacentTileOverrides().get(adjPair));
                        overrides.add(ai);
                    }
                }
                if (!overrides.isEmpty()) {
                    t.setAdjacencyOverrides(overrides);
                }

                tiles.add(t);
            }

            mapData.setMapInfo(tiles);
            MapSectorJsonService.exportSectors(game, mapData);

            if (includeLore) {
                Map<String, List<LoreIO>> phaseLore = new HashMap<>();
                for (String phase : LoreService.getPhaseTargetNames()) {
                    List<LoreEntry> entries = LoreService.getEntriesForBase(game, phase);
                    if (!entries.isEmpty()) {
                        phaseLore.put(phase, buildLoreIOList(entries));
                    }
                }
                if (!phaseLore.isEmpty()) {
                    mapData.setPhaseLore(phaseLore);
                }
            }

            return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(mapData);
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(game), "Failed to export map to JSON " + Constants.solaxPing(), e);
            return null;
        }
    }

    // Takes the JSON string directly, so tests can call it with an in-memory Game, without needing a
    // fake ModalInteractionEvent/URL fetch.
    public static boolean importMapFromJson(Game game, String jsonString, MessageChannel feedbackChannel) {
        StringBuilder errorSb = new StringBuilder();
        boolean imported = false;
        try {
            MapDataIO mapData = mapper.readValue(jsonString, MapDataIO.class);

            game.removeAllTiles();
            game.clearAdjacentTileOverrides();
            game.clearCustomAdjacentTiles();
            game.setBorderAnomalies(null);
            game.getCustomHyperlaneData().clear();
            HyperlaneBridges.clear(game);
            HyperlanePortals.clear(game);
            LoreService.clearLore(game);

            List<TileIO> placedTiles = new ArrayList<>();
            for (TileIO tileIO : mapData.getMapInfo()) {
                // Isolated per tile: an unexpected failure processing one tile must not abort the
                // rest of the map (or phase lore, handled after this loop) — it's reported and
                // skipped instead, same as every other per-item failure in this importer.
                try {
                    if (handleTile(tileIO, game, errorSb)) {
                        placedTiles.add(tileIO);
                        handleTokens(tileIO, game, errorSb);
                        handleCustomHyperlane(tileIO, game, errorSb);
                        handleBridgeLanes(tileIO, game, errorSb);
                        handlePortals(tileIO, game, errorSb);
                        handleBorderAnomalies(tileIO, game, errorSb);
                        handlePlanetAttachments(tileIO, game, errorSb);
                        handleAdjacencyOverrides(tileIO, game, errorSb);
                        handleCustomAdjacencies(tileIO, game, errorSb);
                    }
                } catch (Exception e) {
                    appendError(errorSb, tileIO, "unexpected error, tile skipped: " + e.getMessage());
                }
            }
            for (TileIO tileIO : placedTiles) {
                try {
                    handleSystemLore(tileIO, game, errorSb);
                } catch (Exception e) {
                    appendError(errorSb, tileIO, "unexpected error, system lore skipped: " + e.getMessage());
                }
                try {
                    handlePlanetLore(tileIO, game, errorSb);
                } catch (Exception e) {
                    appendError(errorSb, tileIO, "unexpected error, planet lore skipped: " + e.getMessage());
                }
            }
            try {
                handlePhaseLore(mapData, game, errorSb);
            } catch (Exception e) {
                errorSb.append("- phase lore: unexpected error, skipped: ")
                        .append(e.getMessage())
                        .append('\n');
            }
            try {
                MapSectorJsonService.importSectors(game, mapData, errorSb);
            } catch (Exception e) {
                errorSb.append("- sectors and galaxies: unexpected error, skipped: ")
                        .append(e.getMessage())
                        .append('\n');
            }

            imported = true;
            MessageHelper.sendMessageToChannel(
                    feedbackChannel, Texts.getBean().render(Msg.of("common.game.imported"), Lang.of(game), game));
            MessageHelper.sendMessageToChannelWithButtons(
                    feedbackChannel,
                    Texts.getBean().render(Msg.of("common.game.frontierPrompt"), Lang.of(game), game),
                    Arrays.asList(Buttons.green("addFrontierTokens", "Yes"), Buttons.DONE_DELETE_BUTTONS));
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(game), "Failed to import map from JSON " + Constants.solaxPing(), e);
            MessageHelper.sendMessageToChannel(
                    feedbackChannel,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.mapJsonIO.failedImportMapFromJson")
                                            .with("error", String.valueOf(e.getMessage())),
                                    Lang.of(game),
                                    game));
        }

        if (!errorSb.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    feedbackChannel,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.mapJsonIO.somePartsMapDidNot")
                                            .with("errorSb", String.valueOf(errorSb)),
                                    Lang.of(game),
                                    game));
        }
        return imported;
    }

    private static boolean handleTile(TileIO tileIO, Game game, StringBuilder sb) {
        if (!MapPositionMapper.isTilePositionValid(game, tileIO.getPosition())) {
            appendError(sb, tileIO, "Invalid tile position: " + tileIO.getPosition());
            return false;
        }

        String tileID = AliasHandler.resolveTile(tileIO.getTileID());

        String tileName = Mapper.getTileID(tileID);
        if (tileName == null) {
            appendError(sb, tileIO, "Could not find tile: " + tileID);
            return false;
        }
        String tilePath = ImageResources.tile(tileName);
        if (tilePath == null) {
            appendError(sb, tileIO, "Could not find tile: " + tileID);
            return false;
        }

        Tile tile = new Tile(tileID, tileIO.getPosition());
        AddTileService.addTile(game, tile);

        return true;
    }

    private static void handleTokens(TileIO tileIO, Game game, StringBuilder sb) {
        if (tileIO.getTokens() == null) return;

        for (String token : tileIO.getTokens()) {
            Tile tile = game.getTileByPosition(tileIO.getPosition());
            String tokenFileName = token;
            if (!ImageResources.hasTokenImage(tokenFileName)) {
                tokenFileName = Mapper.getTokenID(token);
                if (!ImageResources.hasTokenImage(tokenFileName)) {
                    appendError(sb, tileIO, "Token not found: " + token);
                    continue;
                }
            }
            // NOTE: no fog-vision grant is imported (see export), so an imported fog-vision token reveals the
            // system to everyone. To re-restrict: /fow remove_vision_token, then /fow add_vision_token with targets.
            tile.getSpaceUnitHolder().addToken(tokenFileName);
        }
    }

    private static void handleCustomHyperlane(TileIO tileIO, Game game, StringBuilder sb) {
        if (tileIO.getCustomHyperlaneString() == null) return;

        String customHypeString = tileIO.getCustomHyperlaneString();
        if (!StringUtils.isBlank(customHypeString)) {
            if (!CustomHyperlaneService.isValidConnectionMatrix(customHypeString)) {
                appendError(sb, tileIO, "Hyperlane data `" + customHypeString + "` is invalid.");
                return;
            }
            CustomHyperlaneService.insertData(game, tileIO.getPosition(), customHypeString);
        }
    }

    private static void handlePortals(TileIO tileIO, Game game, StringBuilder sb) {
        String typed = tileIO.getPortals();
        if (StringUtils.isBlank(typed)) return;
        HyperlanePortals.trySet(game, tileIO.getPosition(), typed)
                .ifPresent(problem -> appendError(sb, tileIO, "Portals `" + typed + "`: " + problem));
    }

    private static void handleBridgeLanes(TileIO tileIO, Game game, StringBuilder sb) {
        String typed = tileIO.getBridgeLanes();
        if (StringUtils.isBlank(typed)) return;
        HyperlaneBridges.problemWith(game, tileIO.getPosition(), typed)
                .ifPresentOrElse(
                        problem -> appendError(sb, tileIO, "Bridge `" + typed + "`: " + problem),
                        () -> HyperlaneBridges.set(game, tileIO.getPosition(), typed));
    }

    private static void handleBorderAnomalies(TileIO tileIO, Game game, StringBuilder sb) {
        if (tileIO.getBorderAnomalies() == null) return;

        for (BorderAnomalyIO anomalyIO : tileIO.getBorderAnomalies()) {
            BorderAnomalyModel anomalyType = Mapper.resolveBorderAnomaly(anomalyIO.getType());

            if (anomalyType == null) {
                appendError(
                        sb,
                        tileIO,
                        "Invalid border anomaly: type=" + anomalyIO.getType() + ", direction="
                                + anomalyIO.getDirection());
                continue;
            }
            game.addBorderAnomaly(tileIO.getPosition(), anomalyIO.getDirection(), anomalyType.getId());
        }
    }

    private static void handleSystemLore(TileIO tileIO, Game game, StringBuilder sb) {
        List<LoreIO> entries = effectiveLoreEntries(tileIO.getSystemLoreEntries(), tileIO.getSystemLore());
        importLoreList(tileIO.getPosition(), entries, game, sb, "system lore at " + tileIO.getPosition());
    }

    private static void handlePlanetAttachments(TileIO tileIO, Game game, StringBuilder sb) {
        if (tileIO.getPlanets() == null) return;

        for (PlanetIO planetIO : tileIO.getPlanets()) {
            if (planetIO.getAttachments() == null) continue;

            for (String attachment : planetIO.getAttachments()) {
                String attachmentFileName = attachment;
                Tile tile = game.getTileByPosition(tileIO.getPosition());
                String attachmentPath = ImageResources.attachment(attachmentFileName);
                if (attachmentPath == null) {
                    attachmentFileName = Mapper.getAttachmentImagePath(attachment);
                    attachmentPath = ImageResources.attachment(attachmentFileName);
                    if (attachmentPath == null) {
                        appendError(sb, tileIO, "Attachment not found: " + attachment);
                        continue;
                    }
                }
                UnitHolder planetHolder = tile.getUnitHolderFromPlanet(planetIO.getPlanetID());
                if (planetHolder == null) {
                    appendError(sb, tileIO, "Planet unitHolder not found: " + planetIO.getPlanetID());
                    continue;
                }
                planetHolder.addToken(attachmentFileName);
            }
        }
    }

    private static void handlePlanetLore(TileIO tileIO, Game game, StringBuilder sb) {
        if (tileIO.getPlanets() == null) return;

        for (PlanetIO planetIO : tileIO.getPlanets()) {
            List<LoreIO> entries = effectiveLoreEntries(planetIO.getPlanetLoreEntries(), planetIO.getPlanetLore());
            importLoreList(planetIO.getPlanetID(), entries, game, sb, "planet lore for " + planetIO.getPlanetID());
        }
    }

    private static void handlePhaseLore(MapDataIO mapData, Game game, StringBuilder sb) {
        if (mapData.getPhaseLore() == null) return;

        for (Map.Entry<String, List<LoreIO>> phaseEntry : mapData.getPhaseLore().entrySet()) {
            importLoreList(
                    phaseEntry.getKey(), phaseEntry.getValue(), game, sb, "phase lore for " + phaseEntry.getKey());
        }
    }

    /** Prefers the full entry list (carries "#tag" siblings); falls back to the singular field
     *  wrapped as a one-element list for older exports/hand-written JSON. */
    private static List<LoreIO> effectiveLoreEntries(List<LoreIO> entries, LoreIO singular) {
        if (entries != null && !entries.isEmpty()) return entries;
        return singular == null ? List.of() : List.of(singular);
    }

    /**
     * Imports every entry in {@code entries} under {@code rawTarget} via
     * {@link LoreService#importValidatedLore}, which resolves the target, checks phase/trigger
     * pairing, auto-tags a collision with an entry already imported under the same bare target
     * (exactly what happens saving two modal entries on the same target), and reports effect-line
     * warnings — so a JSON entry gets the same validation a GM typing it in gets, instead of the
     * previous silent addLoreFromString path.
     */
    private static void importLoreList(
            String rawTarget, List<LoreIO> entries, Game game, StringBuilder sb, String label) {
        if (entries == null || entries.isEmpty()) return;
        if (rawTarget == null) {
            appendLoreError(sb, label, "(missing)", "missing position/planetID — all its lore entries were skipped");
            return;
        }

        for (LoreIO io : entries) {
            if (io == null || (StringUtils.isBlank(io.getLoreText()) && StringUtils.isBlank(io.getFooterText())))
                continue;

            // One entry's failure — expected (bad enum) or not (any other exception) — must not
            // stop the rest of this target's entries, or the target after it, from importing.
            try {
                LoreEntry candidate = new LoreEntry(LoreService.clean(io.getLoreText()));
                candidate.footerText = LoreService.clean(io.getFooterText());
                candidate.receiver = LoreService.RECEIVER.valueOf(io.getReceiver());
                candidate.trigger = LoreService.TRIGGER.valueOf(io.getTrigger());
                candidate.ping = LoreService.PING.valueOf(io.getPing());
                candidate.persistance = LoreService.PERSISTANCE.valueOf(io.getPersistance());
                candidate.fromRound = io.getFromRound() == null ? 0 : io.getFromRound();
                candidate.tillRound = io.getTillRound() == null ? 0 : io.getTillRound();

                LoreService.LoreImportResult result = LoreService.importValidatedLore(rawTarget, candidate, game);
                if (result.target() == null) {
                    appendLoreError(sb, label, rawTarget, "invalid target, phase/trigger mismatch, or text too long");
                } else {
                    for (String warning : result.warnings()) {
                        appendLoreError(sb, label, result.target(), "warning: " + warning);
                    }
                }
            } catch (IllegalArgumentException | NullPointerException e) {
                // NullPointerException: Enum.valueOf(null) when a receiver/trigger/ping/persistance
                // field is missing entirely, not just misspelled.
                appendLoreError(
                        sb, label, rawTarget, "unrecognized or missing receiver/trigger/ping/persistance value");
            } catch (Exception e) {
                appendLoreError(sb, label, rawTarget, "unexpected error, entry skipped: " + e.getMessage());
            }
        }
    }

    private static void appendLoreError(StringBuilder sb, String label, String target, String reason) {
        sb.append("- ")
                .append(label)
                .append(" '")
                .append(target)
                .append("': ")
                .append(reason)
                .append('\n');
    }

    private static LoreIO buildLoreIO(LoreEntry loreEntry) {
        LoreIO loreIO = new LoreIO();
        loreIO.setLoreText(loreEntry.loreText);
        loreIO.setFooterText(loreEntry.footerText);
        loreIO.setReceiver(loreEntry.receiver.toString());
        loreIO.setTrigger(loreEntry.trigger.toString());
        loreIO.setPing(loreEntry.ping.toString());
        loreIO.setPersistance(loreEntry.persistance.toString());
        loreIO.setFromRound(loreEntry.fromRound);
        loreIO.setTillRound(loreEntry.tillRound);
        return loreIO;
    }

    private static List<LoreIO> buildLoreIOList(List<LoreEntry> loreEntries) {
        List<LoreIO> out = new ArrayList<>();
        for (LoreEntry entry : loreEntries) {
            out.add(buildLoreIO(entry));
        }
        return out;
    }

    private static void handleAdjacencyOverrides(TileIO tileIO, Game game, StringBuilder sb) {
        if (tileIO.getAdjacencyOverrides() == null) return;

        for (AdjacencyOverrideIO adjacencyOverride : tileIO.getAdjacencyOverrides()) {
            game.addAdjacentTileOverride(
                    tileIO.getPosition(), adjacencyOverride.getDirection(), adjacencyOverride.getSecondary());
        }
    }

    private static void handleCustomAdjacencies(TileIO tileIO, Game game, StringBuilder sb) {
        if (tileIO.getCustomAdjacencies() == null) return;

        String primary = tileIO.getPosition();
        for (String secondary : tileIO.getCustomAdjacencies()) {

            List<String> customAdjacencies =
                    new ArrayList<>(game.getCustomAdjacentTiles().getOrDefault(primary, Collections.emptyList()));
            if (customAdjacencies.contains(secondary)) {
                continue;
            }

            customAdjacencies.add(secondary);
            game.addCustomAdjacentTiles(primary, customAdjacencies);
        }
    }

    private static void appendError(StringBuilder sb, TileIO tileIO, String message) {
        sb.append("- Error in tile ")
                .append(tileIO.getTileID())
                .append(" at position ")
                .append(tileIO.getPosition())
                .append(": ")
                .append(message)
                .append('\n');
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MapDataIO {
        private List<TileIO> mapInfo;
        // Keyed by phase pseudo-target name ("strategy"/"action"/"status"/"agenda") — see
        // LoreService.getPhaseTargetNames. Phase lore has no tile of its own, so it can't live in
        // any TileIO entry.
        private Map<String, List<LoreIO>> phaseLore;
        private Map<String, String> galaxies;
        private Integer sectorGap;
        private List<SectorListIO> sectors;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SectorListIO {
        private String name;
        private List<String> positions;
        private String type;
        private String centre;
        private Integer distance;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SectorIO {
        private String type;
        private Integer distance;
        private String name;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TileIO {
        private String position;
        private String tileID;
        private List<PlanetIO> planets;
        private List<String> tokens;
        private String customHyperlaneString;
        private String bridgeLanes;
        private String portals;
        private List<BorderAnomalyIO> borderAnomalies;
        private LoreIO systemLore;
        // Full set of entries sharing this position, including "#tag" siblings — systemLore above
        // is entry #1 kept for back-compat with older exports/importers that only read the
        // singular field. Import prefers this list when present; see effectiveLoreEntries.
        private List<LoreIO> systemLoreEntries;
        private List<String> customAdjacencies;
        private List<AdjacencyOverrideIO> adjacencyOverrides;
        private SectorIO sector;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PlanetIO {
        private String planetID;
        private List<String> attachments;
        private LoreIO planetLore;
        // See TileIO#systemLoreEntries.
        private List<LoreIO> planetLoreEntries;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class BorderAnomalyIO {
        private Integer direction;
        private String type;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AdjacencyOverrideIO {
        private String secondary;
        private Integer direction;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LoreIO {
        private String loreText;
        private String footerText;
        private String receiver;
        private String trigger;
        private String ping;
        private String persistance;
        private Integer fromRound;
        private Integer tillRound;
    }
}
