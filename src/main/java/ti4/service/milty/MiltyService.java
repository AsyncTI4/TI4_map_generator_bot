package ti4.service.milty;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.persistence.GameManager;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.RandomHelper;
import ti4.helpers.settingsFramework.menus.MiltySettings;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.MapPositionMapper;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.service.rules.ThundersEdgeRulesService;

@UtilityClass
public class MiltyService {
    public static void offerKeleresSetupButtons(MiltyDraftManager manager, Player player) {
        List<String> flavors = List.of("mentak", "xxcha", "argent");
        List<Button> keleresPresets = new ArrayList<>();
        boolean warn = false;
        for (String f : flavors) {
            if (manager.isFactionTaken(f)) continue;

            FactionModel model = Mapper.getFaction(f);
            String id = "draftPresetKeleres_" + f;
            String label = StringUtils.capitalize(f);
            if (manager.getFactionDraft().contains(f)) {
                keleresPresets.add(Buttons.gray(id, label + " 🛑", model.getFactionEmoji()));
                warn = true;
            } else {
                keleresPresets.add(Buttons.green(id, label, model.getFactionEmoji()));
            }
        }

        String message =
                player.getPing() + " " + Msg.of("setup.milty.run.preselect").build(player);
        message += " " + Msg.of("setup.milty.run.change").build(player);
        if (warn) message += Msg.of("setup.milty.run.warning").build(player);
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(player.getCardsInfoThread(), message, keleresPresets);
    }

    public static String startFromSettings(GenericInteractionCreateEvent event, MiltySettings settings) {
        Game game = settings.getGame();

        // Load the general game settings
        boolean success = game.loadGameSettingsFromSettings(event, settings);
        if (!success) return Msg.of("setup.milty.run.fix").build(game);
        game.setRestrategisingMode(
                settings.getSourceSettings().getRestrategising().isVal());
        game.setStoredValue(
                Constants.INCLUDE_ECHOES_OF_YGGDRASIL_TILES,
                Boolean.toString(
                        settings.getSourceSettings().getEchoesOfYggdrasil().isVal()));

        MiltyDraftSpec specs = MiltyDraftSpec.fromSettings(settings);

        return startFromSpecs(event, specs);
    }

