package ti4.website.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Data;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;
import ti4.service.info.ListPlayerInfoService;
import ti4.service.objectives.CustomObjective;

@Data
public class WebScoreBreakdown {
    private List<ScoreBreakdownEntry> entries;

    @Data
    public static class ScoreBreakdownEntry {
        private EntryType type;
        private String objectiveKey; // For objectives: the ID (e.g., "po1_expand", "secret_diversify")
        private String agendaKey; // For agendas: the agenda ID
        private String description; // Free text description
        private EntryState state;
        private boolean losable;
        private Integer currentProgress; // Optional - for trackable objectives/relics
        private Integer totalProgress; // Optional - threshold to score
        private Integer pointValue; // How many VP this entry is worth

        // Special properties
        private Boolean tombInPlay; // Only for CROWN type - null for others
        private Boolean
                canDrawSecret; // Only for IMPERIAL type - indicates if the player can draw a secret instead of scoring
        private List<ScoringOpportunity> scoringOpportunities;
        private String supportColor;
    }

    public enum ScoringOpportunity {
        STATUS_PHASE("status phase"),
        IMPERIAL("imperial"),
        WINNU_HERO("winnu hero");

        private final String englishLabel;

        ScoringOpportunity(String englishLabel) {
            this.englishLabel = englishLabel;
        }

        private static String describe(List<ScoringOpportunity> opportunities) {
            return opportunities.stream()
                    .map(opportunity -> opportunity.englishLabel)
                    .collect(Collectors.joining(" or "));
        }
    }

    public enum EntryType {
        PO_1, // Stage 1 public objective (1 VP)
        PO_2, // Stage 2 public objective (2 VP)
        SECRET, // Secret objective (1 VP)
        CUSTODIAN, // Custodians token from Mecatol Rex
        IMPERIAL, // Imperial strategy card scoring
        CROWN, // Crown of Emphidia relic
        LATVINIA, // Book of Latvinia (score with 4 tech types)
        SFTT, // Support for the Throne (agenda)
        SHARD, // Shard of the Throne (relic, 1 VP when held)
        STYX, // Styx token (homebrew, 1 VP)
        AGENDA // Other agenda-based points
    }

    public enum EntryState {
        SCORED, // Already scored/active
        QUALIFIES, // Meets requirements but not yet scored
        POTENTIAL, // Could achieve in future
        UNSCORED // Drawn/held but cannot currently score
    }

    // Constants for magic values
    private static final int IMPERIAL_STRATEGY_CARD = 8;
    private static final String MECATOL_REX_PLANET = "mr";
    private static final int LATVINIA_TECH_TYPE_THRESHOLD = 4;

    // Relic ID constants
    private static final String RELIC_SHARD = "shard";
    private static final String RELIC_SHARD_ABSOL = "absol_shardofthethrone1";
    private static final String RELIC_CROWN = "emphidia";
    private static final String RELIC_CROWN_BALDRICK = "baldrick_crownofemphidia";
    private static final String RELIC_LATVINIA = "bookoflatvinia";
    private static final String RELIC_LATVINIA_BALDRICK = "baldrick_bookoflatvinia";
    private static final String RELIC_STYX = "styx";

    // Custom public objective names (used in game.getRevealedPublicObjectives())
    private static final String CUSTOM_PO_SUPPORT_FOR_THRONE = "support_for_the_throne";
    private static final String CUSTOM_PO_STYX = "A Song Like Marrow";

    // Hardcoded metadata for losable agendas
    private static final List<String> LOSABLE_AGENDA_PREFIXES = List.of("political censure");

    // Known relic and special keys to skip when processing customPublicVP
    private static final Set<String> KNOWN_RELIC_AND_SPECIAL_KEYS = Set.of(
            RELIC_SHARD,
            RELIC_SHARD_ABSOL,
            RELIC_CROWN,
            RELIC_CROWN_BALDRICK,
            RELIC_LATVINIA,
            RELIC_LATVINIA_BALDRICK,
            RELIC_STYX,
            CUSTOM_PO_STYX,
            CUSTOM_PO_SUPPORT_FOR_THRONE);

