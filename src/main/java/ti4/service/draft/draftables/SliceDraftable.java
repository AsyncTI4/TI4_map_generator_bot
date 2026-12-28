package ti4.service.draft.draftables;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import lombok.Getter;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.utils.FileUpload;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.persistence.LockedGameUpdates;
import ti4.helpers.settingsFramework.menus.DraftSystemSettings;
import ti4.helpers.settingsFramework.menus.NucleusSliceDraftableSettings;
import ti4.helpers.settingsFramework.menus.SettingsMenu;
import ti4.helpers.settingsFramework.menus.SliceDraftableSettings;
import ti4.helpers.settingsFramework.menus.SliceDraftableSettings.MapGenerationMode;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.MapTemplateModel;
import ti4.service.draft.DraftChoice;
import ti4.service.draft.DraftManager;
import ti4.service.draft.DraftSliceHelper;
import ti4.service.draft.DraftSpec;
import ti4.service.draft.DraftableType;
import ti4.service.draft.NucleusSliceGeneratorService.NucleusOutcome;
import ti4.service.draft.NucleusSpecs;
import ti4.service.draft.PartialMapService;
import ti4.service.draft.PlayerSetupState;
import ti4.service.draft.SliceGenerationPipeline;
import ti4.service.draft.SliceImageGeneratorService;
import ti4.service.emoji.MiltyDraftEmojis;
import ti4.service.milty.MiltyDraftSlice;

@Getter
public class SliceDraftable extends SinglePickDraftable {

    private List<MiltyDraftSlice> slices = new ArrayList<>();

    public void initialize(List<MiltyDraftSlice> slices) {
        this.slices = slices;
    }

    public static boolean applyGeneratedSlices(Game game, List<MiltyDraftSlice> generatedSlices) {
        DraftManager draftManager = game.getDraftManager();
        if (!(draftManager.getDraftable(TYPE) instanceof SliceDraftable sliceDraftable)) {
            BotLogger.warning(
                    new LogOrigin(game), "Generated slices were discarded because the draft no longer uses slices.");
            return false;
        }
        sliceDraftable.initialize(generatedSlices);
        draftManager.tryStartDraft();
        return true;
    }

    public MiltyDraftSlice getSliceByName(String name) {
        for (MiltyDraftSlice slice : slices) {
            if (slice.getName().equals(name)) {
                return slice;
            }
        }
        return null;
    }

    public List<MiltyDraftSlice> getDraftSlices() {
        return slices;
    }

    public static final DraftableType TYPE = DraftableType.of("Slice");

    @Override
    public DraftableType getType() {
        return TYPE;
    }

    @Override
    public List<DraftChoice> getAllDraftChoices() {
        List<DraftChoice> choices = new ArrayList<>();
        for (MiltyDraftSlice slice : slices) {
            String choiceKey = slice.getName();
            String buttonEmoji = MiltyDraftEmojis.getMiltyDraftEmoji(choiceKey).toString();
            String unformattedName = "Slice " + slice.getName();
            String displayName = "Slice " + slice.getName();
            choices.add(new DraftChoice(
                    TYPE,
                    choiceKey,
                    makeChoiceButton(choiceKey, null, buttonEmoji),
                    displayName,
                    unformattedName,
                    buttonEmoji));
        }
        return choices;
    }

    @Override
    public String handleCustomCommand(
            GenericInteractionCreateEvent event, DraftManager draftManager, String playerUserId, String commandKey) {

        return "Unknown command: " + commandKey;
    }

    @Override
    public DraftChoice getNothingPickedChoice() {
        return new DraftChoice(
                TYPE,
                null,
                null,
                "No slice picked",
                "No slice picked",
                MiltyDraftEmojis.getMiltyDraftEmoji(null).toString());
    }

    @Override
    public FileUpload generateSummaryImage(
            DraftManager draftManager, String uniqueKey, List<String> restrictChoiceKeys) {
        return SliceImageGeneratorService.tryGenerateImage(draftManager, uniqueKey, restrictChoiceKeys);
    }

    @Override
    public String save() {
        if (slices == null) {
            return "";
        }
        return String.join(";", slices.stream().map(MiltyDraftSlice::ttsString).toList());
    }

    @Override
    public void load(String data) {
        slices = new ArrayList<>(DraftSliceHelper.parseSlicesFromString(data));
    }

