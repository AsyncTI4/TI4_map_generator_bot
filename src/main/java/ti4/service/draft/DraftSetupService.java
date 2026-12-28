package ti4.service.draft;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Game;
import ti4.game.persistence.LockedGameUpdates;
import ti4.helpers.settingsFramework.menus.DraftSystemSettings;
import ti4.helpers.settingsFramework.menus.MiltySettings;
import ti4.helpers.settingsFramework.menus.SourceSettings;
import ti4.message.MessageHelper;
import ti4.model.Source.ComponentSource;
import ti4.service.draft.draftables.FactionDraftable;
import ti4.service.draft.draftables.SliceDraftable;
import ti4.service.draft.draftables.SpeakerOrderDraftable;
import ti4.service.draft.orchestrators.PublicSnakeDraftOrchestrator;
import ti4.service.milty.EchoesOfYggdrasilService;
import ti4.service.milty.MiltyDraftSlice;
import ti4.service.rules.ThundersEdgeRulesService;

@UtilityClass
public class DraftSetupService {
    public String startFromSettings(GenericInteractionCreateEvent event, MiltySettings settings) {
        Game game = settings.getGame();

        // Load the general game settings
        boolean success = game.loadGameSettingsFromSettings(event, settings);
        if (!success) return "Fix the game settings before continuing";
        DraftSpec specs = DraftSpec.createFromMiltySettings(settings);

        if (specs.getTemplate().isNucleusTemplate()) {
            return "Use the new settings menu to start a Nucleus draft!";
        } else {
            return startMiltyFromSpecs(event, specs);
        }
    }

    private String startMiltyFromSpecs(GenericInteractionCreateEvent event, DraftSpec specs) {
        Game game = specs.game;

        if (specs.presetSlices != null) {
            if (specs.presetSlices.size() < specs.playerIDs.size())
                return "Not enough slices for the number of players. Please remove the preset slice string or include enough slices";
        }

        // Draft Manager Setup
        // --------------------------------------------------------------
        List<ComponentSource> sources = new ArrayList<>(specs.tileSources);
        if (game.isDiscordantStarsMode()) {
            sources.add(ComponentSource.ds);
        }
        if (game.isUnchartedSpaceStuff()) {
            sources.add(ComponentSource.uncharted_space);
        }
        if (game.isLostLegaciesTiles()) {
            sources.add(ComponentSource.theodisi);
        }
        if ((!game.isBaseGameMode() && game.getStoredValue("useOldPok").isEmpty()) || game.isTwilightsFallMode()) {
            sources.add(ComponentSource.thunders_edge);
        }
        // Setup managers and game state
        DraftTileManager tileManager = game.getDraftTileManager();
        tileManager.addAllDraftTiles(sources);
        EchoesOfYggdrasilService.addTiles(game, tileManager);
        DraftManager draftManager = game.getDraftManager();
        draftManager.resetForNewDraft();
        draftManager.setPlayers(specs.playerIDs);

        game.setMapTemplateID(specs.template.getAlias());

        FactionDraftable factionDraftable = new FactionDraftable();
        factionDraftable.initialize(
                specs.numFactions, specs.factionSources, specs.priorityFactions, specs.bannedFactions);
        draftManager.addDraftable(factionDraftable);

        SpeakerOrderDraftable speakerOrderDraftable = new SpeakerOrderDraftable();
        speakerOrderDraftable.initialize(draftManager.getPlayerStates().size());
        draftManager.addDraftable(speakerOrderDraftable);

        // Setup Public Snake Draft Orchestrator
        PublicSnakeDraftOrchestrator orchestrator = new PublicSnakeDraftOrchestrator();
        List<String> players = null;
        boolean staticOrder = specs.playerDraftOrder != null && !specs.playerDraftOrder.isEmpty();
        if (staticOrder) {
            players = new ArrayList<>(specs.playerDraftOrder)
                    .stream().filter(p -> specs.playerIDs.contains(p)).toList();
        }
        orchestrator.initialize(draftManager, players);
        draftManager.setOrchestrator(orchestrator);

        // validate slice count + sources
        int redTiles = tileManager.getRed().size();
        int blueTiles = tileManager.getBlue().size();
        int maxSlices = Math.min(redTiles / 2, blueTiles / 3);
        if (specs.numSlices > maxSlices) {
            String msg = "Milty draft in this bot does not support " + specs.numSlices
                    + " slices. You can enable DS to allow building additional slices";
            msg += "\n> The options you have selected enable a maximum of `" + maxSlices + "` slices. [" + blueTiles
                    + "blue/" + redTiles + "red]";
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
            return "Could not start milty draft, fix the error and try again";
        }

        String startMsg = "## Generating the milty draft!!";
        startMsg +=
                "\n - Also clearing out any tiles that may have already been on the map so that the draft will fill in tiles properly.";
        if (specs.numSlices == maxSlices) {
            startMsg += "\n - *You asked for the max number of slices, so this may take several seconds*";
        }

        game.clearTileMap();
        try {
            PartialMapService.tryUpdateMap(draftManager, event, true);
        } catch (Exception e) {
            // Ignore
        }

        SliceDraftable sliceDraftable = new SliceDraftable();
        draftManager.addDraftable(sliceDraftable);

        if (specs.presetSlices != null) {
            sliceDraftable.initialize(specs.presetSlices);
            draftManager.tryStartDraft();
        } else {
            SliceDraftable generated = new SliceDraftable();
            event.getMessageChannel()
                    .sendMessage(startMsg)
                    .queue(_ -> SliceGenerationPipeline.queue(event, generated, tileManager, specs, slicesCreated -> {
                        if (slicesCreated) {
                            LockedGameUpdates.queue(
                                    game.getName(),
                                    "Milty",
                                    current -> startMiltyWithGeneratedSlices(current, generated.getSlices()));
                        } else {
                            reportSliceGenerationFailure(event, specs.numSlices == maxSlices);
                        }
                    }));
        }
        return null;
    }