    public static WebScoreBreakdown fromPlayer(Player player, Game game, WebObjectives webObjectives) {
        if (player == null || game == null) {
            WebScoreBreakdown breakdown = new WebScoreBreakdown();
            breakdown.entries = new ArrayList<>();
            return breakdown;
        }

        WebScoreBreakdown breakdown = new WebScoreBreakdown();
        breakdown.entries = new ArrayList<>();

        addScoredEntries(player, game, breakdown.entries);
        addQualifiesAndPotentialEntries(player, game, webObjectives, breakdown.entries);
        addUnscoredEntries(player, game, breakdown.entries);

        return breakdown;
    }

    private static void addScoredEntries(Player player, Game game, List<ScoreBreakdownEntry> entries) {
        if (player == null || game == null || entries == null) {
            return;
        }

        // Collect scored entries first, then add them in the correct order
        List<ScoreBreakdownEntry> po1Entries = new ArrayList<>();
        List<ScoreBreakdownEntry> po2Entries = new ArrayList<>();
        List<ScoreBreakdownEntry> secretEntries = new ArrayList<>();
        List<ScoreBreakdownEntry> custodianEntries = new ArrayList<>();
        List<ScoreBreakdownEntry> imperialEntries = new ArrayList<>();
        List<ScoreBreakdownEntry> relicEntries = new ArrayList<>();
        List<ScoreBreakdownEntry> agendaEntries = new ArrayList<>();

        // Process scored public objectives (PO1, PO2, Custodian, Imperial)
        Map<String, List<String>> scoredPublics = game.getScoredPublicObjectives();
        if (scoredPublics != null) {
            for (Map.Entry<String, List<String>> poEntry : scoredPublics.entrySet()) {
                String poKey = poEntry.getKey();
                List<String> scoringPlayers = poEntry.getValue();

                if (scoringPlayers == null || !scoringPlayers.contains(player.getUserID())) {
                    continue;
                }

                // Handle custodians - can be multi-scored (check BEFORE the Mapper check)
                if (CustomObjective.CUSTODIANS.matches(poKey)) {
                    addMultiScoredEntries(player, scoringPlayers, EntryType.CUSTODIAN, game, custodianEntries);
                    continue;
                }

                // Handle imperial - can be multi-scored (check BEFORE the Mapper check)
                if (CustomObjective.IMPERIAL_RIDER.matches(poKey)) {
                    addMultiScoredEntries(player, scoringPlayers, EntryType.IMPERIAL, game, imperialEntries);
                    continue;
                }

                // Try to get as a real public objective
                PublicObjectiveModel po = Mapper.getPublicObjective(poKey);
                if (po == null) continue; // Not a real PO, skip it

                // Determine type based on stage
                Optional<EntryType> typeOpt = getPublicObjectiveType(poKey);
                if (typeOpt.isEmpty()) continue;
                EntryType type = typeOpt.get();

                ScoreBreakdownEntry entry =
                        createEntry(type, poKey, null, EntryState.SCORED, false, po.getPoints(), null, null);
                entry.setDescription(buildDescription(type, EntryState.SCORED, poKey, null, player, game));

                if (type == EntryType.PO_1) {
                    po1Entries.add(entry);
                } else {
                    po2Entries.add(entry);
                }
            }
        }

        // Scored Secrets
        Map<String, Integer> secretsScored = player.getSecretsScored();
        if (secretsScored != null) {
            for (String secretKey : secretsScored.keySet()) {
                ScoreBreakdownEntry entry =
                        createEntry(EntryType.SECRET, secretKey, null, EntryState.SCORED, false, 1, null, null);
                entry.setDescription(
                        buildDescription(EntryType.SECRET, EntryState.SCORED, secretKey, null, player, game));
                secretEntries.add(entry);
            }
        }

        // SFTT (Support for the Throne) - losable
        // Count each SFTT card in play area (excluding player's own)
        List<ScoreBreakdownEntry> sfttEntries = new ArrayList<>();
        List<String> promissoryNotesInPlayArea = player.getPromissoryNotesInPlayArea();
        if (promissoryNotesInPlayArea != null) {
            for (String pnId : promissoryNotesInPlayArea) {
                // SFTT promissory notes end with "_sftt" (e.g., "blue_sftt", "red_sftt")
                if (player.givesSupportForTheThroneVictoryPoint(pnId)) {
                    // Check if this is not the player's own SFTT
                    String pnColor = pnId.substring(0, pnId.length() - 5); // Remove "_sftt"
                    if (pnColor.endsWith("_br")) {
                        pnColor = pnColor.substring(0, pnColor.length() - 3);
                    }
                    if (!pnColor.equals(player.getColor())) {
                        ScoreBreakdownEntry entry =
                                createEntry(EntryType.SFTT, null, null, EntryState.SCORED, true, 1, null, null);
                        entry.setDescription("Support for the Throne (" + pnColor + ")");
                        entry.setSupportColor(pnColor);
                        sfttEntries.add(entry);
                    }
                }
            }
        }

        // Shard of the Throne - losable
        if (hasShardOfTheThrone(player)) {
            ScoreBreakdownEntry entry =
                    createEntry(EntryType.SHARD, null, null, EntryState.SCORED, true, 1, null, null);
            entry.setDescription(buildDescription(EntryType.SHARD, EntryState.SCORED, null, null, player, game));
            relicEntries.add(entry);
        }

        // Styx token - losable (homebrew)
        // Check if player has scored "A Song Like Marrow"
        if (hasStyx(player, game)) {
            ScoreBreakdownEntry entry = createEntry(EntryType.STYX, null, null, EntryState.SCORED, true, 1, null, null);
            entry.setDescription(buildDescription(EntryType.STYX, EntryState.SCORED, null, null, player, game));
            relicEntries.add(entry);
        }

        // Agenda points (from customPublicVP)
        // Note: customPublicVP defines the point value, but we need to check scoredPublicObjectives
        // to see which players actually have it scored
        Map<String, Integer> customVP = game.getCustomPublicVP();
        if (customVP != null && scoredPublics != null) {
            for (Map.Entry<String, Integer> vpEntry : customVP.entrySet()) {
                String key = vpEntry.getKey();
                Integer vp = vpEntry.getValue();

                // Skip custodian/imperial/relics which we already handled as specific types
                // Note: Shard can appear as both relic ID and custom PO name in the map
                if (KNOWN_RELIC_AND_SPECIAL_KEYS.contains(key) || isHandledCustomObjective(key)) {
                    continue;
                }

                // Skip Firmament/Obsidian "(Plotted)" secrets - these are 0 VP plot card triggers, not real scores
                if (key.startsWith("(Plotted)")) {
                    continue;
                }

                // Check if this player actually scored this custom objective
                List<String> scoringPlayers = scoredPublics.get(key);
                if (scoringPlayers == null || !scoringPlayers.contains(player.getUserID())) {
                    continue; // This player doesn't have this custom objective scored
                }

                // Check if this is a multi-scored custom objective
                int count = Collections.frequency(scoringPlayers, player.getUserID());
                String englishName = CustomObjective.englishName(key);
                boolean losable = isAgendaLosable(englishName);

                for (int i = 0; i < count; i++) {
                    ScoreBreakdownEntry entry = createEntry(
                            EntryType.AGENDA, null, englishName, EntryState.SCORED, losable, vp, null, null);
                    entry.setDescription(englishName);
                    agendaEntries.add(entry);
                }
            }
        }

        // Add entries in the correct order: PO1 → PO2 → Secrets → SFTT → Custodians → Imperial → Relics → Agendas
        entries.addAll(po1Entries);
        entries.addAll(po2Entries);
        entries.addAll(secretEntries);
        entries.addAll(sfttEntries);
        entries.addAll(custodianEntries);
        entries.addAll(imperialEntries);
        entries.addAll(relicEntries);
        entries.addAll(agendaEntries);
    }

