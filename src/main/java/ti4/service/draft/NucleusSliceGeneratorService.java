package ti4.service.draft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Tile;
import ti4.helpers.DistanceTool;
import ti4.helpers.ListHelper;
import ti4.helpers.RandomHelper;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.MapTemplateModel;
import ti4.model.MapTemplateModel.MapTemplateTile;
import ti4.model.Mapper;
import ti4.model.PlanetTypeModel.PlanetType;
import ti4.service.milty.MiltyDraftSlice;
import ti4.service.milty.MiltyDraftTile;
import ti4.service.milty.TierList;

// "borrowed heavily" from https://github.com/heisenbugged/ti4-lab/blob/main/app/draft/heisen/generateMap.ts

// WARNING: Don't change this file without making sure these pass pretty often:
// - src\test\java\ti4\service\draft\NucleusSliceGeneratorServiceTest.java

@UtilityClass
public class NucleusSliceGeneratorService {
    private static final int ATTEMPTS = 50_000;
    // Core slices are filled by the most suitable tile. This leads to certain tiles
    // being used over and over.
    // Ex. if a slice is just one empty tile, often rigels/devils will be the best fit.
    // Volatility is the chance that we will skip the current best tile, and is applied recursively.
    private static final float CORE_FILL_VOLATILITY = 0.2f;
    // Up to 10 swaps should make a big difference for most map sizes.
    private static final int MAX_REBALANCE_TRAITS = 10;
    // Max spread of 2 is pretty reasonable for most map templates and player counts,
    // regardless of other settings.
    private static final int MAX_TRAIT_SPREAD = 2;

    // Major known issues:
    // - Because the Nucleus is made up of several slices which share some times (e.g. equidistants),
    //   it's usually the case that the last placement was actually already done as the first placmeent.
    //   This is not accounted for very well, and can result in bad tile counts even in otherwise good maps.
    // - The above issue primarily happens in 212, because that is the equidistant between first and last seats.
    //   It would be better if the issue was at least distributed randomly.
    // - For 7+ player maps, we're allowing the nucleus to have +/- 1 red-backed tile than it should.
    //   Due to insufficient tile options, this seems necessary.

    /**
     * Generates the 'nucleus' by placing map tiles according to MemePhilosopher's
     * work.
     * Simultaneously produce the draft slices that players will draft.
     * The nucleus is placed directly on the game map, so isn't returned here.
     * TODO: Get flexible on wormhole types, legendaries, etc.
     *
     * @return The slices that were generated for drafting.
     */
    public List<MiltyDraftSlice> generateNucleusAndSlices(GenericInteractionCreateEvent event, DraftSpec draftSpecs) {
        Game game = draftSpecs.getGame();
        MapTemplateModel mapTemplate = draftSpecs.getTemplate();
        if (!mapTemplate.isNucleusTemplate()) {
            String message = "Map template " + mapTemplate.getAlias()
                    + " is not a nucleus template, but nucleus generation was requested.";
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
            return null;
        }

        // Under certain conditions, we should be flexible about how tiles are selected.
        // Drafts that use many available slices can fail very often if we don't allow
        // some specific rules
        // to be flexible.
        boolean strictMode = useStrictMode(mapTemplate);
        NucleusSpecs nucleusSpecs = new NucleusSpecs(draftSpecs);
        for (int i = 0; i < ATTEMPTS; i++) {
            NucleusOutcome outcome = tryGenerateNucleusAndSlices(game, mapTemplate, nucleusSpecs, strictMode);
            if (outcome.slices != null) {
                return outcome.slices;
            }
        }

        return null;
    }

    /**
     * Generate the nucleus and slices, returning the outcome (success or failure
     * reason).
     * Will attempt to generate a successful outcome many times, and the problem
     * returned
     * is the most common failure reason.
     * Pre-conditions:
     * - game.getDraftTileManager() has been initialized with desired component sources
     * - game.getTileMap() has been initialized with placeholder (draft/nucleus) tiles and hyperlanes
     * @param event
     * @param game
     * @param nucleusSpecs
     * @return
     */
    NucleusOutcome generateNucleusAndSlices(GenericInteractionCreateEvent event, Game game, NucleusSpecs nucleusSpecs) {
        String mapTemplateId = game.getMapTemplateID();
        MapTemplateModel mapTemplate = Mapper.getMapTemplate(mapTemplateId);
        if (!mapTemplate.isNucleusTemplate()) {
            String message = "Map template " + mapTemplate.getAlias()
                    + " is not a nucleus template, but nucleus generation was requested.";
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
            return new NucleusOutcome(null, "Map template is not a nucleus template.");
        }

        // Under certain conditions, we should be flexible about how tiles are selected.
        // Drafts that use many available slices can fail very often if we don't allow
        // some specific rules
        // to be flexible.
        boolean strictMode = useStrictMode(mapTemplate);
        Map<String, Integer> failureReasons = new HashMap<>();
        for (int i = 0; i < ATTEMPTS; i++) {
            NucleusOutcome outcome = tryGenerateNucleusAndSlices(game, mapTemplate, nucleusSpecs, strictMode);
            if (outcome.slices != null) {
                return outcome;
            }

            failureReasons.put(outcome.failureReason(), failureReasons.getOrDefault(outcome.failureReason(), 0) + 1);
        }

        String mostCommonFailure = failureReasons.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("No registered failures");
        return new NucleusOutcome(null, mostCommonFailure);
    }

    public static boolean useStrictMode(MapTemplateModel mapTemplate) {
        return mapTemplate.getPlayerCount() + mapTemplate.getNucleusSliceCount() < 14;
    }

