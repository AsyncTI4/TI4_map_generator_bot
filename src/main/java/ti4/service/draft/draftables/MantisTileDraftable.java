package ti4.service.draft.draftables;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map.Entry;
import java.util.Set;
import java.util.function.Consumer;
import lombok.Getter;
import lombok.Setter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.draft.items.BlueTileDraftItem;
import ti4.draft.items.RedTileDraftItem;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.settingsFramework.menus.DraftSystemSettings;
import ti4.helpers.settingsFramework.menus.MantisTileDraftableSettings;
import ti4.helpers.settingsFramework.menus.SettingsMenu;
import ti4.helpers.settingsFramework.menus.SourceSettings;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.GameMessageType;
import ti4.message.TaggedMessages;
import ti4.model.DraftErrataModel;
import ti4.model.MapTemplateModel;
import ti4.model.MapTemplateModel.MapTemplateTile;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.model.TileHelper;
import ti4.model.TileModel;
import ti4.model.TileModel.TileBack;
import ti4.service.draft.DraftButtonService;
import ti4.service.draft.DraftChoice;
import ti4.service.draft.DraftManager;
import ti4.service.draft.DraftMessages;
import ti4.service.draft.DraftTileManager;
import ti4.service.draft.Draftable;
import ti4.service.draft.DraftableType;
import ti4.service.draft.MantisMapBuildContext;
import ti4.service.draft.MantisMapBuildService;
import ti4.service.draft.PlayerDraftState;
import ti4.service.draft.PlayerSetupState;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.TileEmojis;
import ti4.service.milty.MiltyDraftTile;

public class MantisTileDraftable extends Draftable {

    // Used in drafting
    @Getter
    private final List<BlueTileDraftItem> blueTiles = new ArrayList<>();

    @Getter
    private final List<RedTileDraftItem> redTiles = new ArrayList<>();

    @Setter
    private Integer extraBlues;

    @Setter
    private Integer extraReds;

    // Used in map building
    @Getter
    @Setter
    private Integer mulligans;

    @Getter
    private final List<String> discardedTileIDs = new ArrayList<>();

    @Getter
    @Setter
    private String drawnTileId;

    @Getter
    private final List<String> mulliganTileIDs = new ArrayList<>();

    public static final DraftableType TYPE = DraftableType.of("MantisTile");
    private static final String ChoiceKeyPrefix = "tile";
    private static final String PICKED_TILES_PREFIX = "You picked the tiles: ";

    public DraftCategory getItemCategory(String choiceKey) {
        if (choiceKey == null) return null;
        String tileID = getItemId(choiceKey);
        if (tileID == null) return null;
        for (BlueTileDraftItem tile : blueTiles) {
            if (tile.getItemId().equals(tileID)) {
                return tile.getItemCategory();
            }
        }
        for (RedTileDraftItem tile : redTiles) {
            if (tile.getItemId().equals(tileID)) {
                return tile.getItemCategory();
            }
        }
        return null;
    }

    public static String getItemId(String choiceKey) {
        if (choiceKey == null) return null;
        if (!choiceKey.startsWith(ChoiceKeyPrefix)) return null;
        return choiceKey.substring(ChoiceKeyPrefix.length());
    }

    public DraftItem getDraftItem(String choiceKey) {
        String tileID = getItemId(choiceKey);
        if (tileID == null) return null;
        for (BlueTileDraftItem tile : blueTiles) {
            if (tile.getItemId().equals(tileID)) {
                return tile;
            }
        }
        for (RedTileDraftItem tile : redTiles) {
            if (tile.getItemId().equals(tileID)) {
                return tile;
            }
        }
        return null;
    }

    public static String makeChoiceKey(String tileId) {
        if (tileId == null) return null;
        return ChoiceKeyPrefix + tileId;
    }

    public int getTotalBluePerPlayer(MapTemplateModel mapTemplate) {
        if (mapTemplate == null) {
            return 0;
        }
        return mapTemplate.bluePerPlayer() + (extraBlues != null ? extraBlues : 0);
    }