    private static int computeProgress(String objectiveKey, Game game, Player player) {
        try {
            return ListPlayerInfoService.getPlayerProgressOnObjective(objectiveKey, game, player);
        } catch (Exception e) {
            // If we can't calculate progress (e.g., due to invalid tech data), default to 0
            return 0;
        }
    }

    private static void addQualifiesAndPotentialEntries(
            Player player, Game game, WebObjectives webObjectives, List<ScoreBreakdownEntry> entries) {
        if (player == null || game == null || entries == null) {
            return;
        }

        // This method handles all QUALIFIES and POTENTIAL entries
        // The state is determined by whether the player meets the requirements

        // Determine max total public objectives based on scoring opportunities
        int maxPublicObjectives = 1; // Base: 1 scoring opportunity (status phase)

        // Check for Imperial holder + untapped
        if (hasImperialUntapped(player)) {
            maxPublicObjectives++;
        }

        // Check for Winnu hero unlocked and unused
        if (hasWinnuHeroAvailable(player)) {
            maxPublicObjectives++;
        }

        // Build list of all candidate public objectives with their state
        List<PublicObjectiveCandidate> candidates = new ArrayList<>();
        Map<String, Integer> revealedPublics = game.getRevealedPublicObjectives();
        if (revealedPublics != null) {
            for (String poKey : revealedPublics.keySet()) {
                // Skip if already scored
                if (hasPlayerScoredObjective(player, poKey, game)) {
                    continue;
                }

                // Skip special objectives
                if (CustomObjective.CUSTODIANS.matches(poKey) || CustomObjective.IMPERIAL_RIDER.matches(poKey)) {
                    continue;
                }

                PublicObjectiveModel po = Mapper.getPublicObjective(poKey);
                if (po == null) continue;

                // Determine type
                Optional<EntryType> typeOpt = getPublicObjectiveType(poKey);
                if (typeOpt.isEmpty()) continue;
                EntryType type = typeOpt.get();

                // Get progress and threshold
                int progress = webObjectives
                        .findFactionProgress(poKey, player.getFaction())
                        .orElseGet(() -> computeProgress(poKey, game, player));
                int threshold = ListPlayerInfoService.getObjectiveThreshold(poKey, game);

                // Determine if QUALIFIES or POTENTIAL
                EntryState state = progress >= threshold ? EntryState.QUALIFIES : EntryState.POTENTIAL;

                // Get point value from the objective model
                int pointValue = po.getPoints();

                candidates.add(new PublicObjectiveCandidate(poKey, type, pointValue, state, progress, threshold));
            }
        }

        // Sort candidates by: 1) point value (desc), 2) state (QUALIFIES before POTENTIAL),
        // 3) For QUALIFIES: by absolute progress (desc) - prioritize fully complete objectives
        // 4) For POTENTIAL: by progress % (desc)
        candidates.sort(Comparator.comparingInt((PublicObjectiveCandidate c) -> c.pointValue)
                .reversed()
                .thenComparingInt(c -> c.state == EntryState.QUALIFIES ? 0 : 1)
                .thenComparing((PublicObjectiveCandidate c1, PublicObjectiveCandidate c2) -> {
                    // Within QUALIFIES group, prioritize by absolute progress (higher is better)
                    if (c1.state == EntryState.QUALIFIES && c2.state == EntryState.QUALIFIES) {
                        return Integer.compare(c2.progress, c1.progress); // Descending
                    }
                    // If one is QUALIFIES and one is POTENTIAL, QUALIFIES should already be first from previous
                    // comparison
                    // So this should only be called when both are same state
                    if (c1.state == EntryState.POTENTIAL && c2.state == EntryState.POTENTIAL) {
                        // Sort POTENTIAL by progress percentage (descending)
                        double pct1 = c1.threshold > 0 ? (double) c1.progress / c1.threshold : 0.0;
                        double pct2 = c2.threshold > 0 ? (double) c2.progress / c2.threshold : 0.0;
                        return Double.compare(pct2, pct1); // Descending
                    }
                    return 0; // Shouldn't happen, but keep them in current order
                }));

        // Add top N candidates to entries
        for (int i = 0; i < Math.min(maxPublicObjectives, candidates.size()); i++) {
            PublicObjectiveCandidate candidate = candidates.get(i);
            ScoreBreakdownEntry entry = createEntry(
                    candidate.type,
                    candidate.key,
                    null,
                    candidate.state,
                    false,
                    candidate.pointValue,
                    candidate.progress,
                    candidate.threshold);
            if (candidate.state == EntryState.POTENTIAL) {
                entry.setScoringOpportunities(getScoringOpportunities(player, game));
            }
            entry.setDescription(buildDescription(candidate.type, candidate.state, candidate.key, null, player, game));
            entries.add(entry);
        }

        // Imperial points - can score one from Imperial SC and one from Winnu Hero (ADDITIVE)
        // QUALIFIES if has Mecatol Rex, otherwise will be added as POTENTIAL in addPotentialEntries
        boolean hasMecatol = hasControlOfMecatol(player);
        EntryState imperialEntryState = hasMecatol ? EntryState.QUALIFIES : EntryState.POTENTIAL;

        // Imperial SC point - QUALIFIES if has Mecatol
        if (hasImperialUntapped(player)) {
            ScoreBreakdownEntry entry =
                    createEntry(EntryType.IMPERIAL, null, null, imperialEntryState, false, 1, null, null);

            // Check if the Imperial holder can also draw a secret (not at cap)
            boolean canDrawSecret = canImperialHolderDrawSecret(player, game);
            entry.setCanDrawSecret(canDrawSecret);

            // Update description based on whether they can draw a secret
            if (canDrawSecret) {
                entry.setDescription("Imperial Point (or draw secret)");
            } else {
                entry.setDescription("Imperial Point");
            }
            entries.add(entry);
        }

        // Winnu Hero point - QUALIFIES if has Mecatol
        if (hasWinnuHeroAvailable(player)) {
            ScoreBreakdownEntry entry =
                    createEntry(EntryType.IMPERIAL, null, null, imperialEntryState, false, 1, null, null);
            entry.setDescription("Imperial Point (Winnu Hero)");
            entry.setScoringOpportunities(List.of(ScoringOpportunity.WINNU_HERO));
            entries.add(entry);
        }

        // Drawn secrets - always POTENTIAL (never qualifies since secrets are drawn randomly)
        Map<String, Integer> secrets = player.getSecrets();
        if (secrets != null) {
            for (String secretKey : secrets.keySet()) {
                // Don't leak secret info - set objectiveKey to null for POTENTIAL secrets
                ScoreBreakdownEntry entry =
                        createEntry(EntryType.SECRET, null, null, EntryState.POTENTIAL, false, 1, null, null);
                entry.setDescription(
                        buildDescription(EntryType.SECRET, EntryState.POTENTIAL, null, null, player, game));
                entries.add(entry);
            }
        }

        // Crown of Emphidia - state depends on tomb status
        if (hasCrownOfEmphidia(player)) {
            boolean tombInPlay = isTombInPlay(game);
            boolean controlsTomb = controlsTombOfEmphidia(player, game);

            // QUALIFIES if tomb in play and player controls it
            // POTENTIAL if tomb in play but player doesn't control it
            // Will be UNSCORED if tomb not in play (handled in addUnscoredEntries)
            if (tombInPlay) {
                EntryState crownState = controlsTomb ? EntryState.QUALIFIES : EntryState.POTENTIAL;

                ScoreBreakdownEntry entry = createEntry(EntryType.CROWN, null, null, crownState, false, 1, null, null);
                entry.setTombInPlay(true);
                entry.setDescription(buildDescription(EntryType.CROWN, crownState, null, null, player, game));
                entries.add(entry);
            }
        }

        // Latvinia - state depends on tech skips from controlled planets
        if (hasBookOfLatvinia(player)) {
            int techSkips = countUniqueTechSkips(player, game);
            EntryState latvniaState =
                    (techSkips >= LATVINIA_TECH_TYPE_THRESHOLD) ? EntryState.QUALIFIES : EntryState.POTENTIAL;

            ScoreBreakdownEntry entry = createEntry(
                    EntryType.LATVINIA, null, null, latvniaState, false, 1, techSkips, LATVINIA_TECH_TYPE_THRESHOLD);
            entry.setDescription(buildDescription(EntryType.LATVINIA, latvniaState, null, null, player, game));
            entries.add(entry);
        }
    }