    public record NucleusOutcome(
            List<MiltyDraftSlice> slices, String failureReason, Map<String, String> nucleusTileIdsByPosition) {

        NucleusOutcome(List<MiltyDraftSlice> slices, String failureReason) {
            this(slices, failureReason, Map.of());
        }

        public void placeNucleus(Game game) {
            nucleusTileIdsByPosition.forEach((position, tileId) -> game.setTile(new Tile(tileId, position)));
        }
    }

    public NucleusOutcome tryGenerateNucleusAndSlices(
            Game game, MapTemplateModel mapTemplate, NucleusSpecs nucleusSpecs, boolean strictMode) {

        // Reset map and draft tiles
        DraftTileManager tileManager = game.getDraftTileManager();
        if (tileManager.getAll().isEmpty()) {
            return new NucleusOutcome(null, "No draft tiles available to generate nucleus and slices.");
        }

        int numPlayerSlices = Math.max(mapTemplate.getPlayerCount(), nucleusSpecs.numSlices());
        Integer numNucleusSlices = mapTemplate.getNucleusSliceCount();
        List<Integer> mapWormholeOptions =
                ListHelper.listOfIntegers(nucleusSpecs.minMapWormholes(), nucleusSpecs.maxMapWormholes());
        List<Integer> nucleusWormholeOptions =
                ListHelper.listOfIntegers(nucleusSpecs.minNucleusWormholes(), nucleusSpecs.maxNucleusWormholes());

        Integer numNucleusAlphaWormholes = ListHelper.randomPick(nucleusWormholeOptions);
        Integer numNucleusBetaWormholes = ListHelper.randomPick(nucleusWormholeOptions);
        Integer numMapAlphaWormholes = ListHelper.randomPick(mapWormholeOptions);
        Integer numMapBetaWormholes = ListHelper.randomPick(mapWormholeOptions);

        List<Integer> nucleusLegendaryOptions =
                ListHelper.listOfIntegers(nucleusSpecs.minNucleusLegendaries(), nucleusSpecs.maxNucleusLegendaries());
        Integer numNucleusLegendaries = ListHelper.randomPick(nucleusLegendaryOptions);
        List<Integer> mapLegendaryOptions =
                ListHelper.listOfIntegers(nucleusSpecs.minMapLegendaries(), nucleusSpecs.maxMapLegendaries());
        Integer numMapLegendaries = ListHelper.randomPick(mapLegendaryOptions);

        List<MiltyDraftTile> alphaTiles = tileManager.filterAll(MiltyDraftTile::isHasAlphaWH);
        List<MiltyDraftTile> betaTiles = tileManager.filterAll(MiltyDraftTile::isHasBetaWH);

        List<MiltyDraftTile> legendaryTiles = tileManager.filterAll(MiltyDraftTile::isLegendary);
        List<MapTemplateTile> nucleusTiles = new ArrayList<>(mapTemplate.getTemplateTiles().stream()
                .filter(tile -> tile.getNucleusNumbers() != null
                        && !tile.getNucleusNumbers().isEmpty())
                .toList());

        numMapAlphaWormholes = Math.min(numMapAlphaWormholes, alphaTiles.size());
        numMapBetaWormholes = Math.min(numMapBetaWormholes, betaTiles.size());
        numNucleusAlphaWormholes = Math.min(numNucleusAlphaWormholes, alphaTiles.size());
        numNucleusBetaWormholes = Math.min(numNucleusBetaWormholes, betaTiles.size());

        numMapLegendaries = Math.min(numMapLegendaries, legendaryTiles.size());
        numNucleusLegendaries = Math.min(numNucleusLegendaries, numMapLegendaries);

        Collections.shuffle(alphaTiles, RandomHelper.current());
        Collections.shuffle(betaTiles, RandomHelper.current());
        Collections.shuffle(legendaryTiles, RandomHelper.current());
        Collections.shuffle(nucleusTiles, RandomHelper.current());

        DistanceTool distanceTool = new DistanceTool(game);

        List<PlacedTile> placedAlphaTiles =
                distributeByDistance(nucleusTiles, alphaTiles, numNucleusAlphaWormholes, distanceTool, null);
        List<PlacedTile> placedBetaTiles =
                distributeByDistance(nucleusTiles, betaTiles, numNucleusBetaWormholes, distanceTool, null);
        List<PlacedTile> placedLegendaryTiles =
                distributeByDistance(nucleusTiles, legendaryTiles, numNucleusLegendaries, distanceTool, null);

        int remainingAlphaWormholes = Math.max(numMapAlphaWormholes - placedAlphaTiles.size(), 0);
        int remainingBetaWormholes = Math.max(numMapBetaWormholes - placedBetaTiles.size(), 0);
        int requiredLegendaries = Math.max(numMapLegendaries - placedLegendaryTiles.size(), 0);

        List<PlacedTile> allPlacedTiles = new ArrayList<>();
        allPlacedTiles.addAll(placedAlphaTiles);
        allPlacedTiles.addAll(placedBetaTiles);
        allPlacedTiles.addAll(placedLegendaryTiles);

        List<MiltyDraftTile> availableTiles = new ArrayList<>(
                tileManager.filterAll(tile -> allPlacedTiles.stream().noneMatch(pt -> pt.draftTile.equals(tile))));
        Collections.shuffle(availableTiles, RandomHelper.current());
        List<MiltyDraftSlice> playerSlices = generatePlayerSlices(
                tileManager,
                numPlayerSlices,
                mapTemplate.getTilesPerPlayer(),
                availableTiles,
                remainingAlphaWormholes,
                remainingBetaWormholes,
                requiredLegendaries,
                strictMode);

        if (playerSlices == null) {
            return new NucleusOutcome(null, "Failed to generate player slices; could not place all required tiles.");
        }

        // Remove wormholes and legendaries that weren't placed as required tiles
        availableTiles.removeIf(t -> t.isHasAlphaWH() || t.isHasBetaWH() || t.isLegendary());

        Collections.shuffle(availableTiles, RandomHelper.current());
        Map<TierList, List<MiltyDraftTile>> tieredAvailableTiles =
                tierTiles(tileManager, new ArrayList<>(availableTiles));
        List<List<MapTemplateTile>> coreSliceLocations = new ArrayList<>();
        for (int i = 0; i < numNucleusSlices; i++) {
            coreSliceLocations.add(new ArrayList<>());
            int nucleusNumber = i + 1;
            coreSliceLocations
                    .get(i)
                    .addAll(mapTemplate.getTemplateTiles().stream()
                            .filter(t -> t.getNucleusNumbers() != null
                                    && t.getNucleusNumbers().contains(nucleusNumber))
                            .toList());
        }

        if (!fillNucleus(
                nucleusSpecs,
                coreSliceLocations,
                tieredAvailableTiles,
                allPlacedTiles,
                tileManager,
                distanceTool,
                strictMode)) {
            return new NucleusOutcome(null, "Failed to fill Nucleus; could not find suitable tiles.");
        }

        // Make some attempts to rebalance traits. This will modify parameter objects.
        Predicate<MiltyDraftTile> isNotPlaced = dt -> allPlacedTiles.stream().noneMatch(pt -> pt.draftTile.equals(dt));
        availableTiles =
                new ArrayList<>(availableTiles.stream().filter(isNotPlaced).toList());
        rebalanceTraits(playerSlices, allPlacedTiles, availableTiles);

        // Validate map and nucleus balance
        String failureReason =
                validateMapAndSlices(nucleusSpecs, allPlacedTiles, playerSlices, mapTemplate, distanceTool);
        if (failureReason != null) {
            return new NucleusOutcome(null, failureReason);
        }

        Map<String, String> nucleusTileIdsByPosition = new HashMap<>();
        for (PlacedTile pt : allPlacedTiles) {
            nucleusTileIdsByPosition.put(
                    pt.mapTile.getPos(), pt.draftTile.getTile().getTileID());
        }
        NucleusOutcome outcome = new NucleusOutcome(playerSlices, null, nucleusTileIdsByPosition);
        outcome.placeNucleus(game);
        return outcome;
    }