    public int getTotalRedPerPlayer(MapTemplateModel mapTemplate) {
        if (mapTemplate == null) {
            return 0;
        }
        return mapTemplate.redPerPlayer() + (extraReds != null ? extraReds : 0);
    }

    @Override
    public DraftableType getType() {
        return TYPE;
    }

    @Override
    public String getDisplayName() {
        return "Mantis Tiles";
    }

    @Override
    public List<DraftChoice> getAllDraftChoices() {
        List<DraftChoice> choices = new ArrayList<>();
        for (BlueTileDraftItem tile : blueTiles) {
            choices.add(produceChoice(tile));
        }
        for (RedTileDraftItem tile : redTiles) {
            choices.add(produceChoice(tile));
        }
        return choices;
    }

    private DraftChoice produceChoice(DraftItem tile) {
        String tileID = tile.getItemId();
        String choiceKey = makeChoiceKey(tileID);
        String representation = Mapper.getTileRepresentation(tileID);
        if (representation == null) {
            representation = tileID;
        }
        TI4Emoji emoji = TileEmojis.getTileEmojiFromTileID(tileID);
        Button button = Button.secondary(makeButtonId(choiceKey), representation);
        if (emoji != null) {
            button = button.withEmoji(emoji.asEmoji());
        }
        return new DraftChoice(
                TYPE,
                choiceKey,
                button,
                tile.getLongDescription(),
                representation,
                emoji != null ? emoji.emojiString() : null);
    }

    @Override
    public String handleCustomCommand(
            GenericInteractionCreateEvent event, DraftManager draftManager, String playerUserId, String commandKey) {

        if (commandKey == null) {
            return Msg.of("setup.draft.problem.missingCommand").build(draftManager.getGame());
        }

        if (commandKey.startsWith(MantisMapBuildService.ACTION_PREFIX)) {
            MantisMapBuildContext mapBuildContext = MantisMapBuildContext.from(draftManager, this);
            return MantisMapBuildService.handleAction(event, mapBuildContext, commandKey);
        }

        return DraftMessages.unknownCommand(draftManager, commandKey);
    }

    @Override
    public String isValidDraftChoice(DraftManager draftManager, String playerUserId, DraftChoice choice) {
        String superError = super.isValidDraftChoice(draftManager, playerUserId, choice);
        if (superError != null) {
            return superError;
        }

        Game game = draftManager.getGame();
        MapTemplateModel mapTemplate =
                game.getMapTemplateID() != null ? Mapper.getMapTemplate(game.getMapTemplateID()) : null;
        if (mapTemplate == null) {
            return Msg.of("setup.draft.problem.noTemplate").build(game);
        }

        List<DraftChoice> playerPicks = draftManager.getPlayerPicks(playerUserId, TYPE);
        int bpp = getTotalBluePerPlayer(mapTemplate);
        int rpp = getTotalRedPerPlayer(mapTemplate);
        int bluePicked = 0;
        int redPicked = 0;
        for (DraftChoice pick : playerPicks) {
            DraftCategory category = getItemCategory(pick.choiceKey());
            if (category == DraftCategory.BLUETILE) {
                bluePicked++;
            } else if (category == DraftCategory.REDTILE) {
                redPicked++;
            }
        }

        DraftCategory choiceCategory = getItemCategory(choice.choiceKey());
        if (choiceCategory == null) {
            return Msg.of("setup.mantisTile.noCategory")
                    .with("tile", DraftMessages.tileName(game, choice))
                    .with("choice", choice.choiceKey())
                    .build(game);
        }
        if (choiceCategory == DraftCategory.BLUETILE) {
            if (bluePicked >= bpp) {
                return DraftButtonService.USER_MISTAKE_PREFIX
                        + Msg.of("setup.mantisTile.maxPicked")
                                .with("color", "blue")
                                .with("max", bpp)
                                .build(game);
            }
        } else if (choiceCategory == DraftCategory.REDTILE) {
            if (redPicked >= rpp) {
                return DraftButtonService.USER_MISTAKE_PREFIX
                        + Msg.of("setup.mantisTile.maxPicked")
                                .with("color", "red")
                                .with("max", rpp)
                                .build(game);
            }
        } else {
            return Msg.of("setup.mantisTile.notBlueOrRed")
                    .with("tile", DraftMessages.tileName(game, choice))
                    .with("choice", choice.choiceKey())
                    .build(game);
        }

        return null;
    }