    private void startMiltyWithGeneratedSlices(Game game, List<MiltyDraftSlice> slices) {
        if (!SliceDraftable.applyGeneratedSlices(game, slices)) return;
        game.setPhaseOfGame("miltydraft");
        if (game.isThundersEdge()) {
            ThundersEdgeRulesService.alertTabletalkWithRulesAtStartOfDraft(game);
        }
    }

    private void reportSliceGenerationFailure(GenericInteractionCreateEvent event, boolean askedForMaxSlices) {
        String msg = "Generating slices was too hard so I gave up.... Please try again.";
        if (askedForMaxSlices) {
            msg += "\n*...and maybe consider asking for fewer slices*";
        }
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
    }

    public static String startFromSettings(GenericInteractionCreateEvent event, DraftSystemSettings settings) {
        Game game = settings.getGame();

        // Game object setup and validation
        boolean success = game.loadGameSettingsFromSettings(event, settings);
        if (!success) return "Fix the game settings before continuing";
        // Setup managers and game state
        DraftManager draftManager = game.getDraftManager();
        draftManager.resetForNewDraft();
        draftManager.setPlayers(settings.getPlayerUserIds().stream().toList());

        SourceSettings sourceSettings = settings.getSourceSettings();
        if (sourceSettings == null) {
            return "Error: Could not find source settings.";
        }
        game.setStoredValue(
                ti4.helpers.Constants.INCLUDE_ECHOES_OF_YGGDRASIL_TILES,
                Boolean.toString(sourceSettings.getEchoesOfYggdrasil().isVal()));

        List<ComponentSource> tileSources = new ArrayList<>(sourceSettings.getTileSources());
        if (game.isDiscordantStarsMode()) {
            tileSources.add(ComponentSource.ds);
        }
        if (game.isUnchartedSpaceStuff()) {
            tileSources.add(ComponentSource.uncharted_space);
        }
        if (game.isLostLegaciesTiles()) {
            tileSources.add(ComponentSource.theodisi);
        }
        if ((!game.isBaseGameMode() && game.getStoredValue("useOldPok").isEmpty()) || game.isTwilightsFallMode()) {
            tileSources.add(ComponentSource.thunders_edge);
        }
        DraftTileManager tileManager = game.getDraftTileManager();
        tileManager.clear();
        tileManager.addAllDraftTiles(tileSources);
        EchoesOfYggdrasilService.addTiles(game, tileManager);

        for (String draftableKey : settings.getDraftablesList().getKeys()) {
            Draftable draftable = DraftComponentFactory.createDraftable(draftableKey);

            String error = draftable.applySetupMenuChoices(event, settings);
            if (error != null) {
                return error;
            }
            draftManager.addDraftable(draftable);
        }

        // Setup Public Snake Draft Orchestrator
        DraftOrchestrator orchestrator = DraftComponentFactory.createOrchestrator(
                settings.getDraftOrchestrator().getChosenKey());
        if (orchestrator == null) {
            return "Error: Could not find orchestrator.";
        }
        orchestrator.applySetupMenuChoices(event, settings);
        draftManager.setOrchestrator(orchestrator);

        game.setPhaseOfGame("miltydraft");
        draftManager.tryStartDraft();

        return null;
    }
}