    private String validateMapAndSlices(
            NucleusSpecs nucleusSpecs,
            List<PlacedTile> placedTiles,
            List<MiltyDraftSlice> playerSlices,
            MapTemplateModel mapTemplate,
            DistanceTool distanceTool) {
        List<Integer> slicePlanetCounts = playerSlices.stream()
                .map(slice -> slice.getTiles().stream()
                        .map(t -> t.getTile().getPlanetUnitHolders().size())
                        .reduce(0, Integer::sum))
                .toList();
        Integer minSlicePlanets =
                slicePlanetCounts.stream().min(Integer::compareTo).orElse(0);
        Integer maxSlicePlanets =
                slicePlanetCounts.stream().max(Integer::compareTo).orElse(0);

        Float minSliceRes = playerSlices.stream()
                .map(slice -> slice.getTiles().stream()
                        .map(t -> t.getMiltyRes() + 0.5f * t.getMiltyFlex())
                        .reduce(0.0f, Float::sum))
                .min(Float::compareTo)
                .orElse(0.0f);
        Float minSliceInf = playerSlices.stream()
                .map(slice -> slice.getTiles().stream()
                        .map(t -> t.getMiltyInf() + 0.5f * t.getMiltyFlex())
                        .reduce(0.0f, Float::sum))
                .min(Float::compareTo)
                .orElse(0.0f);

        List<Integer> sliceSpends = playerSlices.stream()
                .map(slice -> slice.getOptimalRes() + slice.getOptimalInf() + slice.getOptimalFlex())
                .toList();
        Integer minSliceSpend = sliceSpends.stream().min(Integer::compareTo).orElse(0);
        Integer maxSliceSpend = sliceSpends.stream().max(Integer::compareTo).orElse(0);

        Map<Integer, Integer> coreSpends = new HashMap<>();
        for (PlacedTile pt : placedTiles) {
            MapTemplateTile mapTile = pt.mapTile;
            if (mapTile.getNucleusNumbers() == null) continue;

            MiltyDraftTile draftTile = pt.draftTile;
            Integer tileSpend = draftTile.getMiltyRes() + draftTile.getMiltyInf() + draftTile.getMiltyFlex();

            for (Integer nucleusNumber : mapTile.getNucleusNumbers()) {
                coreSpends.put(nucleusNumber, coreSpends.getOrDefault(nucleusNumber, 0) + tileSpend);
            }
        }
        Integer minCoreSpend =
                coreSpends.values().stream().min(Integer::compareTo).orElse(0);
        Integer maxCoreSpend =
                coreSpends.values().stream().max(Integer::compareTo).orElse(0);
        int coreSliceBalance = maxCoreSpend - minCoreSpend;

        Integer coreRedTiles = (int) placedTiles.stream()
                .filter(pt ->
                        pt.draftTile.getTierList() == TierList.red || pt.draftTile.getTierList() == TierList.anomaly)
                .count();
        Integer sliceRedTiles = (int) playerSlices.stream()
                .flatMap(slice -> slice.getTiles().stream())
                .filter(t -> t.getTierList() == TierList.red || t.getTierList() == TierList.anomaly)
                .count();
        int totalRedTiles = coreRedTiles + sliceRedTiles;

        boolean anomaliesTouching = false;
        for (int i = 0; i < placedTiles.size(); ++i) {
            PlacedTile tileA = placedTiles.get(i);
            if (!tileA.draftTile.getTile().isAnomaly()) continue;

            for (int j = i + 1; j < placedTiles.size(); ++j) {
                PlacedTile tileB = placedTiles.get(j);
                if (!tileB.draftTile.getTile().isAnomaly()) continue;

                if (distanceTool.getNattyDistance(tileA.mapTile.getPos(), tileB.mapTile.getPos()) == 1) {
                    anomaliesTouching = true;
                    break;
                }
            }
            if (anomaliesTouching) break;
        }

        if (minSliceRes < nucleusSpecs.minSliceRes()) {
            return "A player slice has less than " + nucleusSpecs.minSliceRes() + " total optimal resource.";
        }
        if (minSliceInf < nucleusSpecs.minSliceInf()) {
            return "A player slice has less than " + nucleusSpecs.minSliceInf() + " total optimal influence.";
        }
        if (minSliceSpend < nucleusSpecs.minSliceValue()) {
            return "A player slice has less than " + nucleusSpecs.minSliceValue() + " total optimal spend.";
        }
        if (maxSliceSpend > nucleusSpecs.maxSliceValue()) {
            return "A player slice has more than " + nucleusSpecs.maxSliceValue() + " total optimal spend.";
        }
        if (minSlicePlanets < nucleusSpecs.minSlicePlanets()) {
            return "A player slice has less than " + nucleusSpecs.minSlicePlanets() + " planets.";
        }
        if (maxSlicePlanets > nucleusSpecs.maxSlicePlanets()) {
            return "A player slice has more than " + nucleusSpecs.maxSlicePlanets() + " planets.";
        }
        if (totalRedTiles < nucleusSpecs.expectedRedTiles()) {
            return "The map has less than the expected " + nucleusSpecs.expectedRedTiles()
                    + " red/anomaly tiles total.";
        }
        if (minCoreSpend < nucleusSpecs.minNucleusValue()) {
            return "A core slice has less than " + nucleusSpecs.minNucleusValue() + " total optimal spend.";
        }
        if (maxCoreSpend > nucleusSpecs.maxNucleusValue()) {
            return "A core slice has more than " + nucleusSpecs.maxNucleusValue() + " total optimal spend.";
        }
        if (coreSliceBalance > nucleusSpecs.maxNucleusQualityDifference()) {
            return "The core slices are imbalanced by more than " + nucleusSpecs.maxNucleusQualityDifference()
                    + " total optimal spend.";
        }
        if (anomaliesTouching) {
            return "Two or more anomalies are touching.";
        }

        // Check for errors just in case
        // - No tile appears more than once
        // - No position has more than one tile placed on it
        // - Every position with a Nucleus number has a tile placed on it
        Set<String> seenTileIds = new HashSet<>();
        Set<String> seenPositions = new HashSet<>();
        for (PlacedTile pt : placedTiles) {
            if (seenTileIds.contains(pt.draftTile.getTile().getTileID())) {
                BotLogger.warning("Tile " + pt.draftTile.getTile().getTileID() + " appears more than once.");
                return "A tile (" + pt.draftTile.getTile().getTileID() + ") appears more than once on the map.";
            }
            seenTileIds.add(pt.draftTile.getTile().getTileID());
            if (seenPositions.contains(pt.mapTile.getPos())) {
                BotLogger.warning("Map position " + pt.mapTile.getPos() + " has more than one tile placed on it.");
                return "A map position (" + pt.mapTile.getPos() + ") has more than one tile placed on it.";
            }
            seenPositions.add(pt.mapTile.getPos());
        }
        for (MiltyDraftSlice slice : playerSlices) {
            for (MiltyDraftTile dt : slice.getTiles()) {
                if (seenTileIds.contains(dt.getTile().getTileID())) {
                    BotLogger.warning("Tile " + dt.getTile().getTileID()
                            + " appears more than once (maybe once in map, once in slice).");
                    return "A tile (" + dt.getTile().getTileID() + ") appears more than once on the map/slices.";
                }
                seenTileIds.add(dt.getTile().getTileID());
            }
        }
        for (MapTemplateTile mapTile : mapTemplate.getTemplateTiles()) {
            if (mapTile.getNucleusNumbers() == null
                    || mapTile.getNucleusNumbers().isEmpty()) continue;
            if (!seenPositions.contains(mapTile.getPos())) {
                BotLogger.warning(
                        "Map position " + mapTile.getPos() + " with a nucleus number has no tile placed on it.");
                return "A map position (" + mapTile.getPos() + ") with a nucleus number has no tile placed on it.";
            }
        }

        return null;
    }