    @Override
    public void postApplyDraftPick(
            GenericInteractionCreateEvent event, DraftManager draftManager, String playerUserId, DraftChoice choice) {

        // TODO: Send rendering of all tile picks to private info thread, as a summary
        // for the player.

        Player player = draftManager.getGame().getPlayer(playerUserId);
        if (player == null) {
            BotLogger.warning(
                    "MantisTileDraftable.postApplyDraftPick: Could not find player with user ID " + playerUserId);
            return;
        }

        Game game = draftManager.getGame();
        List<DraftChoice> picks =
                draftManager.getPlayerStates().get(playerUserId).getPicks(TYPE);
        String summary = picks == null || picks.isEmpty()
                ? Msg.of("setup.mantisTile.pickedNone").build(game)
                : Msg.of("setup.mantisTile.picked")
                        .with("tiles", String.join(", ", describePicks(game, picks)))
                        .build(game);

        ThreadChannel cardsInfoChannel = player.getCardsInfoThread();
        if (cardsInfoChannel == null) {
            return; // Not sure this needs to be logged anywhere
        }

        Set<String> taggedIds = TaggedMessages.taggedIds(game.getName(), GameMessageType.MANTIS_TILE_PICKS);
        Consumer<Message> tagSummary =
                msg -> TaggedMessages.tag(game, GameMessageType.MANTIS_TILE_PICKS, playerUserId, msg);
        cardsInfoChannel
                .getHistory()
                .retrievePast(10)
                .queue(messages -> messages.stream()
                        .filter(msg -> !msg.isUsingComponentsV2())
                        .filter(TaggedMessages.taggedOr(taggedIds, MantisTileDraftable::isLegacyPickedTilesSummary))
                        .findFirst()
                        .ifPresentOrElse(
                                msg -> msg.editMessage(summary).queue(tagSummary, BotLogger::catchRestError),
                                () -> cardsInfoChannel
                                        .sendMessage(summary)
                                        .queue(tagSummary, BotLogger::catchRestError)));
    }

    private List<String> describePicks(Game game, List<DraftChoice> picks) {
        List<String> names = new ArrayList<>();
        for (DraftChoice pick : picks) {
            DraftItem tile = getDraftItem(pick.choiceKey());
            names.add(tile == null ? pick.formattedName() : tile.getLongDescription(game));
        }
        return names;
    }

    private static boolean isLegacyPickedTilesSummary(Message message) {
        return message.getContentRaw().startsWith(PICKED_TILES_PREFIX);
    }

    @Override
    public DraftChoice getNothingPickedChoice() {
        return new DraftChoice(
                TYPE, null, null, "No tile picked", "No tile picked", TileEmojis.TileBlackBack.emojiString());
    }

    @Override
    public String save() {
        List<String> allTileIDs = new ArrayList<>();
        for (BlueTileDraftItem tile : blueTiles) {
            allTileIDs.add("b" + tile.getItemId());
        }
        for (RedTileDraftItem tile : redTiles) {
            allTileIDs.add("r" + tile.getItemId());
        }
        for (String tileID : discardedTileIDs) {
            allTileIDs.add("d" + tileID);
        }
        for (String tileId : mulliganTileIDs) {
            allTileIDs.add("m" + tileId);
        }
        if (drawnTileId != null && !drawnTileId.isEmpty()) {
            allTileIDs.add("x" + drawnTileId);
        }
        if (extraBlues != null) {
            allTileIDs.add("y" + extraBlues);
        }
        if (extraReds != null) {
            allTileIDs.add("z" + extraReds);
        }
        if (mulligans != null) {
            allTileIDs.add("w" + mulligans);
        }

        return String.join(SAVE_SEPARATOR, allTileIDs);
    }