    private static void addUnscoredEntries(Player player, Game game, List<ScoreBreakdownEntry> entries) {
        if (player == null || game == null || entries == null) {
            return;
        }

        // If can legally draw another secret this round
        if (canDrawAnotherSecret(player, game)) {
            ScoreBreakdownEntry entry =
                    createEntry(EntryType.SECRET, null, null, EntryState.UNSCORED, false, 1, null, null);
            entry.setDescription("Can draw 1 more secret this round");
            entries.add(entry);
        }

        // Crown if held but tomb NOT in play and not already added
        if (hasCrownOfEmphidia(player) && !alreadyHasEntry(entries, EntryType.CROWN)) {
            boolean tombInPlay = isTombInPlay(game);

            // Only add as UNSCORED if tomb not in play
            if (!tombInPlay) {
                ScoreBreakdownEntry entry =
                        createEntry(EntryType.CROWN, null, null, EntryState.UNSCORED, false, 1, null, null);
                entry.setTombInPlay(false);
                entry.setDescription("Tomb of Emphidia not in play");
                entries.add(entry);
            }
        }
    }

    // Helper methods

    private static ScoreBreakdownEntry createEntry(
            EntryType type,
            String objectiveKey,
            String agendaKey,
            EntryState state,
            boolean losable,
            int pointValue,
            Integer currentProgress,
            Integer totalProgress) {

        ScoreBreakdownEntry entry = new ScoreBreakdownEntry();
        entry.setType(type);
        entry.setObjectiveKey(objectiveKey);
        entry.setAgendaKey(agendaKey);
        entry.setState(state);
        entry.setLosable(losable);
        entry.setPointValue(pointValue);
        entry.setCurrentProgress(currentProgress);
        entry.setTotalProgress(totalProgress);
        entry.setDescription(""); // Set later based on context

        return entry;
    }