    private void rebalanceTraits(
            List<MiltyDraftSlice> slices, List<PlacedTile> placedTiles, List<MiltyDraftTile> availableTiles) {

        for (int i = 0; i < MAX_REBALANCE_TRAITS; i++) {
            boolean changed = tryRebalanceTraits(slices, placedTiles, availableTiles);
            if (!changed) break;
        }
    }

    private boolean tryRebalanceTraits(
            List<MiltyDraftSlice> slices, List<PlacedTile> placedTiles, List<MiltyDraftTile> availableTiles) {

        PlanetTraits totalTraits = countAllTraits(placedTiles, slices);
        PlanetType maxTrait = totalTraits.max();
        PlanetType minTrait = totalTraits.min();
        int spread = totalTraits.spread();
        if (spread <= MAX_TRAIT_SPREAD) return false;

        MiltyDraftTile toRemove = null;
        MiltyDraftTile toAdd = null;
        Integer bestSpread = null;

        // Get all tiles in slices and in nucleus that could be removed to improve the
        // board
        List<MiltyDraftTile> removeCandidates = new ArrayList<>();
        placedTiles.stream()
                .map(pt -> pt.draftTile)
                .filter(dt -> isRemoveCandidate(dt, maxTrait, true))
                .forEach(removeCandidates::add);
        slices.stream()
                .flatMap(s -> s.getTiles().stream())
                .filter(dt -> isRemoveCandidate(dt, maxTrait, false))
                .forEach(removeCandidates::add);

        // Sort by who has the most of the max trait
        Comparator<MiltyDraftTile> descendingTraitComparator = Comparator.comparing(
                        (MiltyDraftTile draftTile) -> countTraits(draftTile).get(maxTrait))
                .reversed();
        removeCandidates.sort(descendingTraitComparator);

        // Check for good adds vs each individual remove candidate
        for (MiltyDraftTile removeCandidate : removeCandidates) {
            Predicate<MiltyDraftTile> planetCountsSimilar = dt -> Math.abs(dt.getTile()
                                    .getPlanetUnitHolders()
                                    .size()
                            - removeCandidate.getTile().getPlanetUnitHolders().size())
                    <= 1;
            List<MiltyDraftTile> addCandidates = availableTiles.stream()
                    .filter(dt -> countTraits(dt).get(minTrait) > 0)
                    .filter(planetCountsSimilar)
                    .toList();

            // For each add candidate, see if it would improve the board
            for (MiltyDraftTile addCandidate : addCandidates) {
                PlanetTraits newStats = countAllTraits(placedTiles, slices);
                newStats = newStats.add(countTraits(addCandidate));
                newStats = newStats.subtract(countTraits(removeCandidate));
                int newSpread = newStats.spread();
                if (bestSpread == null || newSpread < bestSpread) {
                    bestSpread = newSpread;
                    toRemove = removeCandidate;
                    toAdd = addCandidate;
                }
            }
        }

        if (bestSpread == null) return false;

        // Search for the remove tile on board and in slices, then swap when found
        for (PlacedTile pt : placedTiles) {
            if (pt.draftTile.equals(toRemove)) {
                placedTiles.remove(pt);
                placedTiles.add(new PlacedTile(pt.mapTile, toAdd));
                return true;
            }
        }
        for (MiltyDraftSlice slice : slices) {
            List<MiltyDraftTile> tiles = new ArrayList<>(slice.getTiles());
            for (int i = 0; i < tiles.size(); i++) {
                if (tiles.get(i).equals(toRemove)) {
                    tiles.set(i, toAdd);
                    slice.setTiles(tiles);
                    return true;
                }
            }
        }

        BotLogger.warning("Trying to rebalance traits, but couldn't find the tile to remove?");

        return false;
    }