    @Override
    public void load(String data) {
        blueTiles.clear();
        redTiles.clear();
        discardedTileIDs.clear();
        mulliganTileIDs.clear();
        if (data == null || data.isEmpty()) {
            return;
        }
        String[] labeledTileIDs = data.split(SAVE_SEPARATOR);
        for (String labeledTileId : labeledTileIDs) {
            Character label = labeledTileId.charAt(0);
            String datum = labeledTileId.length() > 1 ? labeledTileId.substring(1) : "";

            // If there is no label, infer the label from the tile back
            if (!Character.isAlphabetic(labeledTileId.charAt(0))) {
                datum = labeledTileId;
                TileModel tileModel = TileHelper.getTileById(datum);
                if (tileModel == null || tileModel.getTileBack() == null) {
                    BotLogger.warning(
                            "MantisTileDraftable.load: Could not find tile with ID '" + datum + "' in data: " + data);
                    continue;
                }
                if (tileModel.getTileBack() == TileBack.BLUE) {
                    label = 'b';
                } else if (tileModel.getTileBack() == TileBack.RED) {
                    label = 'r';
                }
            }
            if (label.equals('b')) {
                blueTiles.add((BlueTileDraftItem) DraftItem.generate(DraftCategory.BLUETILE, datum));
            } else if (label.equals('r')) {
                redTiles.add((RedTileDraftItem) DraftItem.generate(DraftCategory.REDTILE, datum));
            } else if (label.equals('d')) {
                discardedTileIDs.add(datum);
            } else if (label.equals('m')) {
                mulliganTileIDs.add(datum);
            } else if (label.equals('x')) {
                drawnTileId = datum;
            } else if (label.equals('y')) {
                extraBlues = Integer.parseInt(datum);
            } else if (label.equals('z')) {
                extraReds = Integer.parseInt(datum);
            } else if (label.equals('w')) {
                mulligans = Integer.parseInt(datum);
            } else {
                BotLogger.warning("MantisTileDraftable.load: Unknown tile label '" + label + "' in data: " + data);
            }
        }
    }

