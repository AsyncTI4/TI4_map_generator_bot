package ti4.game.persistence;

import static org.apache.commons.lang3.StringUtils.*;
import static ti4.game.persistence.GamePersistenceKeys.*;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringTokenizer;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.internal.utils.tuple.ImmutablePair;
import net.dv8tion.jda.internal.utils.tuple.Pair;
import org.jetbrains.annotations.NotNull;
import ti4.draft.BagDraft;
import ti4.game.Game;
import ti4.game.GameStats;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ActionCardHelper.ACStatus;
import ti4.helpers.AliasHandler;
import ti4.helpers.Constants;
import ti4.helpers.DisplayType;
import ti4.helpers.Helper;
import ti4.helpers.Storage;
import ti4.helpers.StringHelper;
import ti4.helpers.TIGLHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.omega_phase.PriorityTrackHelper.PriorityTrackMode;
import ti4.i18n.SupportedLanguage;
import ti4.json.JsonMapperManager;
import ti4.json.UnitKeyMapKeyDeserializer;
import ti4.json.UnitKeyMapKeySerializer;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.BacklogTimeouts;
import ti4.model.BorderAnomalyHolder;
import ti4.model.MapPositionMapper;
import ti4.model.Mapper;
import ti4.model.TemporaryCombatModifierModel;
import ti4.service.map.CustomHyperlaneService;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.service.tactical.TacticalActionDisplacementService;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

@UtilityClass
class GameLoadService {

    private static final Pattern PEEKED_OBJECTIVE_PATTERN = Pattern.compile("(?>([a-z_]+):((?>\\d+,)+);)");
    private static final JsonMapper mapper = JsonMapperManager.basic()
            .rebuild()
            .addModule(new SimpleModule()
                    .addKeySerializer(Units.UnitKey.class, new UnitKeyMapKeySerializer())
                    .addKeyDeserializer(Units.UnitKey.class, new UnitKeyMapKeyDeserializer()))
            .build();
    private static final Pattern EM_DASH_PATTERN = Pattern.compile("—");
    private static final String GAME_FILE_EXTENSION = Constants.TXT;

    record GameFolder(List<String> gameNames, Map<String, Long> lastModifiedMillis) {