    private static String buildDescription(
            EntryType type, EntryState state, String objectiveKey, String agendaKey, Player player, Game game) {
        // For SCORED entries - just show the name
        if (state == EntryState.SCORED) {
            return switch (type) {
                case PO_1, PO_2 -> {
                    PublicObjectiveModel po = Mapper.getPublicObjective(objectiveKey);
                    yield po != null ? po.getName() : objectiveKey;
                }
                case SECRET ->
                    Mapper.getSecretObjective(objectiveKey) != null
                            ? Mapper.getSecretObjective(objectiveKey).getName()
                            : objectiveKey;
                case CUSTODIAN -> "Custodians Point";
                case IMPERIAL -> "Imperial Point";
                case CROWN -> "Crown of Emphidia";
                case LATVINIA -> "Book of Latvinia";
                case SFTT -> "Support for the Throne";
                case SHARD -> "Shard of the Throne";
                case STYX -> "A Song Like Marrow";
                case AGENDA -> agendaKey != null ? agendaKey : "Agenda Point";
            };
        }

        // For POTENTIAL PO entries - show when they can be scored
        if (state == EntryState.POTENTIAL && (type == EntryType.PO_1 || type == EntryType.PO_2)) {
            PublicObjectiveModel po = Mapper.getPublicObjective(objectiveKey);
            String baseName = po != null ? po.getName() : objectiveKey;

            return baseName + " (" + ScoringOpportunity.describe(getScoringOpportunities(player, game)) + ")";
        }

        // For other POTENTIAL/QUALIFIES entries - just show the name
        if (state == EntryState.POTENTIAL || state == EntryState.QUALIFIES) {
            return switch (type) {
                case SECRET ->
                    // Secrets should never leak the name unless SCORED
                    // POTENTIAL and QUALIFIES both hide the secret
                    "Drawn Secret";
                case CUSTODIAN ->
                    "Custodians (" + ScoringOpportunity.describe(getScoringOpportunities(player, game)) + ")";
                case CROWN -> "Crown of Emphidia";
                case LATVINIA -> "Book of Latvinia";
                case PO_1, PO_2 -> {
                    PublicObjectiveModel po = Mapper.getPublicObjective(objectiveKey);
                    yield po != null ? po.getName() : objectiveKey;
                }
                default -> "";
            };
        }

        // UNSCORED state - description set elsewhere
        return "";
    }