    @Override
    public String validateState(DraftManager draftManager) {
        Game game = draftManager.getGame();
        Set<String> tileIDs = new HashSet<>();
        for (BlueTileDraftItem tile : blueTiles) {
            if (tile == null || tile.getItemId() == null || tile.getItemId().isEmpty()) {
                return Msg.of("setup.mantisTile.missingId").with("pile", "blue").build(game);
            }
            if (TileHelper.getTileById(tile.getItemId()) == null) {
                return Msg.of("setup.mantisTile.unknownId")
                        .with("color", "blue")
                        .with("tile", tile.getItemId())
                        .build(game);
            }
            if (TileHelper.getTileById(tile.getItemId()).getTileBack() != TileBack.BLUE) {
                return Msg.of("setup.mantisTile.wrongColor")
                        .with("color", "blue")
                        .with("tile", tile.getItemId())
                        .build(game);
            }
            if (tileIDs.contains(tile.getItemId())) {
                return Msg.of("setup.mantisTile.duplicateId")
                        .with("color", "blue")
                        .with("tile", tile.getItemId())
                        .build(game);
            }
            tileIDs.add(tile.getItemId());
        }
        for (RedTileDraftItem tile : redTiles) {
            if (tile == null || tile.getItemId() == null || tile.getItemId().isEmpty()) {
                return Msg.of("setup.mantisTile.missingId").with("pile", "red").build(game);
            }
            if (TileHelper.getTileById(tile.getItemId()) == null) {
                return Msg.of("setup.mantisTile.unknownId")
                        .with("color", "red")
                        .with("tile", tile.getItemId())
                        .build(game);
            }
            if (TileHelper.getTileById(tile.getItemId()).getTileBack() != TileBack.RED) {
                return Msg.of("setup.mantisTile.wrongColor")
                        .with("color", "red")
                        .with("tile", tile.getItemId())
                        .build(game);
            }
            if (tileIDs.contains(tile.getItemId())) {
                return Msg.of("setup.mantisTile.duplicateId")
                        .with("color", "red")
                        .with("tile", tile.getItemId())
                        .build(game);
            }
            tileIDs.add(tile.getItemId());
        }
        for (String tileID : discardedTileIDs) {
            if (tileID == null || tileID.isEmpty()) {
                return Msg.of("setup.mantisTile.missingId")
                        .with("pile", "discarded")
                        .build(game);
            }
            if (!tileIDs.contains(tileID)) {
                return Msg.of("setup.mantisTile.notInPool")
                        .with("pile", "discarded")
                        .with("tile", tileID)
                        .build(game);
            }
        }
        for (String tileID : mulliganTileIDs) {
            if (tileID == null || tileID.isEmpty()) {
                return Msg.of("setup.mantisTile.missingId")
                        .with("pile", "mulligan")
                        .build(game);
            }
            if (!tileIDs.contains(tileID)) {
                return Msg.of("setup.mantisTile.notInPool")
                        .with("pile", "mulligan")
                        .with("tile", tileID)
                        .build(game);
            }
        }

        String mapTemplateID = draftManager.getGame().getMapTemplateID();
        if (mapTemplateID == null) {
            return Msg.of("setup.mantisTile.noTemplate").build(draftManager.getGame());
        }
        MapTemplateModel mapTemplate = Mapper.getMapTemplate(mapTemplateID);
        if (mapTemplate == null) {
            return Msg.of("setup.mantisTile.invalidTemplate")
                    .with("template", mapTemplateID)
                    .build(draftManager.getGame());
        }
        int bpp = getTotalBluePerPlayer(mapTemplate);
        int rpp = getTotalRedPerPlayer(mapTemplate);

        for (Entry<String, PlayerDraftState> entry :
                draftManager.getPlayerStates().entrySet()) {
            String playerUserId = entry.getKey();
            Player player = draftManager.getGame().getPlayer(playerUserId);
            if (player == null) {
                return Msg.of("setup.mantisTile.noPlayer")
                        .with("userId", playerUserId)
                        .build(game);
            }
            PlayerDraftState pState = entry.getValue();
            List<DraftChoice> mantisPicks = pState.getPicks(TYPE);
            if (mantisPicks == null) {
                continue; // Player hasn't picked anything yet
            }

            int bluePicked = 0;
            int redPicked = 0;
            for (DraftChoice choice : mantisPicks) {
                DraftCategory category = getItemCategory(choice.choiceKey());
                if (category == DraftCategory.BLUETILE) {
                    bluePicked++;
                } else if (category == DraftCategory.REDTILE) {
                    redPicked++;
                } else {
                    return Msg.of("setup.mantisTile.invalidChoice")
                            .withPlayer(player)
                            .with("tile", DraftMessages.tileName(player.getGame(), choice))
                            .with("choice", choice.choiceKey())
                            .build(player);
                }
            }
            if (bluePicked > bpp) {
                return Msg.of("setup.mantisTile.tooMany")
                        .withPlayer(player)
                        .with("color", "blue")
                        .with("picked", bluePicked)
                        .with("max", bpp)
                        .build(player);
            }
            if (redPicked > rpp) {
                return Msg.of("setup.mantisTile.tooMany")
                        .withPlayer(player)
                        .with("color", "red")
                        .with("picked", redPicked)
                        .with("max", rpp)
                        .build(player);
            }
        }

        return null;
    }