    public static String startFromSpecs(GenericInteractionCreateEvent event, MiltyDraftSpec specs) {
        Game game = specs.game;

        if (specs.presetSlices != null) {
            if (specs.presetSlices.size() < specs.playerIDs.size())
                return Msg.of("setup.milty.run.few").build(game);
        }

        // Milty Draft Manager Setup --------------------------------------------------------------
        MiltyDraftManager draftManager = game.getMiltyDraftManager();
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

        draftManager.init(sources);
        EchoesOfYggdrasilService.addTiles(game, draftManager);
        draftManager.setMapTemplate(specs.template.getAlias());
        game.setMapTemplateID(specs.template.getAlias());
        List<String> players = new ArrayList<>(specs.playerIDs);
        boolean staticOrder = specs.playerDraftOrder != null && !specs.playerDraftOrder.isEmpty();
        if (staticOrder) {
            players = new ArrayList<>(specs.playerDraftOrder)
                    .stream().filter(p -> specs.playerIDs.contains(p)).toList();
        }
        initDraftOrder(draftManager, players, staticOrder);

        // initialize factions
        List<String> unbannedFactions = new ArrayList<>(Mapper.getFactionsValues().stream()
                .filter(f -> specs.factionSources.contains(f.getSource()))
                .filter(f -> !specs.bannedFactions.contains(f.getAlias()))
                .filter(f -> !f.getAlias().contains("obsidian"))
                .filter(f -> !f.getAlias().contains("neutral"))
                .filter(f -> !f.getAlias().contains("keleres")
                        || "keleresm".equals(f.getAlias())) // Limit the pool to only 1 keleres flavor
                .map(FactionModel::getAlias)
                .toList());
        if (specs.sourceConstraints != null && !specs.sourceConstraints.isEmpty()) {
            Map<ComponentSource, Long> actualBySource = unbannedFactions.stream()
                    .filter(f -> Mapper.getFaction(f) != null)
                    .collect(Collectors.groupingBy(
                            f -> logicalFactionSource(Mapper.getFaction(f).getSource()), Collectors.counting()));
            long unconstrained = unbannedFactions.stream()
                    .filter(f -> Mapper.getFaction(f) != null)
                    .filter(f -> !specs.sourceConstraints.containsKey(
                            logicalFactionSource(Mapper.getFaction(f).getSource())))
                    .count();
            int sumMins = 0, sumMaxes = (int) unconstrained;
            for (Map.Entry<ComponentSource, int[]> e : specs.sourceConstraints.entrySet()) {
                int actual = actualBySource.getOrDefault(e.getKey(), 0L).intValue();
                sumMins += Math.min(e.getValue()[0], actual);
                sumMaxes += Math.min(e.getValue()[1], actual);
            }
            if (sumMins > specs.numFactions) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("setup.milty.run.minimums")
                                .with("total", sumMins)
                                .with("limit", specs.numFactions)
                                .build(game));
                return Msg.of("setup.milty.run.retry").build(game);
            }
            if (sumMaxes < specs.numFactions) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("setup.milty.run.maximums")
                                .with("total", sumMaxes)
                                .with("limit", specs.numFactions)
                                .build(game));
                return Msg.of("setup.milty.run.retry").build(game);
            }
        }

        List<String> factionDraft = createFactionDraft(
                specs.numFactions, unbannedFactions, specs.priorityFactions, specs.sourceConstraints);
        draftManager.setFactionDraft(factionDraft);

        // validate slice count + sources
        int redTiles = draftManager.getRed().size();
        int blueTiles = draftManager.getBlue().size();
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

        String startMsg = Msg.of("setup.milty.run.start").build(game);
        startMsg += Msg.of("setup.milty.run.reset").build(game);
        if (specs.numSlices == maxSlices) {
            startMsg += Msg.of("setup.milty.run.maximum").build(game);
        }

        game.clearTileMap();
        boolean mapChanged = false;
        try {
            mapChanged = MiltyDraftHelper.buildPartialMap(game);
        } catch (Exception e) {
            // Ignore
        }
        for (String player : draftManager.getPlayers()) {
            Player p = game.getPlayer(player);
            p.getCardsInfoThread();
        }

        if (specs.presetSlices != null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Msg.of("setup.milty.run.preset").build(game));
            specs.presetSlices.forEach(draftManager::addSlice);
            MiltyDraftEventRecorder.recordStarted(game, draftManager);
            MiltyDraftDisplayService.repostDraftInformation(draftManager, game);
        } else {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), startMsg);
            GenerateSlicesService.Result result = GenerateSlicesService.generateSlices(event, draftManager, specs);
            if (result.impossibleReason() != null) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        result.impossibleSettingsMessage(specs.numSlices).build(game));
            } else if (!result.slicesCreated()) {
                String msg = Msg.of("setup.milty.run.failed").build(game);
                if (specs.numSlices == maxSlices) {
                    msg += Msg.of("setup.milty.run.fewer").build(game);
                }
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
            } else {
                MiltyDraftEventRecorder.recordStarted(game, draftManager);
                MiltyDraftDisplayService.repostDraftInformation(draftManager, game);

                game.setPhaseOfGame("miltydraft");
                for (String player : draftManager.getPlayers()) {
                    Player p = game.getPlayer(player);
                    game.setStoredValue(p.getUserID() + "queuedMiltyPick", "");
                }
                // SPOOKY SAVE
                GameManager.save(game, "Milty");
                if (game.isThundersEdge()) {
                    ThundersEdgeRulesService.alertTabletalkWithRulesAtStartOfDraft(game);
                }
                for (String player : draftManager.getPlayers()) {
                    Player p = game.getPlayer(player);
                    if (p != draftManager.getCurrentDraftPlayer(game) && p.getCardsInfoThread() != null) {
                        MessageHelper.sendMessageToChannel(
                                p.getCardsInfoThread(),
                                Msg.of("setup.milty.run.queue").withPlayer(p).build(game),
                                draftManager.getQueueButtons(p, game));
                    }
                }
            }
        }
        if (mapChanged) {
            ButtonHelper.updateMap(game, event);
        }
        return null;
    }

    static void initDraftOrder(MiltyDraftManager draftManager, List<String> playerIDs, boolean staticOrder) {
        List<String> players = new ArrayList<>(playerIDs);
        if (!staticOrder) {
            Collections.shuffle(players, RandomHelper.current());
        }

        List<String> playersReversed = new ArrayList<>(players);
        Collections.reverse(playersReversed);

        List<String> draftOrder = new ArrayList<>(players);
        draftOrder.addAll(playersReversed);
        draftOrder.addAll(players);

        draftManager.setDraftOrder(draftOrder);
        draftManager.setPlayers(players);
    }

    /**
     * Builds the faction draft pool.
     * - Banned factions are excluded before this is called (not in {@code factions}).
     * - Priority factions ({@code firstFactions}) bypass source constraints and are added first.
     * - Per-source constraints cap/guarantee the remaining slots per expansion.
     * - If constraints is null/empty, falls back to the original unconstrained shuffle.
     */
    public static List<String> createFactionDraft(
            int factionCount,
            List<String> factions,
            List<String> firstFactions,
            Map<ComponentSource, int[]> constraints) {
        if (constraints == null || constraints.isEmpty()) {
            List<String> randomOrder = new ArrayList<>(firstFactions);
            Collections.shuffle(randomOrder, RandomHelper.current());
            Collections.shuffle(factions, RandomHelper.current());
            randomOrder.addAll(factions);
            List<String> output = new ArrayList<>();
            int i = 0;
            while (output.size() < factionCount) {
                if (i >= randomOrder.size()) return output;
                String f = randomOrder.get(i);
                i++;
                if (!output.contains(f) && factions.contains(f)) output.add(f);
            }
            return output;
        }

        // Priority factions bypass source constraints; add all eligible ones first
        List<String> output = new ArrayList<>();
        for (String pf : firstFactions) {
            if (factions.contains(pf) && !output.contains(pf)) output.add(pf);
        }

        // Count priority factions per logical source so effective min/max accounts for them
        Map<ComponentSource, Integer> priorityCountBySource = new HashMap<>();
        for (String pf : output) {
            FactionModel m = Mapper.getFaction(pf);
            if (m == null) continue;
            priorityCountBySource.merge(logicalFactionSource(m.getSource()), 1, Integer::sum);
        }

        // Group remaining factions by logical source
        Map<ComponentSource, List<String>> bySource = new HashMap<>();
        List<String> unconstrained = new ArrayList<>();
        for (String f : factions) {
            if (output.contains(f)) continue;
            FactionModel m = Mapper.getFaction(f);
            if (m == null) continue;
            ComponentSource logical = logicalFactionSource(m.getSource());
            if (constraints.containsKey(logical)) {
                bySource.computeIfAbsent(logical, _ -> new ArrayList<>()).add(f);
            } else {
                unconstrained.add(f);
            }
        }
        for (List<String> pool : bySource.values()) Collections.shuffle(pool, RandomHelper.current());

        // Apply effective min/max per source
        List<String> guaranteed = new ArrayList<>();
        List<String> available = new ArrayList<>();
        for (Map.Entry<ComponentSource, List<String>> e : bySource.entrySet()) {
            int[] range = constraints.get(e.getKey());
            int priorityCount = priorityCountBySource.getOrDefault(e.getKey(), 0);
            int effectiveMin = Math.max(0, range[0] - priorityCount);
            int effectiveMax = Math.max(0, range[1] - priorityCount);
            List<String> pool = e.getValue();
            for (int i = 0; i < pool.size(); i++) {
                if (i < effectiveMin) guaranteed.add(pool.get(i));
                else if (i < effectiveMax) available.add(pool.get(i));
                // beyond effectiveMax: excluded from pool
            }
        }
        Collections.shuffle(unconstrained, RandomHelper.current());
        available.addAll(unconstrained);
        Collections.shuffle(available, RandomHelper.current());

        // Fill: priority already in output, then guaranteed, then available up to factionCount
        for (String g : guaranteed) {
            if (!output.contains(g)) output.add(g);
        }
        for (String a : available) {
            if (output.size() >= factionCount) break;
            if (!output.contains(a)) output.add(a);
        }

        return output.subList(0, Math.min(factionCount, output.size()));
    }

    static ComponentSource logicalFactionSource(ComponentSource source) {
        return switch (source) {
            case codex1, codex2, codex3, codex4 -> ComponentSource.pok;
            default -> source;
        };
    }

    public static void miltySetup(GenericInteractionCreateEvent event, Game game) {
        MiltySettings menu = game.initializeMiltySettings();
        menu.setRandomSetup(false);
        // TODO: Settings should use a flag for nucleus generation.
        // But for now, trying to keep our settings changes minimal.
        if (event instanceof ButtonInteractionEvent buttonEvent) {
            if (buttonEvent.getButton().getCustomId().endsWith("_nucleus")) {
                menu.getDraftMode().setChosenKey("nucleus");
            }
        }
        menu.postMessageAndButtons(event);
        ButtonHelper.deleteMessage(event);
    }

    public static void setupExtraFactionTiles(Game game, Player player, String faction, String positionHS, Tile tile) {
        // HANDLE GHOSTS' HOME SYSTEM LOCATION
        if ("ghost".equals(faction) || "miltymod_ghost".equals(faction)) {
            if (!game.isBaseGameMode()) {
                tile.addToken(Mapper.getTokenID(Constants.FRONTIER), Constants.SPACE);
            }
            if (game.isTwilightsFallMode()) {
                player.addAbility("echo_of_sacrifice");
            }

            // Add the new tile
            String pos = addAnotherCornerTile(game, "51", positionHS);
            player.setHomeSystemPosition(pos);
        }

        // HANDLE CRIMSON'S HOME SYSTEM LOCATION
        if ("crimson".equals(faction)) {
            if (!game.isBaseGameMode()) {
                tile.addToken(Mapper.getTokenID(Constants.FRONTIER), Constants.SPACE);
            }
            if (!game.isTwilightsFallMode()) {
                tile.addToken(Constants.TOKEN_BREACH_INACTIVE, Constants.SPACE);
            } else {
                player.addAbility("echo_of_divergence");
            }

            // Add the new tile
            String pos = addAnotherCornerTile(game, "118", positionHS);
            player.setHomeSystemPosition(pos);
        }
    }

    private static String addAnotherCornerTile(Game game, String tileID, String anchorPos) {
        if (MapPositionMapper.CORNER_POSITIONS.subList(0, 4).stream()
                .allMatch(corner -> game.getTileByPosition(corner) != null)) {
            Point anchor = MapPositionMapper.getTilePosition(anchorPos);
            String position = MapPositionMapper.CORNER_POSITIONS.subList(4, 8).stream()
                    .filter(corner -> game.getTileByPosition(corner) == null)
                    .min(Comparator.comparingDouble(corner -> {
                        Point point = MapPositionMapper.getTilePosition(corner);
                        return anchor == null || point == null ? 0 : point.distance(anchor);
                    }))
                    .orElse(null);
            if (position == null) {
                MessageHelper.sendMessageToChannel(
                        game.getActionsChannel(),
                        "# " + game.getPing() + " UNABLE TO ADD ANOTHER CORNER TILE. PLEASE RESOLVE.");
                return null;
            }
            game.setTile(new Tile(tileID, position));
            return position;
        }
        record TileAndAnchor(Tile tile, String pos) {}
        List<TileAndAnchor> tilesWithAnchors = Stream.of("tl", "tr", "bl", "br")
                .map(game::getTileByPosition)
                .filter(Objects::nonNull)
                .map(t -> new TileAndAnchor(t, getAnchorPositionForTile(game, t)))
                .collect(Collectors.toCollection(ArrayList::new));
        tilesWithAnchors.add(new TileAndAnchor(new Tile(tileID, "tl"), anchorPos));
        if (tilesWithAnchors.size() > 4) {
            String err = Msg.of("setup.milty.cornerTile")
                    .with("ping", game.getPing())
                    .build(game);
            MessageHelper.sendMessageToChannel(game.getActionsChannel(), err);
            return null;
        }
        String pos = "tr";
        for (List<String> positions : CollectionUtils.permutations(List.of("tl", "tr", "bl", "br"))) {
            boolean acceptable = true;
            Point center = MapPositionMapper.getTilePosition("000");
            for (int x = 0; x < tilesWithAnchors.size(); x++) {
                String xAnchorPos = tilesWithAnchors.get(x).pos();
                if (xAnchorPos != null) {
                    Point anchor = MapPositionMapper.getTilePosition(xAnchorPos);
                    String corner = positions.get(x);
                    acceptable &= switch (corner) {
                        case "tl" -> anchor.x <= center.x && anchor.y <= center.y;
                        case "tr" -> anchor.x >= center.x && anchor.y <= center.y;
                        case "bl" -> anchor.x <= center.x && anchor.y >= center.y;
                        case "br" -> anchor.x >= center.x && anchor.y >= center.y;
                        default -> false;
                    };
                }
            }
            if (acceptable) {
                for (int x = 0; x < positions.size(); x++) {
                    String corner = positions.get(x);
                    if (x >= tilesWithAnchors.size()) {
                        game.getTileMap().remove(corner);
                    } else {
                        Tile tile = tilesWithAnchors.get(x).tile();
                        if (tile.getTileID().equals(tileID)) pos = corner;
                        tile.setPosition(corner);
                        game.setTile(tile);
                    }
                }
            }
        }
        return pos;
    }

    private static String getAnchorPositionForTile(Game game, Tile t) {
        return switch (t.getTileID()) {
            case "51" -> game.getTile("17").getPosition();
            case "118" -> game.getTile("94").getPosition();
            default -> null;
        };
    }
}