    private static boolean isHandledCustomObjective(String key) {
        return CustomObjective.CUSTODIANS.matches(key)
                || CustomObjective.IMPERIAL_RIDER.matches(key)
                || CustomObjective.SHARD_OF_THE_THRONE.matches(key);
    }

    private static boolean isAgendaLosable(String agendaKey) {
        String normalized = agendaKey.toLowerCase().replace('_', ' ');
        return LOSABLE_AGENDA_PREFIXES.stream().anyMatch(normalized::startsWith);
    }

    private static boolean hasPlayerScoredObjective(Player player, String objectiveKey, Game game) {
        Map<String, List<String>> scoredPublics = game.getScoredPublicObjectives();
        if (scoredPublics == null) return false;

        List<String> scoringPlayers = scoredPublics.get(objectiveKey);
        return scoringPlayers != null && scoringPlayers.contains(player.getUserID());
    }

    private static int countPlayerScoresForObjective(Player player, String objectiveKey, Game game) {
        Map<String, List<String>> scoredPublics = game.getScoredPublicObjectives();
        if (scoredPublics == null) return 0;

        List<String> scoringPlayers = scoredPublics.get(objectiveKey);
        if (scoringPlayers == null) return 0;

        return Collections.frequency(scoringPlayers, player.getUserID());
    }