        Set<String> savedSince(long sinceMillis) {
            return lastModifiedMillis.entrySet().stream()
                    .filter(entry -> entry.getValue() >= sinceMillis)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toUnmodifiableSet());
        }
    }

    static GameFolder scanGameFolder() {
        List<Path> gameFiles;
        try (Stream<Path> pathStream = Files.list(Storage.getGamesDirectory().toPath())) {
            gameFiles = pathStream
                    .filter(path -> path.toString().toLowerCase().endsWith(GAME_FILE_EXTENSION))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Map<String, Long> lastModifiedMillis = gameFiles.parallelStream()
                .collect(Collectors.toConcurrentMap(
                        GameLoadService::gameNameOf, GameLoadService::lastModifiedMillis, Math::max));
        List<String> gameNames = lastModifiedMillis.keySet().stream()
                .sorted(Comparator.reverseOrder())
                .toList();
        return new GameFolder(gameNames, Map.copyOf(lastModifiedMillis));
    }

    private static String gameNameOf(Path gameFile) {
        return stripGameFileExtension(gameFile.getFileName().toString()).toLowerCase();
    }

    private static long lastModifiedMillis(Path path) {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        } catch (NoSuchFileException e) {
            return Long.MIN_VALUE;
        } catch (IOException e) {
            return Long.MAX_VALUE;
        }
    }

    static List<String> loadGameNames() {
        try (Stream<Path> pathStream = Files.list(Storage.getGamesDirectory().toPath())) {
            return pathStream
                    .filter(path -> path.toString().toLowerCase().endsWith(GAME_FILE_EXTENSION))
                    .map(Path::getFileName)
                    .map(Path::toString)
                    .map(GameLoadService::stripGameFileExtension)
                    .map(String::toLowerCase)
                    // newer games first
                    .sorted(Comparator.reverseOrder())
                    .toList();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static final Set<String> reportedUnreadableFiles = ConcurrentHashMap.newKeySet();

    @Nullable
    static Game load(String gameName) {
        Game game = GameFileLockManager.wrapWithReadLock(gameName, () -> {
            File gameFile = Storage.getGameFile(gameName + GAME_FILE_EXTENSION);
            return readGame(gameFile);
        });
        BacklogTimeouts.track(game);
        return game;
    }

    static boolean isKnownUnreadable(String gameName) {
        File gameFile = Storage.getGameFile(gameName + GAME_FILE_EXTENSION);
        return gameFile.exists() && reportedUnreadableFiles.contains(gameFile.getName());
    }

    private static String stripGameFileExtension(String fileName) {
        return fileName.substring(0, fileName.length() - GAME_FILE_EXTENSION.length());
    }

    @Nullable
    private static Game readGame(@NotNull File gameFile) {
        if (!gameFile.exists()) {
            BotLogger.critical("Could not load map, file does not exist: " + gameFile.getAbsolutePath());
            return null;
        }
        try {
            Game game = readGame(Files.readAllLines(gameFile.toPath(), Charset.defaultCharset()));
            reportedUnreadableFiles.remove(gameFile.getName());
            return game;
        } catch (Exception e) {
            if (reportedUnreadableFiles.add(gameFile.getName())) {
                BotLogger.critical(
                        "The game file " + gameFile.getName() + " could not be loaded and may be corrupt."
                                + " A bothelper can run `/bothelper reload_game` to restore it from its latest undo.",
                        e);
            }
            return null;
        }
    }

    static Game readGame(List<String> lines) {
        Game game = new Game();
        Iterator<String> gameFileLines = lines.iterator();
        game.setOwnerID(gameFileLines.next());
        game.setOwnerName(gameFileLines.next());
        game.setName(gameFileLines.next().toLowerCase());
        while (gameFileLines.hasNext()) {
            String data = gameFileLines.next();
            if (MAPINFO.equals(data)) {
                continue;
            }
            if (ENDMAPINFO.equals(data)) {
                break;
            }

            while (gameFileLines.hasNext()) {
                data = gameFileLines.next();
                if (GAMEINFO.equals(data)) {
                    continue;
                }
                if (ENDGAMEINFO.equals(data)) {
                    break;
                }
                readGameInfo(game, data);
            }

            while (gameFileLines.hasNext()) {
                String tmpData = gameFileLines.next();
                if (PLAYERINFO.equals(tmpData)) {
                    continue;
                }
                if (ENDPLAYERINFO.equals(tmpData)) {
                    break;
                }
                Player player = null;
                while (gameFileLines.hasNext()) {
                    data = tmpData != null ? tmpData : gameFileLines.next();
                    tmpData = null;
                    if (PLAYER.equals(data)) {
                        player = game.addPlayer(gameFileLines.next(), gameFileLines.next());
                        continue;
                    }
                    if (ENDPLAYER.equals(data)) {
                        break;
                    }
                    readPlayerInfo(player, data, game);
                }
            }
        }
        Map<String, Tile> tileMap = getTileMap(gameFileLines, game);
        game.setTileMap(tileMap);
        TransientGameInfoUpdater.update(game);
        return game;
    }

    private static Map<String, Tile> getTileMap(Iterator<String> gameFileLines, Game game) {
        Map<String, Tile> tileMap = new HashMap<>();
        while (gameFileLines.hasNext()) {
            String tileData = gameFileLines.next();
            if (TILE.equals(tileData)) {
                continue;
            }
            if (ENDTILE.equals(tileData)) {
                continue;
            }
            if (tileData.isEmpty()) {
                continue;
            }
            Tile tile = readTile(tileData);
            if (tile != null) {
                tileMap.put(tile.getPosition(), tile);
            } else {
                BotLogger.error(
                        new LogOrigin(game),
                        "Error loading Map: `" + game.getName() + "` -> Tile is null: `" + tileData
                                + "` - tile will be skipped - check save file");
            }

            while (gameFileLines.hasNext()) {
                String tmpData = gameFileLines.next();
                if (UNITHOLDER.equals(tmpData)) {
                    continue;
                }
                if (ENDUNITHOLDER.equals(tmpData)) {
                    break;
                }
                String unitHolderName = null;
                while (gameFileLines.hasNext()) {
                    String data = tmpData != null ? tmpData : gameFileLines.next();
                    tmpData = null;
                    if (UNITS.equals(data)) {
                        unitHolderName = gameFileLines.next().toLowerCase();
                        if (tile != null) {
                            boolean found = false;
                            for (String tp : Constants.TOKEN_PLANETS) {
                                if (unitHolderName.equals(tp)) {
                                    Helper.addTokenPlanetToTile(game, tile, tp);
                                    found = true;
                                }
                            }
                            if (!found && !tile.isSpaceHolderValid(unitHolderName)) {
                                BotLogger.warning(
                                        new LogOrigin(game), "Invalid UnitHolder detected: " + unitHolderName);
                            }
                        }
                        continue;
                    }
                    if (ENDUNITS.equals(data)) {
                        break;
                    }
                    readUnit(game, tile, data, unitHolderName);
                }

                while (gameFileLines.hasNext()) {
                    String data = gameFileLines.next();
                    if (PLANET_TOKENS.equals(data)) {
                        continue;
                    }
                    if (PLANET_ENDTOKENS.equals(data)) {
                        break;
                    }
                    readPlanetTokens(tile, data, unitHolderName);
                }
            }

            while (gameFileLines.hasNext()) {
                String data = gameFileLines.next();
                if (TOKENS.equals(data)) {
                    continue;
                }
                if (ENDTOKENS.equals(data)) {
                    break;
                }
                if (tile != null && data.startsWith(FOW_VISION_GRANT + " ")) {
                    tile.setFowVisionGrant(Helper.getListFromCSV(data.substring(FOW_VISION_GRANT.length() + 1)));
                }
            }
        }
        return tileMap;
    }

    private static void readGameInfo(Game game, String data) {
        String[] tokenizer = data.split(" ", 2);
        if (tokenizer.length == 2) {
            String identification = tokenizer[0];
            String info = tokenizer[1];
            switch (identification) {
                case Constants.LATEST_COMMAND -> game.setLatestCommand(info);
                case Constants.LATEST_OUTCOME_VOTED_FOR -> game.setLatestOutcomeVotedFor(info);
                case Constants.PHASE_OF_GAME -> game.setPhaseOfGame(info);
                case Constants.SO -> game.setSecretObjectives(getCardList(info));
                case Constants.AC -> game.setActionCards(getCardList(info));
                case Constants.HYDROMORPHIC_CARDS -> game.setHydromorphicCards(getCardList(info));
                case Constants.PO1 -> game.setPublicObjectives1(getCardList(info));
                case Constants.PO2 -> game.setPublicObjectives2(getCardList(info));
                case Constants.PO1PEAKABLE -> game.setPublicObjectives1Peekable(getCardList(info));
                case Constants.SAVED_BUTTONS -> game.setSavedButtons(getCardList(info));
                case Constants.PO2PEAKABLE -> game.setPublicObjectives2Peekable(getCardList(info));
                case Constants.PO1PEEKED -> game.setPublicObjectives1Peeked(loadPeekedPublicObjectives(info));
                case Constants.PO2PEEKED -> game.setPublicObjectives2Peeked(loadPeekedPublicObjectives(info));
                case Constants.EXPEDITION_TECHSKIP -> game.getExpeditions().setTechSkip(info);
                case Constants.EXPEDITION_TRADEGOODS -> game.getExpeditions().setTradeGoods(info);
                case Constants.EXPEDITION_FIVERES -> game.getExpeditions().setFiveRes(info);
                case Constants.EXPEDITION_FIVEINF -> game.getExpeditions().setFiveInf(info);
                case Constants.EXPEDITION_SECRET -> game.getExpeditions().setSecret(info);
                case Constants.EXPEDITION_ACTIONCARDS -> game.getExpeditions().setActionCards(info);
                case Constants.SO_TO_PO -> game.setSoToPoList(getCardList(info));
                case Constants.PURGED_PN -> game.setPurgedPNs(getCardList(info));
                case Constants.REVEALED_PO -> game.setRevealedPublicObjectives(getParsedCards(info));
                case Constants.CUSTOM_PO_VP -> game.setCustomPublicVP(getParsedCards(info));
                case Constants.SCORED_PO -> game.setScoredPublicObjectives(getParsedCardsForScoredPO(info));
                case Constants.AC_DECK_ID -> game.setAcDeckID(info);
                case Constants.SO_DECK_ID -> game.setSoDeckID(info);
                case Constants.STAGE_1_PUBLIC_DECK_ID -> game.setStage1PublicDeckID(info);
                case Constants.STAGE_2_PUBLIC_DECK_ID -> game.setStage2PublicDeckID(info);
                case Constants.MAP_TEMPLATE -> game.setMapTemplateID(info);
                case Constants.TECH_DECK_ID -> game.setTechnologyDeckID(info);
                case Constants.PINGED_SYSTEMS -> game.setListOfTilesPinged(getCardList(info));
                case Constants.RELIC_DECK_ID -> game.setRelicDeckID(info);
                case Constants.AGENDA_DECK_ID -> game.setAgendaDeckID(info);
                case Constants.EVENT_DECK_ID -> game.setEventDeckID(info);
                case Constants.EXPLORATION_DECK_ID -> game.setExplorationDeckID(info);
                case Constants.STRATEGY_CARD_SET -> {
                    if (Mapper.isValidStrategyCardSet(info)) {
                        game.setScSetID(info);
                    } else {
                        game.setScSetID("pok");
                    }
                }
                case Constants.ABILITY_DECK_ID -> game.setAbilitySpliceDeckID(info);
                case Constants.GENOME_DECK_ID -> game.setGenomeSpliceDeckID(info);
                case Constants.PARADIGM_DECK_ID -> game.setParadigmSpliceDeckID(info);
                case Constants.UNITUPGRADE_DECK_ID -> game.setUnitSpliceDeckID(info);
                case Constants.CUSTOM_ADJACENT_TILES -> {
                    Map<String, List<String>> adjacentTiles = getParsedCardsForScoredPO(info);
                    Map<String, List<String>> adjacentTilesMigrated = new LinkedHashMap<>();
                    for (Map.Entry<String, List<String>> entry : adjacentTiles.entrySet()) {
                        String key = entry.getKey();
                        List<String> migrated = new ArrayList<>(entry.getValue());
                        adjacentTilesMigrated.put(key, migrated);
                    }

                    game.setCustomAdjacentTiles(adjacentTilesMigrated);
                }
                case Constants.CUSTOM_HYPERLANE_DATA -> {
                    Map<String, String> customHyperlaneData = new LinkedHashMap<>();
                    StringTokenizer hyperlaneToken = new StringTokenizer(info, ";");
                    while (hyperlaneToken.hasMoreTokens()) {
                        StringTokenizer hyperlaneData = new StringTokenizer(hyperlaneToken.nextToken(), ",");
                        String position = hyperlaneData.nextToken();
                        String value = CustomHyperlaneService.decodeMatrix(hyperlaneData.nextToken());
                        customHyperlaneData.put(position, value);
                    }
                    game.setCustomHyperlaneData(customHyperlaneData);
                }
                case Constants.BORDER_ANOMALIES -> {
                    if ("[]".equals(info)) break;
                    var borderAnomalyHolders =
                            mapper.readValue(info, new TypeReference<List<BorderAnomalyHolder>>() {});
                    game.setBorderAnomalies(borderAnomalyHolders);
                }
                case Constants.ADJACENCY_OVERRIDES -> game.setAdjacentTileOverride(getParsedAdjacencyOverrides(info));
                case Constants.REVERSE_SPEAKER_ORDER -> game.setReverseSpeakerOrder("true".equals(info));
                case Constants.AGENDAS -> game.setAgendas(getCardList(info));
                case Constants.MANDATES -> game.setMandates(getCardList(info));
                case Constants.AC_DISCARDED -> game.setDiscardActionCards(getParsedCards(info));
                case Constants.AC_STATUS -> game.setDiscardActionCardStatus(getParsedCardStatus(info));
                case Constants.AC_PLAYED -> game.setPlayedActionCards(new LinkedHashSet<>(getCardList(info)));
                case Constants.AC_PURGED ->
                    game.setPurgedActionCards(
                            getParsedCards(info).keySet().stream().toList()); // @Deprecated
                case Constants.DISCARDED_AGENDAS -> game.setDiscardAgendas(getParsedCards(info));
                case Constants.SENT_AGENDAS -> game.setSentAgendas(getParsedCards(info));
                case Constants.LAW -> game.setLaws(getParsedCards(info));
                case Constants.EVENTS -> game.setEvents(getCardList(info));
                case Constants.EVENTS_IN_EFFECT -> game.setEventsInEffect(getParsedCards(info));
                case Constants.DISCARDED_EVENTS -> game.setDiscardedEvents(getParsedCards(info));
                case Constants.EXPLORE -> game.setExploreDeck(getCardList(info));
                case Constants.RELICS -> game.setRelics(getCardList(info));
                case Constants.DISCARDED_EXPLORES -> game.setExploreDiscard(getCardList(info));
                case Constants.LAW_INFO -> {
                    StringTokenizer actionCardToken = new StringTokenizer(info, ";");
                    Map<String, String> cards = new LinkedHashMap<>();
                    while (actionCardToken.hasMoreTokens()) {
                        StringTokenizer cardInfo = new StringTokenizer(actionCardToken.nextToken(), ",");
                        String id = cardInfo.nextToken();
                        String value = cardInfo.nextToken();
                        cards.put(id, value);
                    }
                    game.setLawsInfo(cards);
                }
                case Constants.SC_TRADE_GOODS -> {
                    StringTokenizer scTokenizer = new StringTokenizer(info, ";");
                    Map<Integer, Integer> strategyCardToTradeGoodCount = new LinkedHashMap<>();
                    while (scTokenizer.hasMoreTokens()) {
                        StringTokenizer cardInfo = new StringTokenizer(scTokenizer.nextToken(), ",");
                        Integer id = Integer.valueOf(cardInfo.nextToken());
                        Integer value = Integer.valueOf(cardInfo.nextToken());
                        strategyCardToTradeGoodCount.put(id, value);
                    }
                    game.setScTradeGoods(strategyCardToTradeGoodCount);
                }
                case Constants.SPEAKER -> game.setSpeakerUserID(info);
                case Constants.TYRANT -> game.setTyrantUserID(info);
                case Constants.ACTIVE_PLAYER -> game.setActivePlayerID(info);
                case Constants.ACTIVE_SYSTEM -> game.setActiveSystem(info);
                case Constants.AUTO_PING -> {
                    if (isNotBlank(info)) {
                        int pingHours = Integer.parseInt(info);
                        game.setAutoPing(pingHours != 0);
                        game.setAutoPingSpacer(pingHours);
                    }
                }
                case Constants.CURRENT_AGENDA_INFO -> game.setCurrentAgendaInfo(info);
                case Constants.CURRENT_ACDRAWSTATUS_INFO -> game.setCurrentACDrawStatusInfo(info);

                case Constants.LAST_ACTIVE_PLAYER_CHANGE -> {
                    if (isNotBlank(info)) {
                        long millis = Long.parseLong(info);
                        Date lastChange = new Date(millis);
                        game.setLastActivePlayerChange(lastChange);
                    }
                }
                case Constants.PLAYER_COUNT_FOR_MAP -> {
                    if (isBlank(info)) {
                        game.setPlayerCountForMap(6);
                    } else {
                        int playerCount = Integer.parseInt(info);
                        if (playerCount >= 1 && playerCount <= 30) {
                            game.setPlayerCountForMap(playerCount);
                        } else {
                            game.setPlayerCountForMap(6);
                        }
                    }
                }
                case Constants.SC_COUNT_FOR_MAP -> {
                    if (isBlank(info)) {
                        game.setStrategyCardsPerPlayer(1);
                    } else {
                        int scCount = Integer.parseInt(info);
                        if (scCount >= 1 && scCount <= 8) {
                            game.setStrategyCardsPerPlayer(scCount);
                        } else {
                            game.setStrategyCardsPerPlayer(1);
                        }
                    }
                }
                case Constants.ACTIVATION_COUNT -> {
                    if (isBlank(info)) {
                        game.setActivationCount(0);
                    } else {
                        int activationCount = Integer.parseInt(info);
                        game.setActivationCount(activationCount);
                    }
                }
                case Constants.VP_COUNT -> {
                    if (isBlank(info)) {
                        game.setVp(10);
                    } else {
                        int vpCount = Integer.parseInt(info);
                        game.setVp(vpCount);
                    }
                }
                case Constants.MAX_SO_COUNT -> {
                    if (isBlank(info)) {
                        game.setMaxSOCountPerPlayer(3);
                    } else {
                        int soCount = Integer.parseInt(info);
                        game.setMaxSOCountPerPlayer(soCount);
                    }
                }
                case Constants.DISPLAY_TYPE -> {
                    if (info.equals(DisplayType.stats.getValue())) {
                        game.setDisplayTypeForced(DisplayType.stats);
                    } else if (info.equals(DisplayType.map.getValue())) {
                        game.setDisplayTypeForced(DisplayType.map);
                    } else if (info.equals(DisplayType.all.getValue())) {
                        game.setDisplayTypeForced(DisplayType.all);
                    }
                }
                case Constants.SC_PLAYED -> {
                    StringTokenizer scPlayed = new StringTokenizer(info, ";");
                    while (scPlayed.hasMoreTokens()) {
                        StringTokenizer dataInfoTokens = new StringTokenizer(scPlayed.nextToken(), ",");
                        Integer scID = Integer.valueOf(dataInfoTokens.nextToken());
                        Boolean status = Boolean.parseBoolean(dataInfoTokens.nextToken());
                        game.setSCPlayed(scID, status);
                    }
                }
                case Constants.AGENDA_VOTE_INFO -> {
                    StringTokenizer voteInfoTokens = new StringTokenizer(info, ":");
                    while (voteInfoTokens.hasMoreTokens()) {
                        StringTokenizer dataInfoTokens = new StringTokenizer(voteInfoTokens.nextToken(), ",");
                        String outcome = null;
                        if (dataInfoTokens.hasMoreTokens()) {
                            outcome = dataInfoTokens.nextToken();
                        }
                        if (dataInfoTokens.hasMoreTokens()) {
                            String dataInfo = dataInfoTokens.nextToken();
                            game.setCurrentAgendaVote(outcome, dataInfo);
                        }
                    }
                }
                case Constants.CHECK_REACTS_INFO -> {
                    StringTokenizer reactInfoTokens = new StringTokenizer(info, ":");
                    while (reactInfoTokens.hasMoreTokens()) {
                        StringTokenizer dataInfoTokens = new StringTokenizer(reactInfoTokens.nextToken(), ",");
                        String outcome = null;
                        if (dataInfoTokens.hasMoreTokens()) {
                            outcome = dataInfoTokens.nextToken();
                        }
                        if (dataInfoTokens.hasMoreTokens()) {
                            String dataInfo = dataInfoTokens.nextToken();
                            game.setStoredValue(outcome, dataInfo);
                        }
                    }
                }
                case Constants.GAME_STATS -> game.setGameStats(mapper.readValue(info, GameStats.class));
                case Constants.THALNOS_UNITS -> {
                    StringTokenizer thalnosInfoTokens = new StringTokenizer(info, ":");
                    while (thalnosInfoTokens.hasMoreTokens()) {
                        StringTokenizer dataInfoTokens = new StringTokenizer(thalnosInfoTokens.nextToken(), ",");
                        String outcome = null;
                        if (dataInfoTokens.hasMoreTokens()) {
                            outcome = dataInfoTokens.nextToken();
                        }
                        if (dataInfoTokens.hasMoreTokens()) {
                            String dataInfo = dataInfoTokens.nextToken();
                            game.setSpecificThalnosUnit(outcome, Integer.parseInt(dataInfo));
                        }
                    }
                }
                case Constants.DISPLACED_UNITS_ACTIVATION_NEW -> {
                    Map<String, Map<UnitKey, List<Integer>>> displacedUnits =
                            mapper.readValue(info, new TypeReference<>() {});
                    TacticalActionDisplacementService.removeEmptyDisplacement(displacedUnits);
                    game.setTacticalActionDisplacement(displacedUnits);
                }
                case Constants.FOW_OPTIONS -> {
                    StringTokenizer fowOptions = new StringTokenizer(info, ";");
                    while (fowOptions.hasMoreTokens()) {
                        StringTokenizer dataInfoTokens = new StringTokenizer(fowOptions.nextToken(), ",");
                        String optionName = dataInfoTokens.nextToken();
                        String optionValue = dataInfoTokens.nextToken();
                        if (!FOWOption.exists(optionName)) continue;
                        game.setFowOption(FOWOption.fromString(optionName), Boolean.parseBoolean(optionValue));
                    }
                }
                case Constants.GAME_CUSTOM_NAME -> game.setCustomName(info);
                case Constants.PLAYERS_WHO_HIT_PERSISTENT_NO_AFTER -> game.setPlayersWhoHitPersistentNoAfter(info);
                case Constants.PLAYERS_WHO_HIT_PERSISTENT_NO_WHEN -> game.setPlayersWhoHitPersistentNoWhen(info);
                case Constants.TABLE_TALK_CHANNEL -> game.setTableTalkChannelID(info);
                case Constants.MAIN_GAME_CHANNEL -> game.setMainChannelID(info);
                case Constants.SAVED_CHANNEL -> game.setSavedChannelID(info);
                case Constants.SAVED_MESSAGE -> game.setSavedMessage(info);
                case Constants.BOT_MAP_CHANNEL -> game.setBotMapUpdatesThreadID(info);
                case Constants.GAME_LAUNCH_THREAD_ID -> game.setLaunchPostThreadID(info);

                // GAME MODES / SETTINGS
                case Constants.TIGL_GAME -> game.setCompetitiveTIGLGame(parseBooleanOrDefault(info, false));
                case Constants.HACK_ELECTION_STATUS ->
                    game.setHasHackElectionBeenPlayed(parseBooleanOrDefault(info, false));
                case Constants.CC_N_PLASTIC_LIMIT -> game.setCcNPlasticLimit(parseBooleanOrDefault(info, false));
                case Constants.BOT_FACTION_REACTS -> game.setBotFactionReacts(parseBooleanOrDefault(info, false));
                case Constants.BOT_COLOR_REACTS -> game.setBotColorReacts(parseBooleanOrDefault(info, false));
                case Constants.BOT_STRAT_REACTS -> game.setBotStratReacts(parseBooleanOrDefault(info, false));
                case Constants.HAS_HAD_A_STATUS_PHASE -> game.setHasHadAStatusPhase(parseBooleanOrDefault(info, false));
                case Constants.BOT_SHUSHING -> game.setBotShushing(parseBooleanOrDefault(info, false));
                case Constants.COMMUNITY_MODE -> game.setCommunityMode(parseBooleanOrDefault(info, false));
                case Constants.ALLIANCE_MODE -> game.setAllianceMode(parseBooleanOrDefault(info, false));
                case Constants.FOW_MODE -> game.setFowMode(parseBooleanOrDefault(info, false));
                case Constants.REPLACEMENT_MADE -> game.setReplacementMade(parseBooleanOrDefault(info, false));
                case Constants.NAALU_AGENT -> game.setNaaluAgent(parseBooleanOrDefault(info, false));
                case Constants.WARFARE_ACTION -> game.setWarfareAction(parseBooleanOrDefault(info, false));
                case Constants.L1_HERO -> game.setL1Hero(parseBooleanOrDefault(info, false));
                case Constants.NOMAD_COIN -> game.setNomadCoin(parseBooleanOrDefault(info, false));
                case Constants.FAST_SC_FOLLOW -> game.setFastSCFollowMode(parseBooleanOrDefault(info, false));
                case Constants.QUEUE_SO -> game.setQueueSO(parseBooleanOrDefault(info, false));
                case Constants.SHOW_BUBBLES -> game.setShowBubbles(parseBooleanOrDefault(info, false));
                // TODO: default false here vs true in GameProperties; a missing token reverts to legacy flow.
                case Constants.TRANSACTION_METHOD -> game.setNewTransactionMethod(parseBooleanOrDefault(info, false));
                case Constants.SHOW_GEARS -> game.setShowGears(parseBooleanOrDefault(info, false));
                case Constants.ONE_WAY_ADJACENCY -> game.setOneWayAdjacency(parseBooleanOrDefault(info, false));
                case Constants.WORMHOLE_TOKEN_MERGE -> game.setWormholeTokenMergeFrom(wormholeTokenMergeFrom(info));
                case Constants.SHOW_BANNERS -> game.setShowBanners(parseBooleanOrDefault(info, false));
                case Constants.SHOW_HEX_BORDERS -> game.setHexBorderStyle(info);
                case Constants.HOMEBREW_MODE -> game.setHomebrew(parseBooleanOrDefault(info, false));

                // OTHER GAME STATE
                case Constants.PURGED_FRAGMENTS -> {
                    if (isNotBlank(info)) {
                        int value = Integer.parseInt(info);
                        game.setNumberOfPurgedFragments(value);
                    }
                }
                case Constants.TEMPORARY_PING_DISABLE ->
                    game.setTemporaryPingDisable(parseBooleanOrDefault(info, false));
                case Constants.DOMINUS_ORB -> game.setDominusOrb(parseBooleanOrDefault(info, false));
                case Constants.COMPONENT_ACTION -> game.setComponentAction(parseBooleanOrDefault(info, false));
                case Constants.JUST_PLAYED_COMPONENT_AC ->
                    game.setJustPlayedComponentAC(parseBooleanOrDefault(info, false));
                case Constants.BASE_GAME_MODE -> game.setBaseGameMode(parseBooleanOrDefault(info, false));
                case Constants.THUNDERS_EDGE_MODE -> game.setThundersEdge(parseBooleanOrDefault(info, false));
                case Constants.TWILIGHTS_FALL_MODE -> game.setTwilightsFallMode(parseBooleanOrDefault(info, false));
                // setTwilightKart is Deprecated. Once removed, remove this case
                case Constants.TWILIGHT_KART -> game.setTwilightKart(parseBooleanOrDefault(info, false));
                case Constants.TK_DESTROYER_CUP -> game.setTkDestroyerCup(parseBooleanOrDefault(info, false));
                case Constants.TK_NOVA_CUP -> game.setTkNovaCup(parseBooleanOrDefault(info, false));
                case Constants.TF_BR -> game.setTfBr(parseBooleanOrDefault(info, false));
                case Constants.TWILIGHT_DS -> game.setTwilightDS(parseBooleanOrDefault(info, false));
                case Constants.LIGHT_FOG_MODE -> game.setLightFogMode(parseBooleanOrDefault(info, false));
                case Constants.CPTI_EXPLORE_MODE -> game.setCptiExploreMode(parseBooleanOrDefault(info, false));
                case Constants.RED_TAPE_MODE -> game.setRedTapeMode(parseBooleanOrDefault(info, false));
                case Constants.OMEGA_PHASE_MODE -> game.setOmegaPhaseMode(parseBooleanOrDefault(info, false));
                case Constants.HOMEBREW_SC_MODE -> game.setHomebrewSCMode(parseBooleanOrDefault(info, false));
                case Constants.INJECT_RULES_LINKS -> game.setInjectRulesLinks(parseBooleanOrDefault(info, false));
                case Constants.LANGUAGE_TAG ->
                    game.setLanguage(SupportedLanguage.fromTag(info).tag());
                case Constants.SPIN_MODE -> {
                    String value = "false".equalsIgnoreCase(info) ? "OFF" : info;
                    game.setSpinMode(value);
                }
                case Constants.SHOW_UNIT_TAGS -> game.setShowUnitTags(parseBooleanOrDefault(info, false));
                case Constants.SHOW_OWNED_PNS_IN_PLAYER_AREA ->
                    game.setShowOwnedPNsInPlayerArea(parseBooleanOrDefault(info, false));
                case Constants.STRAT_PINGS -> game.setStratPings(parseBooleanOrDefault(info, false));
                case Constants.TEXT_SIZE -> game.setTextSize(info);
                case Constants.ABSOL_MODE -> game.setAbsolMode(parseBooleanOrDefault(info, false));
                case Constants.PROMISES_PROMISES -> game.setPromisesPromisesMode(parseBooleanOrDefault(info, false));
                case Constants.FLAGSHIPPING -> game.setFlagshippingMode(parseBooleanOrDefault(info, false));
                case Constants.MILTYMOD_MODE -> game.setMiltyModMode(parseBooleanOrDefault(info, false));
                case Constants.SHOW_MAP_SETUP -> game.setShowMapSetup(parseBooleanOrDefault(info, false));
                case Constants.DISCORDANT_STARS_MODE -> game.setDiscordantStarsMode(parseBooleanOrDefault(info, false));
                case Constants.BLUE_REVERIE_MODE -> game.setBlueReverieMode(parseBooleanOrDefault(info, false));
                case Constants.UNCHARTED_SPACE_STUFF -> game.setUnchartedSpaceStuff(parseBooleanOrDefault(info, false));
                case Constants.LOST_LEGACIES_TILES -> game.setLostLegaciesTiles(parseBooleanOrDefault(info, false));
                case Constants.REFRACTURE_MODE -> game.setRefractureMode(parseBooleanOrDefault(info, false));
                case Constants.VERBOSITY -> game.setOutputVerbosity(info);
                case Constants.BETA_TEST_MODE -> game.setTestBetaFeaturesMode(parseBooleanOrDefault(info, false));
                case Constants.AGE_OF_EXPLORATION_MODE ->
                    game.setAgeOfExplorationMode(parseBooleanOrDefault(info, false));
                case Constants.FACILITIES_MODE -> game.setFacilitiesMode(parseBooleanOrDefault(info, false));
                case Constants.MINOR_FACTIONS_MODE -> game.setMinorFactionsMode(parseBooleanOrDefault(info, false));
                case Constants.HIDDEN_AGENDA_MODE -> game.setHiddenAgendaMode(parseBooleanOrDefault(info, false));
                case Constants.AGE_OF_COMMERCE_MODE -> game.setAgeOfCommerceMode(parseBooleanOrDefault(info, false));
                case Constants.ARTIFICIAL_GODS_MODE -> game.setArtificialGodsMode(parseBooleanOrDefault(info, false));
                case Constants.RESTRATEGISING_MODE -> game.setRestrategisingMode(parseBooleanOrDefault(info, false));
                case Constants.TOTAL_WAR_MODE -> game.setTotalWarMode(parseBooleanOrDefault(info, false));
                case Constants.STELLAR_ATOMICS_MODE -> game.setStellarAtomicsMode(parseBooleanOrDefault(info, false));
                case Constants.PLAYERS_CHOICE_MODE -> game.setPlayersChoiceMode(parseBooleanOrDefault(info, false));
                case Constants.DANGEROUS_WILDS_MODE -> game.setDangerousWildsMode(parseBooleanOrDefault(info, false));
                case Constants.AGE_OF_FIGHTERS_MODE -> game.setAgeOfFightersMode(parseBooleanOrDefault(info, false));
                case Constants.ZEALOUS_ORTHODOXY_MODE ->
                    game.setZealousOrthodoxyMode(parseBooleanOrDefault(info, false));
                case Constants.ADVENT_OF_THE_WARSUN_MODE ->
                    game.setAdventOfTheWarsunMode(parseBooleanOrDefault(info, false));
                case Constants.MERCENARIES_FOR_HIRE_MODE ->
                    game.setMercenariesForHireMode(parseBooleanOrDefault(info, false));
                case Constants.CULTURAL_EXCHANGE_PROGRAM_MODE ->
                    game.setCulturalExchangeProgramMode(parseBooleanOrDefault(info, false));
                case Constants.CONVENTIONS_OF_WAR_ABANDONED_MODE ->
                    game.setConventionsOfWarAbandonedMode(parseBooleanOrDefault(info, false));
                case Constants.RAPID_MOBILIZATION_MODE ->
                    game.setRapidMobilizationMode(parseBooleanOrDefault(info, false));
                case Constants.WILD_WILD_GALAXY_MODE -> game.setWildWildGalaxyMode(parseBooleanOrDefault(info, false));
                case Constants.FEAST_OR_FAMINE_MODE -> game.setFeastOrFamineMode(parseBooleanOrDefault(info, false));
                case Constants.SECRETS_ONLY_MODE -> game.setSecretsOnlyMode(parseBooleanOrDefault(info, false));
                case Constants.TACTICAL_FOG_MODE -> game.setTacticalFogMode(parseBooleanOrDefault(info, false));
                case Constants.WEIRD_WORMHOLES_MODE -> game.setWeirdWormholesMode(parseBooleanOrDefault(info, false));
                case Constants.COSMIC_CONVERGENCE_MODE ->
                    game.setCosmicConvergenceMode(parseBooleanOrDefault(info, false));
                case Constants.MUAAT_MANIA_MODE -> game.setMuaatManiaMode(parseBooleanOrDefault(info, false));
                case Constants.NO_FRACTURE -> game.setNoFractureMode(parseBooleanOrDefault(info, false));
                case Constants.CALL_OF_THE_VOID_MODE -> game.setCallOfTheVoidMode(parseBooleanOrDefault(info, false));
                case Constants.COSMIC_PHENOMENAE_MODE ->
                    game.setCosmicPhenomenaeMode(parseBooleanOrDefault(info, false));
                case Constants.MONUMENTS_TO_THE_AGES_MODE ->
                    game.setMonumentToTheAgesMode(parseBooleanOrDefault(info, false));
                case Constants.MONUMENTS_MODE -> game.setMonumentsMode(parseBooleanOrDefault(info, false));
                case Constants.CIVILIZED_SOCIETY_MODE ->
                    game.setCivilizedSocietyMode(parseBooleanOrDefault(info, false));
                case Constants.NO_SWAP_MODE -> game.setNoSwapMode(parseBooleanOrDefault(info, false));
                case Constants.VEILED_HEART_MODE -> game.setVeiledHeartMode(parseBooleanOrDefault(info, false));
                case Constants.LORE_MODE -> game.setLoreMode(parseBooleanOrDefault(info, false));
                case Constants.LIMITED_WHISPERS_MODE -> game.setLimitedWhispersMode(parseBooleanOrDefault(info, false));
                case Constants.WHISPERS_DISABLED -> game.setWhispersDisabled(parseBooleanOrDefault(info, false));
                case Constants.ORDINIAN_C1_MODE -> game.setOrdinianC1Mode(parseBooleanOrDefault(info, false));
                case Constants.LIBERATION_C4_MODE -> game.setLiberationC4Mode(parseBooleanOrDefault(info, false));
                case Constants.ERWANS_GAMBIT_MODE -> game.setErwansGambitMode(parseBooleanOrDefault(info, false));
                case Constants.VOTC_MODE -> game.setVotcMode(parseBooleanOrDefault(info, false));
                case Constants.SHOW_FULL_COMPONENT_TEXT ->
                    game.setShowFullComponentTextEmbeds(parseBooleanOrDefault(info, false));
                case Constants.GAME_HAS_ENDED -> game.setHasEnded(parseBooleanOrDefault(info, false));
                case Constants.CREATION_DATE_TIME -> game.setCreationDateTime(Long.parseLong(info));
                case Constants.CREATION_DATE -> game.setCreationDate(info);
                case Constants.ROUND -> {
                    if (isNotBlank(info)) {
                        game.setRound(Integer.parseInt(info));
                    }
                }
                case Constants.BUTTON_PRESS_COUNT -> {
                    if (isNotBlank(info)) {
                        game.setButtonPressCount(Integer.parseInt(info));
                    }
                }
                case Constants.EVENT_SEQUENCE_COUNTER -> {
                    if (isNotBlank(info)) {
                        game.setEventSequenceCounter(Long.parseLong(info));
                    }
                }
                case Constants.PENDING_SUB_EVENTS_JSON -> {
                    if (isNotBlank(info)) {
                        game.setPendingSubEventsJson(info);
                    }
                }
                case Constants.PENDING_MOVEMENT_STATE -> {
                    if (isNotBlank(info)) {
                        game.setPendingMovementState(info);
                    }
                }
                case Constants.LAST_PLAYER_STATE_JSON -> {
                    if (isNotBlank(info)) {
                        game.setLastPlayerStateJson(info);
                    }
                }
                case Constants.STARTED_DATE -> {
                    if (isNotBlank(info)) {
                        game.setStartedDate(Long.parseLong(info));
                    }
                }
                case REVISION_KEY -> game.setRevisionKey(info);
                case Constants.LAST_MODIFIED_DATE -> {
                    if (isNotBlank(info)) {
                        game.setLastModifiedDate(Long.parseLong(info));
                    }
                }
                case Constants.ENDED_DATE -> {
                    if (isNotBlank(info)) {
                        game.setEndedDate(Long.parseLong(info));
                    }
                }
                case Constants.IMAGE_GEN_COUNT -> {
                    if (isNotBlank(info)) {
                        int count = Integer.parseInt(info);
                        game.setMapImageGenerationCount(count);
                    }
                }
                case Constants.RUN_DATA_MIGRATIONS -> {
                    StringTokenizer migrationInfo = new StringTokenizer(info, ",");

                    while (migrationInfo.hasMoreTokens()) {
                        String migration = migrationInfo.nextToken();
                        game.addMigration(migration);
                    }
                }
                case Constants.BAG_DRAFT -> game.setBagDraft(BagDraft.generateDraft(info, game));
                case Constants.MILTY_DRAFT_MANAGER -> game.setMiltyDraftString(info); // We will parse this later
                case Constants.MILTY_DRAFT_SETTINGS -> game.setMiltyJson(info); // We will parse this later
                case Constants.DRAFT_MANAGER -> game.setDraftString(info); // We will parse this later
                case Constants.DRAFT_SYSTEM_SETTINGS ->
                    game.setDraftSystemSettingsJson(info); // We will parse this later
                case Constants.FRANKEN_DRAFT_SETTINGS -> game.setFrankenSettingsJson(info); // We will parse this later
                case Constants.BASE_GAME_MINI_MILTY_SETTINGS ->
                    game.setBaseGameMiniMiltySettingsJson(info); // We will parse this later
                case Constants.GAME_TAGS -> game.setTags(getCardList(info));
                case Constants.TIGL_RANK -> {
                    TIGLHelper.TIGLRank rank = TIGLHelper.TIGLRank.fromString(info);
                    game.setMinimumTIGLRankAtGameStart(rank);
                }
                case Constants.PRIORITY_TRACK_MODE -> game.setPriorityTrackMode(PriorityTrackMode.parse(info));
                case Constants.DEBT_POOL -> {
                    StringTokenizer actionCardToken = new StringTokenizer(info, ";");
                    Map<String, String> cards = new LinkedHashMap<>();
                    while (actionCardToken.hasMoreTokens()) {
                        StringTokenizer cardInfo = new StringTokenizer(actionCardToken.nextToken(), ",");
                        String id = cardInfo.nextToken();
                        String value = cardInfo.nextToken();
                        cards.put(id.replace("_", " "), value);
                    }
                    game.setAllDebtPoolIcons(cards);
                }
            }
        }
    }

    private static boolean parseBooleanOrDefault(String info, boolean def) {
        if (isBlank(info)) {
            return def;
        }
        return Boolean.parseBoolean(info);
    }

    private static List<String> getCardList(String tokenizer) {
        StringTokenizer cards = new StringTokenizer(tokenizer, ",");
        List<String> cardList = new ArrayList<>();
        while (cards.hasMoreTokens()) {
            cardList.add(cards.nextToken());
        }
        return cardList;
    }

    private static List<String> getParsedStrList(String tokenizer) {
        StringTokenizer data = new StringTokenizer(tokenizer, ",");
        List<String> output = new ArrayList<>();
        while (data.hasMoreTokens()) {
            String value = StringHelper.unescape(data.nextToken());
            output.add(value);
        }
        return output;
    }

    private static Map<String, String> getParsedStrStrMap(String tokenizer) {
        StringTokenizer mapdata = new StringTokenizer(tokenizer, ";");
        Map<String, String> data = new LinkedHashMap<>();
        while (mapdata.hasMoreTokens()) {
            StringTokenizer entry = new StringTokenizer(mapdata.nextToken(), ",");
            String id = entry.nextToken();
            String val = entry.hasMoreTokens() ? entry.nextToken() : "";
            data.put(id, val);
        }
        return data;
    }

    private static Map<String, Boolean> getParsedStrBoolMap(String tokenizer) {
        StringTokenizer mapdata = new StringTokenizer(tokenizer, ";");
        Map<String, Boolean> cards = new LinkedHashMap<>();
        while (mapdata.hasMoreTokens()) {
            StringTokenizer entry = new StringTokenizer(mapdata.nextToken(), ",");
            String id = entry.nextToken();
            Boolean val = Boolean.parseBoolean(entry.nextToken());
            cards.put(id, val);
        }
        return cards;
    }

    private static Map<String, Integer> getParsedStrIntMap(String tokenizer) {
        return getParsedCards(tokenizer);
    }

    private static Map<String, Integer> getParsedCards(String tokenizer) {
        StringTokenizer actionCardToken = new StringTokenizer(tokenizer, ";");
        Map<String, Integer> cards = new LinkedHashMap<>();
        while (actionCardToken.hasMoreTokens()) {
            StringTokenizer cardInfo = new StringTokenizer(actionCardToken.nextToken(), ",");
            String id = cardInfo.nextToken();
            Integer index = Integer.parseInt(cardInfo.nextToken());
            cards.put(id, index);
        }
        return cards;
    }

    private static Map<String, ACStatus> getParsedCardStatus(String tokenizer) {
        StringTokenizer actionCardToken = new StringTokenizer(tokenizer, ";");
        Map<String, ACStatus> cards = new LinkedHashMap<>();
        while (actionCardToken.hasMoreTokens()) {
            StringTokenizer cardInfo = new StringTokenizer(actionCardToken.nextToken(), ",");
            String id = cardInfo.nextToken();
            ACStatus status = switch (cardInfo.nextToken()) {
                case "garbozia" -> ACStatus.garbozia;
                case "ralnelbt" -> ACStatus.ralnelbt;
                case "morphabt" -> ACStatus.morphabt;
                case "purged" -> ACStatus.purged;
                default -> null;
            };
            cards.put(id, status);
        }
        return cards;
    }

    private static Map<String, List<String>> getParsedCardsForScoredPO(String tokenizer) {
        StringTokenizer po = new StringTokenizer(tokenizer, ";");
        Map<String, List<String>> scoredPOs = new LinkedHashMap<>();
        while (po.hasMoreTokens()) {
            StringTokenizer poInfo = new StringTokenizer(po.nextToken(), ",");
            String id = poInfo.nextToken();

            if (poInfo.hasMoreTokens()) {
                StringTokenizer userIDs = new StringTokenizer(poInfo.nextToken(), "-");
                List<String> userIDList = new ArrayList<>();
                while (userIDs.hasMoreTokens()) {
                    userIDList.add(userIDs.nextToken());
                }
                scoredPOs.put(id, userIDList);
            }
        }
        return scoredPOs;
    }

    private static Map<Pair<String, Integer>, String> getParsedAdjacencyOverrides(String tokenizer) {
        StringTokenizer override = new StringTokenizer(tokenizer, ";");
        Map<Pair<String, Integer>, String> overrides = new LinkedHashMap<>();
        while (override.hasMoreTokens()) {
            String[] overrideInfo = override.nextToken().split("-");
            String primaryTile = overrideInfo[0];
            String direction = overrideInfo[1];
            String secondaryTile = overrideInfo[2];

            Pair<String, Integer> primary = new ImmutablePair<>(primaryTile, Integer.parseInt(direction));
            overrides.put(primary, secondaryTile);
        }
        return overrides;
    }

    private static void readPlayerInfo(Player player, String data, Game game) {
        StringTokenizer tokenizer = new StringTokenizer(data, " ");
        if (tokenizer.countTokens() == 2) {
            data = tokenizer.nextToken();
            switch (data) {
                case Constants.FACTION -> player.setFaction(game, tokenizer.nextToken());
                case Constants.FACTION_EMOJI -> player.setFactionEmoji(tokenizer.nextToken());
                case Constants.FACTION_DISPLAY_NAME ->
                    player.setDisplayName(tokenizer.nextToken().replace("_", " "));
                case Constants.COLOR -> player.setColor(tokenizer.nextToken());
                case Constants.DECAL_SET -> player.setDecalSet(tokenizer.nextToken());
                case Constants.STATS_ANCHOR_LOCATION -> player.setPlayerStatsAnchorPosition(tokenizer.nextToken());
                case Constants.STATS_TRACKED_USER_ID -> player.setStatsTrackedUserID(tokenizer.nextToken());
                case Constants.STATS_TRACKED_USER_NAME ->
                    player.setStatsTrackedUserName(tokenizer.nextToken().replace("----", " "));
                case Constants.HS_TILE_POSITION -> player.setHomeSystemPosition(tokenizer.nextToken());
                case Constants.ALLIANCE_MEMBERS -> player.setAllianceMembers(tokenizer.nextToken());
                case Constants.ROLE_FOR_COMMUNITY -> player.setRoleIDForCommunity(tokenizer.nextToken());
                case Constants.PLAYER_PRIVATE_CHANNEL -> player.setPrivateChannelID(tokenizer.nextToken());
                case Constants.NOTEPAD -> player.setNotes(tokenizer.nextToken());
                case Constants.TACTICAL -> player.setTacticalCC(Integer.parseInt(tokenizer.nextToken()));
                case Constants.FLEET -> player.setFleetCC(Integer.parseInt(tokenizer.nextToken()));
                case Constants.STRATEGY -> player.setStrategicCC(Integer.parseInt(tokenizer.nextToken()));
                case Constants.TG -> player.setTg(Integer.parseInt(tokenizer.nextToken()));
                case Constants.ACTUAL_HITS -> player.setActualHits(Integer.parseInt(tokenizer.nextToken()));
                case Constants.EXPECTED_HITS_TIMES_10 ->
                    player.setExpectedHitsTimes10(Integer.parseInt(tokenizer.nextToken()));
                case Constants.TOTAL_EXPENSES -> player.setTotalExpenses(Integer.parseInt(tokenizer.nextToken()));
                case Constants.BONUS_SCORED_SECRETS ->
                    player.setBonusScoredSecrets(Integer.parseInt(tokenizer.nextToken()));
                case Constants.TURN_COUNT -> player.setInRoundTurnCount(Integer.parseInt(tokenizer.nextToken()));
                case Constants.DEBT + "2" -> {
                    StringTokenizer split = new StringTokenizer(tokenizer.nextToken(), "|");
                    String pool = split.nextToken().replace("_", " ");
                    StringTokenizer debtToken = new StringTokenizer(split.nextToken(), ";");
                    Map<String, Integer> debtTokens = new LinkedHashMap<>();
                    while (debtToken.hasMoreTokens()) {
                        StringTokenizer debtInfo = new StringTokenizer(debtToken.nextToken(), ",");
                        String color = debtInfo.nextToken();
                        Integer count = Integer.parseInt(debtInfo.nextToken());
                        debtTokens.put(color, count);
                    }
                    player.setDebtTokens(debtTokens, pool);
                }
                case Constants.DEBT -> {
                    StringTokenizer debtToken = new StringTokenizer(tokenizer.nextToken(), ";");
                    Map<String, Integer> debtTokens = new LinkedHashMap<>();
                    while (debtToken.hasMoreTokens()) {
                        StringTokenizer debtInfo = new StringTokenizer(debtToken.nextToken(), ",");
                        String color = debtInfo.nextToken();
                        Integer count = Integer.parseInt(debtInfo.nextToken());
                        debtTokens.put(color, count);
                    }
                    player.setDebtTokens(debtTokens);
                }
                case Constants.PLAYER_STORED_VALUES ->
                    player.setStoredValueMap(getParsedStrStrMap(tokenizer.nextToken()));
                case Constants.BREAKTHROUGHS -> player.setBreakthroughIDs(getParsedStrList(tokenizer.nextToken()));
                case Constants.BREAKTHROUGH_EXH_MAP ->
                    player.setBreakthroughExhausted(getParsedStrBoolMap(tokenizer.nextToken()));
                case Constants.BREAKTHROUGH_UNL_MAP ->
                    player.setBreakthroughUnlocked(getParsedStrBoolMap(tokenizer.nextToken()));
                case Constants.BREAKTHROUGH_ACTV_MAP ->
                    player.setBreakthroughActive(getParsedStrBoolMap(tokenizer.nextToken()));
                case Constants.BREAKTHROUGH_TGS_MAP ->
                    player.setBreakthroughTGs(getParsedStrIntMap(tokenizer.nextToken()));
                case Constants.STRATEGY_CARD ->
                    player.setSCs(new LinkedHashSet<>(getCardList(tokenizer.nextToken()).stream()
                            .map(Integer::valueOf)
                            .collect(Collectors.toSet())));
                case Constants.FOLLOWED_SC ->
                    player.setFollowedSCs(new HashSet<>(getCardList(tokenizer.nextToken()).stream()
                            .map(Integer::valueOf)
                            .collect(Collectors.toSet())));
                case Constants.COMMODITIES_TOTAL ->
                    player.setCommoditiesTotal(Math.max(0, Integer.parseInt(tokenizer.nextToken())));
                case Constants.COMMODITIES_BASE ->
                    player.setCommoditiesBase(Math.max(0, Integer.parseInt(tokenizer.nextToken())));
                case Constants.COMMODITIES -> player.loadCommodities(Integer.parseInt(tokenizer.nextToken()));
                case Constants.STASIS_INFANTRY -> player.setStasisInfantry(Integer.parseInt(tokenizer.nextToken()));
                case Constants.STASIS_FIGHTERS -> player.setStasisFighters(Integer.parseInt(tokenizer.nextToken()));
                case Constants.AUTO_SABO_PASS_MEDIAN ->
                    player.setAutoSaboPassMedian(Integer.parseInt(tokenizer.nextToken()));
                case Constants.CAPTURE -> {
                    UnitHolder unitHolder =
                            player.getNomboxTile().getUnitHolders().get(Constants.SPACE);
                    StringTokenizer unitTokens = new StringTokenizer(tokenizer.nextToken(), ";");
                    while (unitTokens.hasMoreTokens()) {
                        StringTokenizer unitInfo = new StringTokenizer(unitTokens.nextToken(), ",");
                        String id = unitInfo.nextToken();
                        Units.UnitKey unitKey = Units.parseID(id);
                        Integer number = Integer.parseInt(unitInfo.nextToken());
                        if (unitKey != null) unitHolder.addUnit(unitKey, number);
                    }
                }
                case Constants.AC -> {
                    StringTokenizer actionCardToken = new StringTokenizer(tokenizer.nextToken(), ";");
                    while (actionCardToken.hasMoreTokens()) {
                        StringTokenizer actionCardInfo = new StringTokenizer(actionCardToken.nextToken(), ",");
                        String id = actionCardInfo.nextToken();
                        Integer index = Integer.parseInt(actionCardInfo.nextToken());
                        player.setActionCard(id, index);
                    }
                }
                case Constants.HYDROMORPHIC_CARDS -> {
                    StringTokenizer hydromorphicCardToken = new StringTokenizer(tokenizer.nextToken(), ";");
                    while (hydromorphicCardToken.hasMoreTokens()) {
                        StringTokenizer hydromorphicCardInfo =
                                new StringTokenizer(hydromorphicCardToken.nextToken(), ",");
                        player.setHydromorphicCard(
                                hydromorphicCardInfo.nextToken(), Integer.parseInt(hydromorphicCardInfo.nextToken()));
                    }
                }
                case Constants.TOME_CARDS -> {
                    StringTokenizer tomeCardToken = new StringTokenizer(tokenizer.nextToken(), ";");
                    while (tomeCardToken.hasMoreTokens()) {
                        StringTokenizer tomeCardInfo = new StringTokenizer(tomeCardToken.nextToken(), ",");
                        player.setTomeCard(tomeCardInfo.nextToken(), Integer.parseInt(tomeCardInfo.nextToken()));
                    }
                }
                case Constants.TOME_CARD_IN_PLAY ->
                    player.setTomeCardInPlay(tokenizer.hasMoreTokens() ? tokenizer.nextToken() : "");
                case Constants.TOME_CARDS_INITIALIZED ->
                    player.setTomeCardsInitialized(Boolean.parseBoolean(tokenizer.nextToken()));
                case Constants.EVENTS -> {
                    StringTokenizer eventToken = new StringTokenizer(tokenizer.nextToken(), ";");
                    while (eventToken.hasMoreTokens()) {
                        StringTokenizer eventInfo = new StringTokenizer(eventToken.nextToken(), ",");
                        String id = eventInfo.nextToken();
                        Integer index = Integer.parseInt(eventInfo.nextToken());
                        player.setEvent(id, index);
                    }
                }
                case Constants.PLOT_CARDS -> {
                    StringTokenizer plotCardToken = new StringTokenizer(tokenizer.nextToken(), ";");
                    while (plotCardToken.hasMoreTokens()) {
                        StringTokenizer plotCardInfo = new StringTokenizer(plotCardToken.nextToken(), ",");
                        String id = plotCardInfo.nextToken();
                        Integer index = Integer.parseInt(plotCardInfo.nextToken());
                        player.setPlotCard(id, index);
                    }
                }
                case Constants.PLOT_FACTIONS -> {
                    StringTokenizer plotCardToken = new StringTokenizer(tokenizer.nextToken(), ";");
                    while (plotCardToken.hasMoreTokens()) {
                        StringTokenizer plotCardInfo = new StringTokenizer(plotCardToken.nextToken(), ",");
                        String id = plotCardInfo.nextToken();
                        while (plotCardInfo.hasMoreTokens()) {
                            String faction = plotCardInfo.nextToken();
                            player.setPlotCardFaction(id, faction);
                        }
                    }
                }

                case Constants.LIZHO_TRAP_CARDS -> {
                    StringTokenizer trapCardToken = new StringTokenizer(tokenizer.nextToken(), ";");
                    while (trapCardToken.hasMoreTokens()) {
                        StringTokenizer trapCardInfo = new StringTokenizer(trapCardToken.nextToken(), ",");
                        String id = trapCardInfo.nextToken();
                        Integer index = Integer.parseInt(trapCardInfo.nextToken());
                        player.setTrapCard(id, index);
                    }
                }
                case Constants.LIZHO_TRAP_PLANETS -> {
                    StringTokenizer trapCardToken = new StringTokenizer(tokenizer.nextToken(), ";");
                    while (trapCardToken.hasMoreTokens()) {
                        StringTokenizer trapCardInfo = new StringTokenizer(trapCardToken.nextToken(), ",");
                        String id = trapCardInfo.nextToken();
                        String planet = trapCardInfo.nextToken();
                        player.setTrapCardPlanet(id, planet);
                    }
                }
                case Constants.PROMISSORY_NOTES -> {
                    StringTokenizer pnToken = new StringTokenizer(tokenizer.nextToken(), ";");
                    player.clearPromissoryNotes();
                    while (pnToken.hasMoreTokens()) {
                        StringTokenizer pnInfo = new StringTokenizer(pnToken.nextToken(), ",");
                        String id = pnInfo.nextToken();
                        // MIGRATE ABSOL'S PS
                        if (game.isAbsolMode() && id.endsWith("_ps") && !id.startsWith("absol_")) id = "absol_" + id;
                        // END MIGRATE
                        Integer index = Integer.parseInt(pnInfo.nextToken());
                        player.setPromissoryNote(id, index);
                    }
                }
                case Constants.PROMISSORY_NOTES_OWNED ->
                    player.setPromissoryNotesOwned(new HashSet<>(Helper.getSetFromCSV(tokenizer.nextToken())));
                case Constants.PROMISSORY_NOTES_PLAY_AREA ->
                    player.setPromissoryNotesInPlayArea(getCardList(tokenizer.nextToken()));
                case Constants.UNITS_OWNED ->
                    player.setUnitsOwned(new HashSet<>(Helper.getSetFromCSV(tokenizer.nextToken())));
                case Constants.PLANETS ->
                    player.setPlanets(getCardList(
                            tokenizer.nextToken().replace("exhausted", "").replace("refreshed", "")));
                case Constants.PLANETS_EXHAUSTED -> player.setExhaustedPlanets(getCardList(tokenizer.nextToken()));
                case Constants.PLANETS_ABILITY_EXHAUSTED ->
                    player.setExhaustedPlanetsAbilities(getCardList(tokenizer.nextToken()));
                case Constants.TECH -> player.setTechs(getCardList(tokenizer.nextToken()));
                case Constants.SPENT_THINGS -> player.setSpentThingsThisWindow(getCardList(tokenizer.nextToken()));
                case Constants.BOMBARD_UNITS -> player.setBombardUnits(getCardList(tokenizer.nextToken()));
                case Constants.TRANSACTION_ITEMS -> player.setTransactionItems(getCardList(tokenizer.nextToken()));
                case Constants.TEAMMATE_IDS -> player.setTeamMateIDs(getCardList(tokenizer.nextToken()));
                case Constants.FACTION_TECH -> player.setFactionTechs(getCardList(tokenizer.nextToken()));
                case Constants.DRAFT_BAG -> player.loadCurrentDraftBag(getCardList(tokenizer.nextToken()));
                case Constants.DRAFT_QUEUE -> player.loadItemsToDraft(getCardList(tokenizer.nextToken()));
                case Constants.DRAFT_HAND -> player.loadDraftHand(getCardList(tokenizer.nextToken()));
                case Constants.ABILITIES -> player.setAbilities(new HashSet<>(getCardList(tokenizer.nextToken())));
                case Constants.MUTATIONS -> player.setMutations(new HashSet<>(getCardList(tokenizer.nextToken())));
                case Constants.EXHAUSTED_ABILITIES ->
                    player.setExhaustedAbilities(new HashSet<>(getCardList(tokenizer.nextToken())));
                case Constants.TECH_EXHAUSTED -> player.setExhaustedTechs(getCardList(tokenizer.nextToken()));
                case Constants.TECH_PURGED -> player.setPurgedTechs(getCardList(tokenizer.nextToken()));
                case Constants.RELICS -> player.setRelics(getCardList(tokenizer.nextToken()));
                case Constants.EXHAUSTED_RELICS -> player.setExhaustedRelics(getCardList(tokenizer.nextToken()));
                case Constants.MAHACT_CC -> player.setMahactCC(getCardList(tokenizer.nextToken()));
                case Constants.LEADERS -> {
                    String nextToken = tokenizer.nextToken();
                    if ("none".equals(nextToken)) {
                        player.setLeaders(new ArrayList<>());
                        break;
                    }
                    StringTokenizer leaderInfos = new StringTokenizer(nextToken, ";");
                    List<Leader> leaderList = new ArrayList<>();
                    while (leaderInfos.hasMoreTokens()) {
                        String[] split = leaderInfos.nextToken().split(",");
                        Leader leader = new Leader(split[0], split[1]);
                        leader.setTgCount(Integer.parseInt(split[2]));
                        leader.setExhausted(Boolean.parseBoolean(split[3]));
                        leader.setLocked(Boolean.parseBoolean(split[4]));
                        if (split.length == 6) {
                            leader.setActive(Boolean.parseBoolean(split[5]));
                        }
                        leaderList.add(leader);
                    }
                    player.setLeaders(leaderList);
                }
                case Constants.FOW_SYSTEMS -> {
                    StringTokenizer fowSystems = new StringTokenizer(tokenizer.nextToken(), ";");
                    while (fowSystems.hasMoreTokens()) {
                        String[] system = fowSystems.nextToken().split(",");
                        String position = system[0];
                        String tileID = system[1];
                        String label = system[2];
                        if (label != null)
                            label = EM_DASH_PATTERN.matcher(label).replaceAll(" "); // replace em dash with spaces
                        player.addFogTile(tileID, position, label);
                    }
                }
                case Constants.SO_SCORED -> {
                    StringTokenizer secrets = new StringTokenizer(tokenizer.nextToken(), ";");
                    while (secrets.hasMoreTokens()) {
                        StringTokenizer secretInfo = new StringTokenizer(secrets.nextToken(), ",");
                        String id = secretInfo.nextToken();
                        Integer index = Integer.parseInt(secretInfo.nextToken());
                        player.setSecretScored(id, index);
                    }
                }
                case Constants.SO -> {
                    StringTokenizer secrets = new StringTokenizer(tokenizer.nextToken(), ";");
                    while (secrets.hasMoreTokens()) {
                        StringTokenizer secretInfo = new StringTokenizer(secrets.nextToken(), ",");
                        String id = secretInfo.nextToken();
                        Integer index = Integer.parseInt(secretInfo.nextToken());
                        player.setSecret(id, index);
                    }
                }
                case Constants.PRODUCED_UNITS -> {
                    StringTokenizer secrets = new StringTokenizer(tokenizer.nextToken(), ";");
                    while (secrets.hasMoreTokens()) {
                        StringTokenizer secretInfo = new StringTokenizer(secrets.nextToken(), ",");
                        String id = secretInfo.nextToken();
                        int amount = Integer.parseInt(secretInfo.nextToken());
                        player.setProducedUnit(id, amount);
                    }
                }
                case Constants.UNIT_CAP -> {
                    StringTokenizer unitcaps = new StringTokenizer(tokenizer.nextToken(), ";");
                    while (unitcaps.hasMoreTokens()) {
                        StringTokenizer unitcap = new StringTokenizer(unitcaps.nextToken(), ",");
                        String id = unitcap.nextToken();
                        int cap = Integer.parseInt(unitcap.nextToken());
                        player.setUnitCap(id, cap);
                    }
                }

                case Constants.FRAGMENTS -> {
                    StringTokenizer fragments = new StringTokenizer(tokenizer.nextToken(), ",");
                    while (fragments.hasMoreTokens()) {
                        player.addFragment(fragments.nextToken());
                    }
                }

                case Constants.NUMBER_OF_TURNS -> player.setNumberOfTurns(Integer.parseInt(tokenizer.nextToken()));
                case Constants.TOTAL_TURN_TIME -> player.setTotalTurnTime(Long.parseLong(tokenizer.nextToken()));
                case Constants.FOG_FILTER,
                        Constants.FOG_GHOST_HEXES,
                        Constants.FOG_OVERVIEW_BOXES,
                        Constants.FOG_OVERVIEW_REACH,
                        Constants.FOG_OVERVIEW_CODES -> {
                    if (tokenizer.hasMoreTokens()) {
                        tokenizer.nextToken();
                    }
                }
                case Constants.PASSED -> player.setPassed(Boolean.parseBoolean(tokenizer.nextToken()));
                case Constants.READY_TO_PASS_BAG ->
                    player.setReadyToPassBag(Boolean.parseBoolean(tokenizer.nextToken()));
                case Constants.OPLUSPLUS_COUNCIL_CONFIRMED ->
                    player.setOplusplusCouncilConfirmed(Boolean.parseBoolean(tokenizer.nextToken()));
                case Constants.AUTO_PASS_WHENS_N_AFTERS ->
                    player.setAutoPassOnWhensAfters(Boolean.parseBoolean(tokenizer.nextToken()));
                case Constants.SEARCH_WARRANT -> player.setSearchWarrant(Boolean.parseBoolean(tokenizer.nextToken()));
                case Constants.DUMMY -> player.setDummy(Boolean.parseBoolean(tokenizer.nextToken()));
                case Constants.BOT_PLAYER -> player.setBotPlayer(Boolean.parseBoolean(tokenizer.nextToken()));
                case Constants.NPC -> player.setNpc(Boolean.parseBoolean(tokenizer.nextToken()));
                case Constants.BENTOR_HAS_FOUND_CFRAG ->
                    player.setHasFoundCulFrag(Boolean.parseBoolean(tokenizer.nextToken()));
                case Constants.BENTOR_HAS_FOUND_HFRAG ->
                    player.setHasFoundHazFrag(Boolean.parseBoolean(tokenizer.nextToken()));
                case Constants.BENTOR_HAS_FOUND_IFRAG ->
                    player.setHasFoundIndFrag(Boolean.parseBoolean(tokenizer.nextToken()));
                case Constants.BENTOR_HAS_FOUND_UFRAG ->
                    player.setHasFoundUnkFrag(Boolean.parseBoolean(tokenizer.nextToken()));
                case Constants.LANEFIR_ATS_COUNT -> player.setAtsCount(Integer.parseInt(tokenizer.nextToken()));
                case Constants.SARWEEN_COUNT -> player.setSarweenCounter(Integer.parseInt(tokenizer.nextToken()));
                case Constants.GHOST_COMMANDER_COUNT ->
                    player.setGhostCommanderCounter(Integer.parseInt(tokenizer.nextToken()));
                case Constants.AHK_SIEVER_GAINED_COUNT ->
                    player.setAhkSieverCommoditiesGained(Integer.parseInt(tokenizer.nextToken()));
                case Constants.AHK_SIEVER_CONVERTED_COUNT ->
                    player.setAhkSieverCommoditiesConverted(Integer.parseInt(tokenizer.nextToken()));
                case Constants.MAGEN_INFANTRY_COUNT ->
                    player.setMagenInfantryCounter(Integer.parseInt(tokenizer.nextToken()));
                case Constants.DACXIVE_COUNT -> player.setDacxiveCounter(Integer.parseInt(tokenizer.nextToken()));
                case Constants.YIN_SPINNER_COUNT ->
                    player.setYinSpinnerCounter(Integer.parseInt(tokenizer.nextToken()));
                case Constants.PILLAGE_COUNT -> player.setPillageCounter(Integer.parseInt(tokenizer.nextToken()));
                case Constants.PATH_TOKEN_COUNT -> player.setPathTokenCounter(Integer.parseInt(tokenizer.nextToken()));
                case Constants.HONOR_COUNT -> player.setHonorCounter(Integer.parseInt(tokenizer.nextToken()));
                case Constants.DISHONOR_COUNT -> player.setDishonorCounter(Integer.parseInt(tokenizer.nextToken()));
                case Constants.STEELBALANCE_COUNT ->
                    player.setSteelbalanceCounter(Integer.parseInt(tokenizer.nextToken()));
                case Constants.STARBALANCE_COUNT ->
                    player.setStarbalanceCounter(Integer.parseInt(tokenizer.nextToken()));
                case Constants.HARVEST_COUNT -> player.setHarvestCounter(Integer.parseInt(tokenizer.nextToken()));
                case Constants.CARDS_INFO_THREAD_CHANNEL_ID -> player.setCardsInfoThreadID(tokenizer.nextToken());
                case Constants.DRAFT_BAG_INFO_THREAD_CHANNEL_ID -> player.setBagInfoThreadID(tokenizer.nextToken());
                case Constants.PLAYER_NEW_TEMP_MODS -> {
                    StringTokenizer mods = new StringTokenizer(tokenizer.nextToken(), "|");
                    while (mods.hasMoreTokens()) {
                        player.addNewTempCombatMod(new TemporaryCombatModifierModel(mods.nextToken()));
                    }
                }
                case Constants.PLAYER_TEMP_MODS -> {
                    StringTokenizer mods = new StringTokenizer(tokenizer.nextToken(), "|");
                    while (mods.hasMoreTokens()) {
                        player.addTempCombatMod(new TemporaryCombatModifierModel(mods.nextToken()));
                    }
                }
                case Constants.ELIMINATED -> player.setEliminated(Boolean.parseBoolean(tokenizer.nextToken()));
                case Constants.TIGL_RANK -> {
                    String rankID = tokenizer.nextToken();
                    TIGLHelper.TIGLRank rank = TIGLHelper.TIGLRank.fromString(rankID);
                    player.setPlayerTIGLRankAtGameStart(rank);
                }
                case Constants.PRIORITY_TRACK -> player.setPriorityPosition(Integer.parseInt(tokenizer.nextToken()));
            }
        }
    }

    private static Tile readTile(String tileData) {
        StringTokenizer tokenizer = new StringTokenizer(tileData, " ");
        String tileID = AliasHandler.resolveTile(tokenizer.nextToken());
        String position = tokenizer.nextToken();
        if (!MapPositionMapper.isTilePositionValid(position)) return null;
        return new Tile(tileID, position);
    }

    private static void readUnit(Game game, Tile tile, String data, String unitHolderName) {
        if (tile == null) return;
        StringTokenizer tokenizer = new StringTokenizer(data, " ");
        UnitKey uk = Units.parseID(tokenizer.nextToken());
        List<String> nums = new ArrayList<>(Arrays.asList(tokenizer.nextToken().split(",")));
        List<Integer> counts = new ArrayList<>();
        for (String val : nums) {
            if (isNotBlank(val)) counts.add(Integer.parseInt(val));
        }
        for (int x = counts.size(); x < UnitState.values().length; x++) counts.add(0);
        if (!tile.getUnitHolders().containsKey(unitHolderName)) {
            BotLogger.error(
                    new LogOrigin(game),
                    "Invalid UnitHolder detected during load: " + tile.getTileID() + " / " + unitHolderName);
            return;
        }
        tile.getUnitHolders().get(unitHolderName).getUnitsByState().put(uk, counts);
    }

    private static void readPlanetTokens(Tile tile, String data, String unitHolderName) {
        if (tile == null) return;
        StringTokenizer tokenizer = new StringTokenizer(data, " ");
        if (tokenizer.hasMoreTokens()) {
            String token = tokenizer.nextToken();
            if (token.startsWith(Constants.COMMAND) || token.startsWith(Constants.SWEEP)) {
                tile.addCC(token);
            } else if (token.startsWith(Constants.CONTROL)) {
                tile.addControl(token, unitHolderName);
            } else {
                tile.addToken(token, unitHolderName);
            }
        }
    }

    private static Map<String, List<String>> loadPeekedPublicObjectives(String data) {
        Map<String, List<String>> peekedPublicObjectives = new LinkedHashMap<>();

        if (data.isEmpty()) {
            return peekedPublicObjectives;
        }

        Matcher matcher = PEEKED_OBJECTIVE_PATTERN.matcher(data);

        while (matcher.find()) {
            String po = matcher.group(1);
            List<String> playerIDs =
                    new ArrayList<>(Arrays.asList(matcher.group(2).split(",")));
            peekedPublicObjectives.put(po, playerIDs);
        }

        return peekedPublicObjectives;
    }

    private static int wormholeTokenMergeFrom(String info) {
        if ("true".equalsIgnoreCase(info)) return 2;
        try {
            return Integer.parseInt(info.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
