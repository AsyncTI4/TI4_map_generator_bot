package ti4.service.draft;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Game;
import ti4.game.persistence.GameManager;
import ti4.helpers.settingsFramework.menus.DraftSystemSettings;
import ti4.helpers.settingsFramework.menus.MiltySettings;
import ti4.helpers.settingsFramework.menus.SourceSettings;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Source.ComponentSource;
import ti4.service.draft.draftables.FactionDraftable;
import ti4.service.draft.draftables.SliceDraftable;
import ti4.service.draft.draftables.SpeakerOrderDraftable;
import ti4.service.draft.orchestrators.PublicSnakeDraftOrchestrator;
import ti4.service.milty.EchoesOfYggdrasilService;
import ti4.service.rules.ThundersEdgeRulesService;

@UtilityClass
public class DraftSetupService {
    public String startFromSettings(GenericInteractionCreateEvent event, MiltySettings settings) {
        Game game = settings.getGame();

        // Load the general game settings
        boolean success = game.loadGameSettingsFromSettings(event, settings);
        if (!success) return Msg.of("setup.milty.run.fix").build(game);
        DraftSpec specs = DraftSpec.createFromMiltySettings(settings);

        if (specs.getTemplate().isNucleusTemplate()) {
            return Msg.of("setup.draft.problem.useNucleusMenu").build(game);
        } else {
            return startMiltyFromSpecs(event, specs);
        }
    }

    private String startMiltyFromSpecs(GenericInteractionCreateEvent event, DraftSpec specs) {
        Game game = specs.game;

        if (specs.presetSlices != null) {
            if (specs.presetSlices.size() < specs.playerIDs.size())
                return Msg.of("setup.milty.run.few").build(game);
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
            String msg = Msg.of("setup.milty.run.limit")
                    .with("requested", specs.numSlices)
                    .with("limit", maxSlices)
                    .with("blue", blueTiles)
                    .with("red", redTiles)
                    .build(game);
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
            return Msg.of("setup.milty.run.retry").build(game);
        }

        String startMsg = Msg.of("setup.milty.run.start").build(game)
                + Msg.of("setup.milty.run.reset").build(game);
        if (specs.numSlices == maxSlices) {
            startMsg += Msg.of("setup.milty.run.maximum").build(game);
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
            event.getMessageChannel().sendMessage(startMsg).queue((ignore) -> {
                boolean slicesCreated = SliceGeneratorService.generateSlices(event, sliceDraftable, tileManager, specs);
                if (!slicesCreated) {
                    String msg = Msg.of("setup.milty.run.failed").build(game);
                    if (specs.numSlices == maxSlices) {
                        msg += Msg.of("setup.milty.run.fewer").build(game);
                    }
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
                } else {
                    draftManager.tryStartDraft();
                    game.setPhaseOfGame("miltydraft");
                    // TODO: We should be locking since we're saving
                    GameManager.save(game, "Milty");
                    if (game.isThundersEdge()) {
                        ThundersEdgeRulesService.alertTabletalkWithRulesAtStartOfDraft(game);
                    }
                }
            });
        }
        return null;
    }

    public static String startFromSettings(GenericInteractionCreateEvent event, DraftSystemSettings settings) {
        Game game = settings.getGame();

        // Game object setup and validation
        boolean success = game.loadGameSettingsFromSettings(event, settings);
        if (!success) return Msg.of("setup.milty.run.fix").build(game);
        // Setup managers and game state
        DraftManager draftManager = game.getDraftManager();
        draftManager.resetForNewDraft();
        draftManager.setPlayers(settings.getPlayerUserIds().stream().toList());

        SourceSettings sourceSettings = settings.getSourceSettings();
        if (sourceSettings == null) {
            return Msg.of("setup.draft.problem.noSources").build(game);
        }
        game.setRestrategisingMode(sourceSettings.getRestrategising().isVal());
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
            return Msg.of("setup.draft.problem.noOrchestrator").build(game);
        }
        orchestrator.applySetupMenuChoices(event, settings);
        draftManager.setOrchestrator(orchestrator);

        game.setPhaseOfGame("miltydraft");
        draftManager.tryStartDraft();

        return null;
    }
}