    private static boolean isTombInPlay(Game game) {
        if (game == null || game.getTileMap() == null) return false;

        return game.getTileMap().values().stream()
                .filter(Objects::nonNull)
                .flatMap(tile -> tile.getUnitHolders().values().stream())
                .filter(Objects::nonNull)
                .anyMatch(uh -> uh.getTokenList().contains("attachment_tombofemphidia.png"));
    }

    private static boolean controlsTombOfEmphidia(Player player, Game game) {
        if (player == null || game == null || game.getTileMap() == null) return false;

        return game.getTileMap().values().stream()
                .filter(Objects::nonNull)
                .flatMap(tile -> tile.getUnitHolders().values().stream())
                .filter(Objects::nonNull)
                .filter(uh -> uh.getTokenList().contains("attachment_tombofemphidia.png"))
                .filter(uh -> uh instanceof Planet)
                .map(uh -> (Planet) uh)
                .anyMatch(planet -> player.getPlanets().contains(planet.getName()));
    }

    private static int countUniqueTechSkips(Player player, Game game) {
        if (player == null || game == null) return 0;

        Set<String> skips = new HashSet<>();
        for (String planetName : player.getPlanetsAllianceMode()) {
            Planet planet = game.getUnitHolderFromPlanet(planetName);
            if (planet != null) {
                skips.addAll(planet.getTechSpecialities());
            }
        }
        return skips.size();
    }

    private static boolean hasImperialUntapped(Player player) {
        if (player == null) return false;
        return player.getSCs().contains(IMPERIAL_STRATEGY_CARD)
                && !player.getExhaustedSCs().contains(IMPERIAL_STRATEGY_CARD);
    }

    private static boolean hasWinnuHeroAvailable(Player player) {
        if (player == null) return false;

        Optional<Leader> heroOpt = player.getLeader("winnuhero");
        if (heroOpt.isEmpty()) return false;

        Leader hero = heroOpt.get();
        return hero.isActive() && !hero.isExhausted();
    }

    private static boolean hasControlOfMecatol(Player player) {
        if (player == null) return false;
        return player.getPlanets().contains(MECATOL_REX_PLANET);
    }

    private static boolean canImperialHolderDrawSecret(Player player, Game game) {
        if (player == null || game == null) return false;

        // Check if player is the Imperial holder
        if (!player.getSCs().contains(IMPERIAL_STRATEGY_CARD)) {
            return false;
        }

        // Check secret limit
        int maxSecrets = player.getMaxSOCount();
        int currentSecrets = player.getSecretsCountedTowardLimit();

        // Can draw a secret if not at cap
        return currentSecrets < maxSecrets;
    }