    @Override
    public String validateState(DraftManager draftManager) {
        int numPlayers = draftManager.getPlayerStates().size();
        if (slices.size() < numPlayers) {
            return "Number of slices (" + slices.size() + ") is less than number of players (" + numPlayers
                    + "). Add more slices with `/draft slice add`.";
        }

        return super.validateState(draftManager);
    }

    @Override
    public Consumer<Player> setupPlayer(
            DraftManager draftManager, String playerUserId, PlayerSetupState playerSetupState) {
        // Map is built as a side effect of slice drafting.
        return null;
    }

    @Override
    public String applySetupMenuChoices(GenericInteractionCreateEvent event, SettingsMenu menu) {
        if (!(menu instanceof DraftSystemSettings draftSystemSettings)) {
            return "Error: Could not find parent draft system settings.";
        }
        Game game = draftSystemSettings.getGame();
        if (game == null) {
            return "Error: Could not find game instance.";
        }
        SliceDraftableSettings sliceSettings = draftSystemSettings.getSliceSettings();

        if (sliceSettings.getParsedSlices() != null
                && !sliceSettings.getParsedSlices().isEmpty()) {
            MapTemplateModel mapTemplate = sliceSettings.getMapTemplate().getValue();
            if (mapTemplate == null) {
                return "Error: No map template selected to shape preset slices.";
            }
            game.setMapTemplateID(mapTemplate.getID());
            slices.addAll(sliceSettings.getParsedSlices());
            return null;
        }

        if (sliceSettings.getMapGenerationMode().getValue() == MapGenerationMode.Nucleus) {
            return doNucleusGeneration(
                    event,
                    game,
                    sliceSettings,
                    draftSystemSettings.getPlayerUserIds().size());
        } else if (sliceSettings.getMapGenerationMode().getValue() == MapGenerationMode.Milty) {
            return doMiltyGeneration(event, game, draftSystemSettings);
        } else {
            return "Error: Unknown map generation mode: "
                    + sliceSettings.getMapGenerationMode().getValue();
        }
    }