    @Override
    public String applySetupMenuChoices(GenericInteractionCreateEvent event, SettingsMenu menu) {
        if (!(menu instanceof DraftSystemSettings draftSystemSettings)) {
            return DraftMessages.missingSettings(event);
        }
        Game game = draftSystemSettings.getGame();
        if (game == null) {
            return DraftMessages.missingGame(event);
        }

        SourceSettings sourceSettings = draftSystemSettings.getSourceSettings();
        if (sourceSettings == null) {
            return Msg.of("setup.draft.problem.noSources").build(game);
        }

        MantisTileDraftableSettings mantisSettings = draftSystemSettings.getMantisTileSettings();
        if (mantisSettings == null) {
            return Msg.of("setup.draft.problem.noMantisSettings").build(game);
        }

        MapTemplateModel mapTemplate = mantisSettings.getMapTemplate().getValue();
        if (mapTemplate == null) {
            mapTemplate = game.getMapTemplateID() != null ? Mapper.getMapTemplate(game.getMapTemplateID()) : null;
            if (mapTemplate == null) {
                return Msg.of("setup.draft.problem.noTemplate").build(game);
            }
        }

        game.setMapTemplateID(mapTemplate.getAlias());

        extraBlues = mantisSettings.getExtraBlues().getVal();
        extraReds = mantisSettings.getExtraReds().getVal();
        mulligans = mantisSettings.getMulligans().getVal();

        List<ComponentSource> sources = sourceSettings.getTileSources();
        DraftTileManager tileManager = game.getDraftTileManager();
        tileManager.clear();
        tileManager.addAllDraftTiles(sources);

        int numPlayers = draftSystemSettings.getPlayerUserIds().size();
        int bpp = getTotalBluePerPlayer(mapTemplate);
        int rpp = getTotalRedPerPlayer(mapTemplate);
        int totalBluesNeeded = bpp * numPlayers;
        int totalRedsNeeded = rpp * numPlayers;

        blueTiles.clear();
        redTiles.clear();

        List<DraftItem> blueTileItems = new ArrayList<>();
        for (MiltyDraftTile tile : tileManager.getBlue()) {
            blueTileItems.add(
                    DraftItem.generate(DraftCategory.BLUETILE, tile.getTile().getTileID()));
        }
        DraftErrataModel.filterUndraftablesAndShuffle(blueTileItems, DraftCategory.BLUETILE);
        List<DraftItem> selectedBlueTiles =
                blueTileItems.stream().limit(totalBluesNeeded).toList();
        if (selectedBlueTiles.size() < totalBluesNeeded) {
            return Msg.of("setup.mantisTile.fewFound")
                    .with("color", "blue")
                    .with("found", selectedBlueTiles.size())
                    .with("needed", totalBluesNeeded)
                    .build(game);
        }
        blueTiles.addAll(
                selectedBlueTiles.stream().map(item -> (BlueTileDraftItem) item).toList());

        List<DraftItem> redTileItems = new ArrayList<>();
        for (MiltyDraftTile tile : tileManager.getRed()) {
            redTileItems.add(
                    DraftItem.generate(DraftCategory.REDTILE, tile.getTile().getTileID()));
        }
        DraftErrataModel.filterUndraftablesAndShuffle(redTileItems, DraftCategory.REDTILE);
        List<DraftItem> selectedRedTiles =
                redTileItems.stream().limit(totalRedsNeeded).toList();
        if (selectedRedTiles.size() < totalRedsNeeded) {
            return Msg.of("setup.mantisTile.fewFound")
                    .with("color", "red")
                    .with("found", selectedRedTiles.size())
                    .with("needed", totalRedsNeeded)
                    .build(game);
        }
        redTiles.addAll(
                selectedRedTiles.stream().map(item -> (RedTileDraftItem) item).toList());

        return null;
    }