    private static boolean canDrawAnotherSecret(Player player, Game game) {
        if (player == null || game == null) return false;

        // Check secret limit
        int maxSecrets = player.getMaxSOCount();
        int currentSecrets = player.getSecretsCountedTowardLimit();
        if (currentSecrets >= maxSecrets) {
            return false;
        }

        // Find who has Imperial (if anyone picked it)
        Player imperialHolder = null;
        for (Player p : game.getRealPlayers()) {
            if (p.getSCs().contains(IMPERIAL_STRATEGY_CARD)) {
                imperialHolder = p;
                break;
            }
        }

        // If no one picked Imperial, can't draw secrets via Imperial
        if (imperialHolder == null) {
            return false;
        }

        // If Imperial has been played (exhausted), can't draw
        if (imperialHolder.getExhaustedSCs().contains(IMPERIAL_STRATEGY_CARD)) {
            return false;
        }

        // If this player is the Imperial holder, they can't draw a secret via Imperial
        // because the primary is either score an Imperial point OR draw a secret (not both)
        boolean isImperialHolder = player.getSCs().contains(IMPERIAL_STRATEGY_CARD);
        if (isImperialHolder) {
            return false;
        }

        // Player must have a strategy token to follow Imperial

        return player.getStrategicCC() > 0;
    }

    private static boolean hasStyx(Player player, Game game) {
        if (player == null || game == null) return false;
        // Check if player has scored "A Song Like Marrow" (the custom PO for Styx)
        Map<String, List<String>> scoredPublics = game.getScoredPublicObjectives();
        if (scoredPublics != null) {
            List<String> scoringPlayers = scoredPublics.get(CUSTOM_PO_STYX);
            return scoringPlayers != null && scoringPlayers.contains(player.getUserID());
        }
        return false;
    }

    private static boolean alreadyHasEntry(List<ScoreBreakdownEntry> entries, EntryType type) {
        if (entries == null) return false;
        return entries.stream().anyMatch(e -> e.getType() == type);
    }

    private static boolean hasShardOfTheThrone(Player player) {
        if (player == null) return false;
        return player.hasRelic(RELIC_SHARD) || player.hasRelic(RELIC_SHARD_ABSOL);
    }

    private static boolean hasCrownOfEmphidia(Player player) {
        if (player == null) return false;
        return player.hasRelic(RELIC_CROWN) || player.hasRelic(RELIC_CROWN_BALDRICK);
    }

    private static boolean hasBookOfLatvinia(Player player) {
        if (player == null) return false;
        return player.hasRelic(RELIC_LATVINIA) || player.hasRelic(RELIC_LATVINIA_BALDRICK);
    }

    private static Optional<EntryType> getPublicObjectiveType(String poKey) {
        if (poKey == null) return Optional.empty();

        if (Mapper.getPublicObjectivesStage1().containsKey(poKey)) {
            return Optional.of(EntryType.PO_1);
        } else if (Mapper.getPublicObjectivesStage2().containsKey(poKey)) {
            return Optional.of(EntryType.PO_2);
        }
        return Optional.empty();
    }

    private static void addMultiScoredEntries(
            Player player,
            List<String> scoringPlayers,
            EntryType type,
            Game game,
            List<ScoreBreakdownEntry> targetList) {

        int count = Collections.frequency(scoringPlayers, player.getUserID());
        for (int i = 0; i < count; i++) {
            ScoreBreakdownEntry entry = createEntry(type, null, null, EntryState.SCORED, false, 1, null, null);
            entry.setDescription(buildDescription(type, EntryState.SCORED, null, null, player, game));
            targetList.add(entry);
        }
    }

    private static List<ScoringOpportunity> getScoringOpportunities(Player player, Game game) {
        List<ScoringOpportunity> opportunities = new ArrayList<>();
        opportunities.add(ScoringOpportunity.STATUS_PHASE);

        if (hasImperialUntapped(player)) {
            opportunities.add(ScoringOpportunity.IMPERIAL);
        }

        if (hasWinnuHeroAvailable(player)) {
            opportunities.add(ScoringOpportunity.WINNU_HERO);
        }

        return opportunities;
    }

    // Helper class for public objective candidates with state information
    private record PublicObjectiveCandidate(
            String key, EntryType type, int pointValue, EntryState state, int progress, int threshold) {}
}