    private boolean isRemoveCandidate(MiltyDraftTile draftTile, PlanetType maxTrait, boolean isOnBoard) {
        if (draftTile.getTile().getPlanetUnitHolders().isEmpty()) return false;
        List<Planet> planets = draftTile.getTile().getPlanetUnitHolders();
        boolean hasMax = planets.stream()
                .anyMatch(p -> p.getPlanetModel().getPlanetTypes().contains(maxTrait));
        boolean hasBoardWormholes = isOnBoard && draftTile.hasAnyWormhole();
        return hasMax && !hasBoardWormholes;
    }

    private record PlanetTraits(int cultural, int industrial, int hazardous) {
        public PlanetTraits add(PlanetTraits other) {
            return new PlanetTraits(
                    cultural + other.cultural, industrial + other.industrial, hazardous + other.hazardous);
        }

        public PlanetTraits subtract(PlanetTraits other) {
            return new PlanetTraits(
                    cultural - other.cultural, industrial - other.industrial, hazardous - other.hazardous);
        }

        public int get(PlanetType type) {
            return switch (type) {
                case CULTURAL -> cultural;
                case INDUSTRIAL -> industrial;
                case HAZARDOUS -> hazardous;
                default -> 0;
            };
        }

        public PlanetType max() {
            if (cultural >= industrial && cultural >= hazardous) {
                return PlanetType.CULTURAL;
            } else if (industrial >= hazardous) {
                return PlanetType.INDUSTRIAL;
            } else {
                return PlanetType.HAZARDOUS;
            }
        }

        public PlanetType min() {
            if (cultural <= industrial && cultural <= hazardous) {
                return PlanetType.CULTURAL;
            } else if (industrial <= hazardous) {
                return PlanetType.INDUSTRIAL;
            } else {
                return PlanetType.HAZARDOUS;
            }
        }

        public int spread() {
            return Math.max(cultural, Math.max(industrial, hazardous))
                    - Math.min(cultural, Math.min(industrial, hazardous));
        }
    }

    private PlanetTraits countTraits(MiltyDraftTile tile) {
        int cultural = 0;
        int industrial = 0;
        int hazardous = 0;
        for (Planet planet : tile.getTile().getPlanetUnitHolders()) {
            for (PlanetType planetType : planet.getPlanetModel().getPlanetTypes()) {
                switch (planetType) {
                    case CULTURAL -> cultural++;
                    case INDUSTRIAL -> industrial++;
                    case HAZARDOUS -> hazardous++;
                    default -> {}
                }
            }
        }
        return new PlanetTraits(cultural, industrial, hazardous);
    }

    private PlanetTraits countAllTraits(List<PlacedTile> placedTiles, List<MiltyDraftSlice> slices) {
        PlanetTraits total = new PlanetTraits(0, 0, 0);
        for (PlacedTile pt : placedTiles) {
            PlanetTraits traits = countTraits(pt.draftTile);
            total = total.add(traits);
        }
        for (MiltyDraftSlice slice : slices) {
            for (MiltyDraftTile tile : slice.getTiles()) {
                PlanetTraits traits = countTraits(tile);
                total = total.add(traits);
            }
        }
        return total;
    }