    @Override
    public String whatsStoppingDraftEnd(DraftManager draftManager) {
        String mapTemplateID = draftManager.getGame().getMapTemplateID();
        if (mapTemplateID == null) {
            return Msg.of("setup.mantisTile.noTemplate").build(draftManager.getGame());
        }
        MapTemplateModel mapTemplate = Mapper.getMapTemplate(mapTemplateID);
        if (mapTemplate == null) {
            return Msg.of("setup.mantisTile.invalidTemplate")
                    .with("template", mapTemplateID)
                    .build(draftManager.getGame());
        }
        int bpp = getTotalBluePerPlayer(mapTemplate);
        int rpp = getTotalRedPerPlayer(mapTemplate);

        for (Entry<String, PlayerDraftState> entry :
                draftManager.getPlayerStates().entrySet()) {
            String playerUserId = entry.getKey();
            Player player = draftManager.getGame().getPlayer(playerUserId);
            PlayerDraftState pState = entry.getValue();
            List<DraftChoice> mantisPicks = pState.getPicks(TYPE);
            if (mantisPicks == null) {
                return Msg.of("setup.mantisTile.nonePicked").withPlayer(player).build(player);
            }
            int bluePicked = 0;
            int redPicked = 0;
            for (DraftChoice choice : mantisPicks) {
                DraftCategory category = getItemCategory(choice.choiceKey());
                if (category == DraftCategory.BLUETILE) {
                    bluePicked++;
                } else if (category == DraftCategory.REDTILE) {
                    redPicked++;
                } else {
                    return Msg.of("setup.mantisTile.invalidChoice")
                            .withPlayer(player)
                            .with("tile", DraftMessages.tileName(player.getGame(), choice))
                            .with("choice", choice.choiceKey())
                            .build(player);
                }
            }
            if (bluePicked < bpp) {
                return Msg.of("setup.mantisTile.needMore")
                        .withPlayer(player)
                        .with("color", "blue")
                        .with("picked", bluePicked)
                        .with("max", bpp)
                        .build(player);
            }
            if (redPicked < rpp) {
                return Msg.of("setup.mantisTile.needMore")
                        .withPlayer(player)
                        .with("color", "red")
                        .with("picked", redPicked)
                        .with("max", rpp)
                        .build(player);
            }
        }

        return null;
    }

    @Override
    public void onDraftEnd(DraftManager draftManager) {
        // Start the map building process
        discardedTileIDs.clear();
        mulliganTileIDs.clear();
        drawnTileId = null;
        MantisMapBuildContext mapBuildContext = MantisMapBuildContext.from(draftManager, this);
        MantisMapBuildService.initializeMapBuilding(mapBuildContext);
    }

    @Override
    public String whatsStoppingSetup(DraftManager draftManager) {
        Game game = draftManager.getGame();
        String mapTemplateID = game.getMapTemplateID();
        MapTemplateModel mapTemplate = mapTemplateID != null ? Mapper.getMapTemplate(mapTemplateID) : null;
        if (mapTemplate == null) {
            return Msg.of("setup.mantisTile.noValidTemplate").build(game);
        }

        for (MapTemplateTile templateTile : mapTemplate.getTemplateTiles()) {
            if (templateTile.getMiltyTileIndex() == null) continue;
            if (templateTile.getPlayerNumber() == null) continue;
            if (templateTile.getHome() != null && templateTile.getHome()) {
                continue; // Home system, no tile needed
            }

            // If a template position has a tile index and a player number,
            // ensure that the game has an actual tile placed there.
            String tilePosition = templateTile.getPos();
            Tile tile = game.getTileMap().get(tilePosition);
            if (tile == null || TileHelper.isDraftTile(tile.getTileModel())) {
                return Msg.of("setup.mantisTile.emptyPosition")
                        .with("position", tilePosition)
                        .build(game);
            }
        }

        return null;
    }

    @Override
    public Consumer<Player> setupPlayer(
            DraftManager draftManager, String playerUserId, PlayerSetupState playerSetupState) {

        // Do nothing, this is a map generation item
        return null;
    }
}