    private String doNucleusGeneration(
            GenericInteractionCreateEvent event, Game game, SliceDraftableSettings sliceSettings, int playerCount) {
        NucleusSliceDraftableSettings nucleusSettings = sliceSettings.getNucleusSettings();
        MapTemplateModel mapTemplate = sliceSettings.getMapTemplate().getValue();
        if (mapTemplate == null) {
            return "Error: No map template selected.";
        } else if (mapTemplate.getPlayerCount() != playerCount) {
            return "The selected map template " + mapTemplate.getAlias() + " is for a different number of players than "
                    + playerCount;
        }

        // Check if presets are provided - if so, use them directly instead of generating
        List<MiltyDraftSlice> presetSlices = nucleusSettings.getParsedSlices();
        Map<String, String> presetMapTiles = nucleusSettings.getParsedMapTiles();
        if (presetSlices != null && !presetSlices.isEmpty() && presetMapTiles != null && !presetMapTiles.isEmpty()) {
            return useNucleusPresets(event, game, mapTemplate, presetSlices, presetMapTiles);
        }

        NucleusSpecs specs = new NucleusSpecs(
                sliceSettings.getNumSlices().getVal(),
                nucleusSettings.getNucleusWormholes().getValLow(), // min nucleus wormholes
                nucleusSettings.getNucleusWormholes().getValHigh(), // max nucleus wormholes
                nucleusSettings.getNucleusLegendaries().getValLow(), // min nucleus legendaries
                nucleusSettings.getNucleusLegendaries().getValHigh(), // max nucleus legendaries
                nucleusSettings.getTotalWormholes().getValLow(), // min map wormholes
                nucleusSettings.getTotalWormholes().getValHigh(), // max map wormholes
                nucleusSettings.getTotalLegendaries().getValLow(), // min map legendaries
                nucleusSettings.getTotalLegendaries().getValHigh(), // max map legendaries
                nucleusSettings.getSliceValue().getValLow(), // min slice value
                nucleusSettings.getSliceValue().getValHigh(), // max slice value
                nucleusSettings.getNucleusValue().getValLow(), // min nucleus value
                nucleusSettings.getNucleusValue().getValHigh(), // max nucleus value
                nucleusSettings.getSlicePlanetCount().getValLow(), // min slice planets
                nucleusSettings.getSlicePlanetCount().getValHigh(), // max slice planets
                nucleusSettings.getMinimumSliceRes().getVal(), // min slice resources
                nucleusSettings.getMinimumSliceInf().getVal(), // min slice influence
                nucleusSettings.getMaxNucleusQualityDifference().getVal(), // max nucleus quality difference
                nucleusSettings.getMinimumRedTiles().getVal() // expected red tiles
                );

        game.clearTileMap();
        // Very important...the distance tool needs hyperlane tiles placed to calculate adjacencies
        PartialMapService.placeFromTemplate(mapTemplate, game);
        // Nucleus generation expects the map template to be set on the game
        game.setMapTemplateID(mapTemplate.getAlias());

        String specError = NucleusSpecs.validateSpecsForGame(specs, game);
        if (specError != null) {
            return "Error in nucleus/slice settings: " + specError;
        }

        // Ensure we can't start yet
        slices = null;

        // Create a draftable, AND setup the nucleus directly onto the map!
        SliceGenerationPipeline.queue(event, game, specs, (NucleusOutcome outcome) -> {
            if (outcome.failureReason() != null) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("setup.sliceDraftable.weCouldnTGenerateAcceptable")
                                .with("outcome", String.valueOf(outcome.failureReason()))
                                .build(game));
                BotLogger.info(new LogOrigin(game), "Nucleus generation failed: " + outcome.failureReason());
                return;
            }
            if (outcome.slices() == null) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("setup.sliceDraftable.weCouldnTGenerateAcceptableMap")
                                .build(game));
                BotLogger.error(new LogOrigin(game), "Nucleus generation failed without giving a reason.");
                return;
            }
            LockedGameUpdates.queue(game.getName(), "Nucleus generation", current -> {
                outcome.placeNucleus(current);
                applyGeneratedSlices(current, outcome.slices());
            });
        });

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                "## Generating nucleus and slices!\nThis may take a couple moments\n-# if it fails, you can try again, maybe adjusting settings to be more lax, or ping a bothelper.");

        return null;
    }

    private String useNucleusPresets(
            GenericInteractionCreateEvent event,
            Game game,
            MapTemplateModel mapTemplate,
            List<MiltyDraftSlice> presetSlices,
            Map<String, String> presetMapTiles) {

        // Clear any existing map and set template
        game.clearTileMap();
        game.setMapTemplateID(mapTemplate.getAlias());

        // Place hyperlanes from template first (important for adjacency calculations)
        PartialMapService.placeFromTemplate(mapTemplate, game);

        // Place all preset map tiles at their positions (skipping -1 for slice positions)
        for (Map.Entry<String, String> entry : presetMapTiles.entrySet()) {
            String position = entry.getKey();
            String tileId = entry.getValue();
            // Skip -1 positions - those are reserved for player slice tiles
            if (!"-1".equals(tileId)) {
                game.setTile(new Tile(tileId, position));
            }
        }

        // Initialize slices directly - no generation needed
        initialize(presetSlices);

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                "## Using preset nucleus and slices!\nPreset map and " + presetSlices.size() + " slices loaded.");

        // Immediately allow draft to start since we're not waiting for generation
        game.getDraftManager().tryStartDraft();

        return null;
    }

    private String doMiltyGeneration(
            GenericInteractionCreateEvent event, Game game, DraftSystemSettings draftSystemSettings) {
        DraftSpec specs = DraftSpec.sliceSpecsFromDraftSystemSettings(draftSystemSettings);
        game.setMapTemplateID(specs.getTemplate().getID());

        // Ensure we can't start yet
        slices = null;

        SliceDraftable generated = new SliceDraftable();
        SliceGenerationPipeline.queue(event, generated, game.getDraftTileManager(), specs, (Boolean success) -> {
            if (success) {
                LockedGameUpdates.queue(
                        game.getName(),
                        "Milty generation",
                        current -> applyGeneratedSlices(current, generated.getSlices()));
            } else {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("setup.sliceDraftable.couldNotGenerateSlicesCurrent")
                                .build(game));
            }
        });

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                "## Generating slices!\nThis may take a couple moments\n-# if it fails, you can try again, maybe adjusting settings to be more lax, or ping a bothelper.");
        return null;
    }

    @Override
    public String whatsStoppingDraftStart(DraftManager draftManager) {
        if (slices == null || slices.isEmpty()) {
            return "No slices have been defined. Use `/draft slice add` to add slices (or wait for generation to finish).";
        }
        return super.whatsStoppingDraftStart(draftManager);
    }
}