    private boolean fillNucleus(
            NucleusSpecs nucleusSpecs,
            List<List<MapTemplateTile>> coreSliceLocations,
            Map<TierList, List<MiltyDraftTile>> tieredAvailableTiles,
            List<PlacedTile> placedTiles,
            DraftTileManager draftTileManager,
            DistanceTool distanceTool,
            boolean strictMode) {
        for (List<MapTemplateTile> sliceLocations : coreSliceLocations) {
            List<TierList> sliceTiers = getRandomTierPicks(sliceLocations.size());

            // Generate tierlist picks for this nucleus slice
            if (sliceLocations.size() != sliceTiers.size()) {
                BotLogger.warning("Mismatched slice location and tier list sizes in fillNucleus");
                return false;
            }
            Collections.shuffle(sliceTiers, RandomHelper.current());

            // First, iterate through each location to see what already has something placed
            List<MapTemplateTile> unplacedLocations = new ArrayList<>();
            for (MapTemplateTile location : sliceLocations) {
                MiltyDraftTile placedTile = placedTiles.stream()
                        .filter(pt -> pt.mapTile.equals(location))
                        .map(pt -> pt.draftTile)
                        .findFirst()
                        .orElse(null);

                if (placedTile == null) {
                    unplacedLocations.add(location);
                } else {
                    // Try to remove a sliceTier entry that matches the placed tile, if possible.
                    // If not possible, just try to get as close as we can.
                    TierList placedTier = draftTileManager.getRelativeTier(placedTile);
                    if (!popSimilarTier(sliceTiers, placedTier, strictMode)) {
                        return false;
                    }
                }
            }

            // For each position in the slice
            for (MapTemplateTile location : unplacedLocations) {
                // Get our preferred tier for this tile
                TierList desiredTier = sliceTiers.removeFirst();

                // Get adjacent tiles
                List<PlacedTile> adjacentTiles = placedTiles.stream()
                        .filter(pt -> distanceTool.getNattyDistance(pt.mapTile.getPos(), location.getPos()) == 1)
                        .toList();

                // Check if any adjacent tiles are anomalies
                boolean adjacentAnomalies = adjacentTiles.stream()
                        .anyMatch(pt -> pt.draftTile.getTile().isAnomaly());

                // Predicate to filter based on anomaly adjacency
                Predicate<MiltyDraftTile> anomalyPredicate = tile -> {
                    if (adjacentAnomalies) {
                        return !tile.getTile().isAnomaly();
                    }
                    return true;
                };

                // Get candidate tiles of the desired tier, filtering out anomalies if adjacent
                // to one
                List<MiltyDraftTile> candidateTiles = tieredAvailableTiles.get(desiredTier).stream()
                        .filter(anomalyPredicate)
                        .toList();

                // If empty, try to find the highest tier that has candidates
                if (candidateTiles.isEmpty()) {
                    candidateTiles = tieredAvailableTiles.entrySet().stream()
                            // Sorting an enum in java puts it in the order it was declared
                            // so this will check high -> mid -> low -> red / anomaly
                            .sorted(Map.Entry.comparingByKey())
                            .map(Map.Entry::getValue)
                            .map(tiles ->
                                    tiles.stream().filter(anomalyPredicate).toList())
                            .filter(tiles -> !tiles.isEmpty())
                            .findFirst()
                            .orElse(List.of());
                }

                // If STILL empty, get the desired tier list regardless of anomaly adjacency
                if (candidateTiles.isEmpty()) {
                    candidateTiles = tieredAvailableTiles.get(desiredTier);
                }

                // If STILL STILL empty, we've failed
                if (candidateTiles.isEmpty()) {
                    return false;
                }

                // Sort tiles by how well they'll balance the core slice
                if (candidateTiles.size() > 1) {
                    List<PlacedTile> inSliceTiles = placedTiles.stream()
                            .filter(pt -> sliceLocations.contains(pt.mapTile))
                            .toList();

                    candidateTiles = candidateTiles.stream()
                            .sorted((candidate1, candidate2) -> {
                                MiltyDraftSlice slice1 = new MiltyDraftSlice();
                                slice1.setTiles(new ArrayList<>());
                                slice1.getTiles().add(candidate1);
                                slice1.getTiles()
                                        .addAll(inSliceTiles.stream()
                                                .map(pt -> pt.draftTile)
                                                .toList());
                                MiltyDraftSlice slice2 = new MiltyDraftSlice();
                                slice2.setTiles(new ArrayList<>());
                                slice2.getTiles().add(candidate2);
                                slice2.getTiles()
                                        .addAll(inSliceTiles.stream()
                                                .map(pt -> pt.draftTile)
                                                .toList());
                                int total1 = slice1.getOptimalRes() + slice1.getOptimalInf() + slice1.getOptimalFlex();
                                int total2 = slice2.getOptimalRes() + slice2.getOptimalInf() + slice2.getOptimalFlex();

                                boolean inOptimalRange1 = total1 >= nucleusSpecs.minNucleusValue()
                                        && total1 <= nucleusSpecs.maxNucleusValue();
                                boolean inOptimalRange2 = total2 >= nucleusSpecs.minNucleusValue()
                                        && total2 <= nucleusSpecs.maxNucleusValue();

                                if (inOptimalRange1 && !inOptimalRange2) {
                                    return -1;
                                } else if (!inOptimalRange1 && inOptimalRange2) {
                                    return 1;
                                } else {
                                    int targetOptimal =
                                            (nucleusSpecs.minNucleusValue() + nucleusSpecs.maxNucleusValue()) / 2;
                                    return Integer.compare(
                                            Math.abs(targetOptimal - total1), Math.abs(targetOptimal - total2));
                                }
                            })
                            .toList();
                }

                if (!candidateTiles.isEmpty()) {
                    MiltyDraftTile chosenTile = null;
                    // Prefer tiles by suitability, but allow some randomness
                    for (MiltyDraftTile candidate : candidateTiles) {
                        if (RandomHelper.current().nextFloat() > CORE_FILL_VOLATILITY) {
                            chosenTile = candidate;
                            break;
                        }
                    }
                    // If we didn't pick one randomly, just take the first
                    if (chosenTile == null) {
                        chosenTile = candidateTiles.getFirst();
                    }
                    // Place the chosen tile, then remove it from all candidacy lists
                    placedTiles.add(new PlacedTile(location, chosenTile));
                    for (List<MiltyDraftTile> miltyDraftTiles : tieredAvailableTiles.values()) {
                        miltyDraftTiles.remove(chosenTile);
                    }
                }
            }
        }

        return true;
    }

    private List<MiltyDraftSlice> generatePlayerSlices(
            DraftTileManager tileManager,
            int numPlayerSlices,
            int sliceSize,
            List<MiltyDraftTile> availableSystems,
            int numAlphas,
            int numBetas,
            int numLegendaries,
            boolean strictMode) {

        // Generate a list of tiers to pick for each slice.
        // The generation should go [blue, red, blue] then repeat that pattern.
        List<List<TierList>> slicesAsTierLists = new ArrayList<>();
        for (int i = 0; i < numPlayerSlices; i++) {
            List<TierList> sliceTiers = getRandomTierPicks(sliceSize);
            Collections.shuffle(sliceTiers, RandomHelper.current());
            slicesAsTierLists.add(sliceTiers);
        }

        // Get a random selection of tiles to satisfy our required counts
        Collections.shuffle(availableSystems, RandomHelper.current());
        List<MiltyDraftTile> alphaTiles =
                ListHelper.removeByPredicate(availableSystems, MiltyDraftTile::isHasAlphaWH, numAlphas);
        List<MiltyDraftTile> betaTiles =
                ListHelper.removeByPredicate(availableSystems, MiltyDraftTile::isHasBetaWH, numBetas);
        List<MiltyDraftTile> legendaryTiles =
                ListHelper.removeByPredicate(availableSystems, MiltyDraftTile::isLegendary, numLegendaries);

        // Prepare required tiles. Placing required tiles sequentially is important;
        // it results in distributing them across slices, the e.g. alphas will be
        // spread out. If 2+ required tiles land on one slice, they shouldn't be
        // from the same category.
        List<MiltyDraftTile> requiredTiles = new ArrayList<>();
        requiredTiles.addAll(alphaTiles);
        requiredTiles.addAll(betaTiles);
        requiredTiles.addAll(legendaryTiles);

        // Prepare filler tiles by removing unused 'required' tiles and organizing them into tiers for easy selection
        List<MiltyDraftTile> fillerTiles = new ArrayList<>(availableSystems);
        // Remove any leftover 'required' tile types
        fillerTiles.removeIf(t -> t.isHasAlphaWH() || t.isHasBetaWH() || t.isLegendary());
        Collections.shuffle(fillerTiles, RandomHelper.current());
        Map<TierList, List<MiltyDraftTile>> tieredFillerTiles = tierTiles(tileManager, fillerTiles);

        // Initialize slices
        List<MiltyDraftSlice> slices = new ArrayList<>();
        for (int i = 0; i < numPlayerSlices; ++i) {
            MiltyDraftSlice slice = new MiltyDraftSlice();
            slice.setTiles(new ArrayList<>());
            slices.add(slice);
        }

        // Breadth-first distribution across slices, so we can pick required tiles until
        // they're empty
        for (int i = 0; i < sliceSize; ++i) {
            for (int sliceIndex = 0; sliceIndex < numPlayerSlices; ++sliceIndex) {

                List<TierList> sliceTiers = slicesAsTierLists.get(sliceIndex);
                MiltyDraftTile tile = null;

                // If we have required tiles, they must be placed first.
                // We always place required tiles asasp because we want to ensure they
                // are distributed well across slices.
                if (!requiredTiles.isEmpty()) {
                    tile = requiredTiles.removeFirst();
                    TierList requiredTier = tileManager.getRelativeTier(tile);
                    // If this required tile can't be slotted into a similar tier, we fail
                    // Player slices should always adhere to the tierlist restriction on red tiles.
                    if (!popSimilarTier(sliceTiers, requiredTier, true)) {
                        return null;
                    }
                } else {
                    TierList tier = sliceTiers.removeFirst();
                    List<MiltyDraftTile> tierFillerTiles = tieredFillerTiles.get(tier);
                    if (tierFillerTiles != null && !tierFillerTiles.isEmpty()) {
                        tile = tierFillerTiles.removeFirst();
                    }

                    if (tile == null) {
                        // This indicates we ran out of required tiles, AND ran
                        // out of tiles of our desired tier. For blue tiles, we
                        // can try to pick a similar tier.
                        List<TierList> blueTiers = List.of(TierList.high, TierList.mid, TierList.low);
                        if (blueTiers.contains(tier)) {
                            for (TierList altTier : blueTiers) {
                                if (altTier == tier) continue;
                                List<MiltyDraftTile> altTierFillerTiles = tieredFillerTiles.get(altTier);
                                if (altTierFillerTiles != null && !altTierFillerTiles.isEmpty()) {
                                    tile = altTierFillerTiles.removeFirst();
                                    break;
                                }
                            }
                        }
                    }
                }

                // At this point, not having a tile to place is a fail
                if (tile == null) {
                    return null;
                }

                slices.get(sliceIndex).getTiles().add(tile);
            }
        }

        // Finish removing all of the selected tiles from available ones
        availableSystems.removeIf(
                tile -> slices.stream().anyMatch(slice -> slice.getTiles().contains(tile)));

        // Our success criteria is that we've placed all required tiles at this point.
        if (requiredTiles.isEmpty()) {
            int i = 0;
            Collections.shuffle(slices, RandomHelper.current());
            for (MiltyDraftSlice slice : slices) {
                slice.setName(String.valueOf((char) ('A' + i)));
                i++;
                Collections.shuffle(slice.getTiles(), RandomHelper.current());
            }

            return slices;
        }

        return null;
    }

    private boolean popSimilarTier(List<TierList> tiers, TierList desiredPopTier, boolean strict) {

        desiredPopTier = desiredPopTier == TierList.anomaly ? TierList.red : desiredPopTier;

        if (tiers.contains(desiredPopTier)) {
            tiers.remove(desiredPopTier);
            // high -> mid
        } else if (desiredPopTier == TierList.high && tiers.contains(TierList.mid)) {
            tiers.remove(TierList.mid);
            // mid -> high
        } else if (desiredPopTier == TierList.mid && tiers.contains(TierList.high)) {
            tiers.remove(TierList.high);
            // mid -> low
        } else if (desiredPopTier == TierList.mid && tiers.contains(TierList.low)) {
            tiers.remove(TierList.low);
            // low -> mid
        } else if (desiredPopTier == TierList.low && tiers.contains(TierList.mid)) {
            tiers.remove(TierList.mid);
            // low -> high
        } else if (desiredPopTier == TierList.low && tiers.contains(TierList.high)) {
            tiers.remove(TierList.high);
            // high -> low
        } else if (desiredPopTier == TierList.high && tiers.contains(TierList.low)) {
            tiers.remove(TierList.low);
        } else {
            // If we reach here, we'd be required to swap a blue for a red, which can
            // mess up tile counts. I keep seeing multiple matching wormholes in player
            // slices,
            // and letting this happen is the likely cause.
            if (strict) {
                return false;
            } else {
                // Just pop the first tier and be done with it
                // Drafts that use many available slices can fail
                // very often if we don't allow some specific rules
                // to be flexible.
                tiers.removeFirst();
            }
        }

        return true;
    }

    private Map<TierList, List<MiltyDraftTile>> tierTiles(DraftTileManager tileManager, List<MiltyDraftTile> tiles) {
        Map<TierList, List<MiltyDraftTile>> result = tileManager.getTilesByTier(tiles);

        // For our purposes, combine red and anomaly tiers
        result.get(TierList.red).addAll(result.get(TierList.anomaly));
        result.remove(TierList.anomaly);

        // Other tiers go in shuffled, then come out shuffled. But since
        // we append red and anomaly tiers together, we need to shuffle them now.
        List<MiltyDraftTile> redTiles = new ArrayList<>(result.get(TierList.red));
        Collections.shuffle(redTiles, RandomHelper.current());
        result.put(TierList.red, redTiles);

        return result;
    }

    /**
     * Get a random selection of tile tiers, balancing blue and red tiles.
     * The ratio of blue to red is roughly 2:1,
     * but leans red when a clean distribution isn't available.
     *
     * @param count
     * @return
     */
    private List<TierList> getRandomTierPicks(int count) {
        List<TierList> blueTiers = List.of(TierList.high, TierList.mid, TierList.low);
        List<TierList> tierPicks = new ArrayList<>();
        while (tierPicks.size() < count) {
            tierPicks.add(ListHelper.randomPick(blueTiers));
            if (tierPicks.size() < count) tierPicks.add(TierList.red);
            if (tierPicks.size() < count) tierPicks.add(ListHelper.randomPick(blueTiers));
        }
        return tierPicks;
    }

    private record PlacedTile(MapTemplateTile mapTile, MiltyDraftTile draftTile) {}

    /**
     * Distribute tiles to locations, trying to maximize the distance between all of
     * them.
     * Simply places them randomly amongst the available locations, then checks if
     * this placement
     * is better than the current best. Runs a fixed number of iterations...choose
     * iterations
     * to feel random but still often do a good job at spreading things out.
     *
     * @param availableLocations Candidate locations; will have chosen locations
     *                           removed.
     * @param availableSystems   Candidate systems; will have chosen systems
     *                           removed.
     * @param numPicks           Number of systems to place in available locations
     * @param distanceTool       Tool to measure distance between positions
     * @param iterations         Number of random placements to try; defaults to 20
     *                           if null.
     * @return
     */
    private List<PlacedTile> distributeByDistance(
            List<MapTemplateTile> availableLocations,
            List<MiltyDraftTile> availableSystems,
            int numPicks,
            DistanceTool distanceTool,
            Integer iterations) {
        if (numPicks == 0) return List.of();
        if (iterations == null) iterations = 20;

        if (numPicks > availableLocations.size()) {
            throw new IllegalStateException(
                    "Trying to build a Nucleus without enough locations; setup should prevent this!");
        }
        if (numPicks > availableSystems.size()) {
            throw new IllegalStateException(
                    "Trying to build a Nucleus without enough systems; setup should prevent this!");
        }

        List<PlacedTile> chosen = new ArrayList<>();
        Integer bestDistance = null;

        for (int iteration = 0; iteration < iterations; iteration++) {
            List<PlacedTile> candidate = new ArrayList<>();
            List<MapTemplateTile> locations = new LinkedList<>(availableLocations);
            List<MiltyDraftTile> systems = new LinkedList<>(availableSystems);
            Collections.shuffle(locations, RandomHelper.current());
            Collections.shuffle(systems, RandomHelper.current());

            for (int i = 0; i < numPicks; i++) {
                MapTemplateTile location = locations.removeLast();
                candidate.add(new PlacedTile(location, systems.removeLast()));
            }

            Integer minDistance = null;
            for (int i = 0; i < candidate.size(); i++) {
                PlacedTile pt1 = candidate.get(i);
                for (int j = i + 1; j < candidate.size(); j++) {
                    PlacedTile pt2 = candidate.get(j);
                    Integer distance = distanceTool.getNattyDistance(pt1.mapTile.getPos(), pt2.mapTile.getPos());
                    if (distance == null) continue; // sanity check
                    if (minDistance == null || distance < minDistance) {
                        minDistance = distance;
                    }
                }
            }
            if (bestDistance == null || (minDistance != null && minDistance > bestDistance)) {
                bestDistance = minDistance;
                chosen = candidate;
            }
        }

        for (PlacedTile pt : chosen) {
            availableLocations.remove(pt.mapTile);
            availableSystems.remove(pt.draftTile);
        }

        return chosen;
    }
}
