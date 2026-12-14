package ti4.discord.interactions.commands.statistics;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.jetbrains.annotations.NotNull;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.helper.GameHelper;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.service.map.FractureService;
import ti4.spring.service.statistics.matchmaking.MatchmakingRatingEventService;
import ti4.spring.service.statistics.matchmaking.SkillTier;

@UtilityClass
public class GameStatisticsFilterer {

    public static final String PLAYER_COUNT_FILTER = "player_count";
    public static final String MIN_PLAYER_COUNT_FILTER = "min_player_count";
    static final String VICTORY_POINT_GOAL_FILTER = "victory_point_goal";
    public static final String GAME_TYPES_FILTER = "game_type";
    public static final String FOG_FILTER = "is_fog";
    static final String HOMEBREW_FILTER = "has_homebrew";
    public static final String HAS_WINNER_FILTER = "has_winner";
    public static final String WINNING_FACTION_FILTER = "winning_faction";
    public static final String EXCLUDED_GAME_TYPES_FILTER = "exclude_game_types";
    private static final String HAS_GALACTIC_EVENT_FILTER = "has_galactic_event";
    private static final String HAS_SCENARIO_FILTER = "has_scenario";
    public static final String FRACTURE_IN_PLAY_FILTER = "fracture_in_play";
    private static final String STARTED_AFTER_FILTER = "started_after";
    private static final String SKILL_TIER_FILTER = "skill_tier";

    private static final int MINIMUM_ROUND = 3;
    private static final DateTimeFormatter STARTED_AFTER_FILTER_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT);

    public static List<OptionData> gameStatsFilters() {
        List<OptionData> filters = new ArrayList<>();
        filters.add(new OptionData(OptionType.INTEGER, PLAYER_COUNT_FILTER, "Player count e.g. 3-8"));
        filters.add(new OptionData(OptionType.INTEGER, MIN_PLAYER_COUNT_FILTER, "Minimum player count, e.g. 3-8"));
        filters.add(new OptionData(OptionType.INTEGER, VICTORY_POINT_GOAL_FILTER, "Victory point goal, e.g. 10-14"));
        filters.add(new OptionData(
                        OptionType.STRING,
                        GAME_TYPES_FILTER,
                        "Game type, comma separated, e.g. pok, absol, ds, tigl, action_deck_2")
                .setAutoComplete(true));
        filters.add(new OptionData(
                        OptionType.STRING,
                        EXCLUDED_GAME_TYPES_FILTER,
                        "Excluded game types, comma separated, e.g. pok, absol, ds, tigl, action_deck_2")
                .setAutoComplete(true));
        filters.add(new OptionData(OptionType.BOOLEAN, FOG_FILTER, "Is it a fog game?"));
        filters.add(new OptionData(OptionType.BOOLEAN, HOMEBREW_FILTER, "Does it have homebrew?"));
        filters.add(new OptionData(OptionType.BOOLEAN, HAS_WINNER_FILTER, "Does it have a winner?"));
        filters.add(new OptionData(OptionType.STRING, WINNING_FACTION_FILTER, "Did said faction win?")
                .setAutoComplete(true));
        filters.add(new OptionData(OptionType.BOOLEAN, HAS_GALACTIC_EVENT_FILTER, "Does it have a Galactic Event?"));
        filters.add(new OptionData(OptionType.BOOLEAN, HAS_SCENARIO_FILTER, "Does it have a Scenario? e.g. Ordinian"));
        filters.add(new OptionData(OptionType.BOOLEAN, FRACTURE_IN_PLAY_FILTER, "Is The Fracture in play?"));
        filters.add(new OptionData(
                OptionType.STRING, STARTED_AFTER_FILTER, "Filter games by if they started after a date (YYYY-MM-DD)"));
        filters.add(skillTierFilterOption());
        return filters;
    }

    public static List<OptionData> gameStatsFiltersExcept(String... omittedFilters) {
        Set<String> omitted = Set.of(omittedFilters);
        return gameStatsFilters().stream()
                .filter(filter -> !omitted.contains(filter.getName()))
                .toList();
    }

    private static OptionData skillTierFilterOption() {
        OptionData skillTierOption = new OptionData(
                OptionType.STRING, SKILL_TIER_FILTER, "Skill of the game, by average player matchmaking rating");
        for (SkillTier skillTier : SkillTier.values()) {
            skillTierOption.addChoice(skillTier.getDisplayName() + " (" + skillTier.getLabel() + ")", skillTier.name());
        }
        skillTierOption.addChoice(
                "Exclude " + SkillTier.LOWER.getDisplayName() + " (" + SkillTier.LOWER.getLabel() + ")",
                SkillTier.EXCLUSION_PREFIX + SkillTier.LOWER.name());
        return skillTierOption;
    }

    public static Predicate<Game> getGamesFilterForWonGame(SlashCommandInteractionEvent event) {
        return getGamesFilter(event, true);
    }

    // 6-player, 10-victory-point, non-homebrew, non-Galactic-Event, non-Scenario games with
    // winners. Homebrew covers fog, and scenario covers Alliance.
    public static Predicate<Game> getStandardCompetitiveGamesFilter() {
        return getStandardCompetitiveGamesFilter(6, 6, Set.of(10));
    }

    public static Predicate<Game> getCompetitiveExportGamesFilter() {
        return getStandardCompetitiveGamesFilter(3, 8, Set.of(10, 12, 14))
                .and(Game::isThundersEdge)
                .and(Game::isProphecyOfKings)
                .and(game -> !game.isTwilightsFallMode());
    }

    private static Predicate<Game> getStandardCompetitiveGamesFilter(
            int minPlayerCount, int maxPlayerCount, Set<Integer> victoryPointGoals) {
        Predicate<Game> playerCountPredicate = game -> {
            int playerCount = game.getRealAndEliminatedPlayers().size();
            return playerCount >= minPlayerCount && playerCount <= maxPlayerCount;
        };
        return playerCountPredicate
                .and(game -> victoryPointGoals.contains(game.getVp()))
                .and(game -> filterOnFogType(Boolean.FALSE, game))
                .and(game -> filterOnGalacticEvent(Boolean.FALSE, game))
                .and(game -> filterOnScenario(Boolean.FALSE, game))
                .and(game -> filterOnHasWinner(Boolean.TRUE, game))
                .and(game -> filterOnHomebrew(Boolean.FALSE, game))
                .and(GameStatisticsFilterer::filterAbortedGames)
                .and(GameStatisticsFilterer::filterEarlyRounds);
    }

    public static Predicate<Game> getGamesFilter(SlashCommandInteractionEvent event) {
        return getGamesFilter(event, null);
    }

    private static Predicate<Game> getGamesFilter(SlashCommandInteractionEvent event, Boolean defaultHasWinner) {
        Integer playerCountFilter = event.getOption(PLAYER_COUNT_FILTER, null, OptionMapping::getAsInt);
        Integer minPlayerCountFilter = event.getOption(MIN_PLAYER_COUNT_FILTER, null, OptionMapping::getAsInt);
        Integer victoryPointGoalFilter = event.getOption(VICTORY_POINT_GOAL_FILTER, null, OptionMapping::getAsInt);
        Boolean homebrewFilter = event.getOption(HOMEBREW_FILTER, null, OptionMapping::getAsBoolean);
        Boolean hasWinnerFilter = event.getOption(HAS_WINNER_FILTER, defaultHasWinner, OptionMapping::getAsBoolean);
        String gameTypesFilter = event.getOption(GAME_TYPES_FILTER, null, OptionMapping::getAsString);
        String excludedGameTypesFilter = event.getOption(EXCLUDED_GAME_TYPES_FILTER, null, OptionMapping::getAsString);
        Boolean fogFilter = event.getOption(FOG_FILTER, null, OptionMapping::getAsBoolean);
        String factionFilter = event.getOption(Constants.FACTION, null, OptionMapping::getAsString);
        String winningFactionFilter = event.getOption(WINNING_FACTION_FILTER, null, OptionMapping::getAsString);
        Boolean galacticEventFilter = event.getOption(HAS_GALACTIC_EVENT_FILTER, null, OptionMapping::getAsBoolean);
        Boolean scenarioFilter = event.getOption(HAS_SCENARIO_FILTER, null, OptionMapping::getAsBoolean);
        Boolean fractureInPlayFilter = event.getOption(FRACTURE_IN_PLAY_FILTER, null, OptionMapping::getAsBoolean);
        String startedAfterFilter = event.getOption(STARTED_AFTER_FILTER, null, OptionMapping::getAsString);
        LocalDate startedAfterDate = parseStartedAfterDate(startedAfterFilter, event);
        SkillTier.Selection skillTierFilter =
                SkillTier.parseSelection(event.getOption(SKILL_TIER_FILTER, null, OptionMapping::getAsString));

        Predicate<Game> playerCountPredicate = game -> filterOnPlayerCount(playerCountFilter, game);
        return playerCountPredicate
                .and(game -> filterOnMinPlayerCount(minPlayerCountFilter, game))
                .and(game -> filterOnVictoryPointGoal(victoryPointGoalFilter, game))
                .and(game -> filterOnGameTypes(gameTypesFilter, game))
                .and(game -> filterOnExcludedGameTypes(excludedGameTypesFilter, game))
                .and(game -> filterOnFogType(fogFilter, game))
                .and(game -> filterOnFaction(factionFilter, game))
                .and(game -> filterOnHomebrew(homebrewFilter, game))
                .and(game -> filterOnHasWinner(hasWinnerFilter, game))
                .and(game -> filterOnWinningFaction(winningFactionFilter, game))
                .and(game -> filterOnGalacticEvent(galacticEventFilter, game))
                .and(game -> filterOnScenario(scenarioFilter, game))
                .and(game -> filterOnFractureInPlay(fractureInPlayFilter, game))
                .and(game -> filterOnStartedAfter(startedAfterDate, game))
                .and(skillTierPredicate(skillTierFilter))
                .and(GameStatisticsFilterer::filterAbortedGames)
                .and(GameStatisticsFilterer::filterEarlyRounds);
    }

    private static Predicate<Game> skillTierPredicate(SkillTier.Selection skillTierFilter) {
        if (skillTierFilter == null) {
            return game -> true;
        }
        MatchmakingRatingEventService ratingService = MatchmakingRatingEventService.get();
        return game -> {
            List<String> userIds = game.getRealAndEliminatedPlayers().stream()
                    .map(Player::getUserID)
                    .toList();
            // Null when fewer than half the players are rated.
            SkillTier gameSkillTier = ratingService.getSkillTier(userIds);
            return gameSkillTier != null && skillTierFilter.matches(gameSkillTier);
        };
    }

    private static LocalDate parseStartedAfterDate(String startedAfterDate, SlashCommandInteractionEvent event) {
        if (startedAfterDate == null || startedAfterDate.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(startedAfterDate, STARTED_AFTER_FILTER_FORMATTER);
        } catch (Exception e) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.gameStatisticsFilterer.unableParseDateUseFormat")
                                            .with("startedAfterDate", String.valueOf(startedAfterDate)),
                                    Lang.of(event, null),
                                    null));
            return null;
        }
    }

    private static boolean filterOnWinningFaction(String winningFactionFilter, Game game) {
        if (winningFactionFilter == null) {
            return true;
        }
        return game.getWinners().stream()
                .anyMatch(winner -> winner.getFaction().equalsIgnoreCase(winningFactionFilter));
    }

    public static boolean hasAnyFaction(Game game, Set<String> factionAliases) {
        return game.getFactions().stream()
                .filter(faction -> faction != null && !faction.isBlank())
                .map(faction -> faction.toLowerCase(Locale.ROOT))
                .anyMatch(factionAliases::contains);
    }

    private static boolean filterOnFaction(String factionFilter, Game game) {
        if (factionFilter == null) {
            return true;
        }
        return game.getFactions().stream().anyMatch(faction -> faction.equalsIgnoreCase(factionFilter));
    }

    public static Predicate<Game> getNormalFinishedGamesFilter(
            Integer playerCountFilter, Integer victoryPointGoalFilter) {
        return getFinishedGamesFilter(playerCountFilter, victoryPointGoalFilter)
                .and(game -> filterOnIsNormal(Boolean.TRUE, game));
    }

    private static Predicate<Game> getFinishedGamesFilter(Integer playerCountFilter, Integer victoryPointGoalFilter) {
        Predicate<Game> playerCountPredicate = game -> filterOnPlayerCount(playerCountFilter, game);
        return playerCountPredicate
                .and(game -> filterOnVictoryPointGoal(victoryPointGoalFilter, game))
                .and(game -> filterOnHasWinner(Boolean.TRUE, game))
                .and(GameStatisticsFilterer::filterAbortedGames)
                .and(GameStatisticsFilterer::filterEarlyRounds);
    }

    private static boolean filterOnFogType(Boolean fogFilter, Game game) {
        if (fogFilter == null) {
            return true;
        }
        boolean isFogMode = game.isFowMode() || game.isLightFogMode();
        return fogFilter == isFogMode;
    }

    private static boolean filterOnGameTypes(String gameTypesFilter, Game game) {
        if (gameTypesFilter == null) {
            return true;
        }
        return Arrays.stream(gameTypesFilter.split(",")).allMatch(gameType -> hasGameType(gameType, game));
    }

    private static boolean hasGameType(@NotNull String type, Game game) {
        String normalizedType = type.strip().toLowerCase();
        return switch (normalizedType) {
            case "base" -> game.isBaseGameMode();
            case "absol" -> game.isAbsolMode();
            case "ds" -> isDiscordantStarsGame(game);
            case "pok" -> game.isProphecyOfKings();
            case "action_deck_2" -> game.isAcd2();
            case "tigl" -> game.isCompetitiveTIGLGame();
            case "franken" -> game.isFrankenGame();
            case "milty_mod" -> isMiltyModGame(game);
            case "red_tape" -> game.isRedTapeMode();
            case "age_of_exploration" -> game.isAgeOfExplorationMode();
            case "minor_factions" -> game.isMinorFactionsMode();
            case "alliance" -> game.isAllianceMode();
            case "age_of_commerce" -> game.isAgeOfCommerceMode();
            case "facilities" -> game.isFacilitiesMode();
            case "total_war" -> game.isTotalWarMode();
            case "liberation" -> game.isLiberationC4Mode();
            case "ordinian" -> game.isOrdinianC1Mode();
            case "te" -> game.isThundersEdge();
            case "tf" -> game.isTwilightsFallMode();
            case "tedemo" -> game.isThundersEdgeDemo();
            case "noswap" -> game.isNoSwapMode();
            case "twilightds" -> game.isTwilightDS();
            // isTwilightKart is Deprecated. Once removed, replace with isTkDestroyerCup || isTkNovaCup
            case Constants.TWILIGHT_KART -> game.isTwilightKart();
            case Constants.TK_DESTROYER_CUP -> game.isTkDestroyerCup();
            case Constants.TK_NOVA_CUP -> game.isTkNovaCup();
            default -> false;
        };
    }

    private static boolean filterOnExcludedGameTypes(String excludedGameTypesFilter, Game game) {
        if (excludedGameTypesFilter == null) {
            return true;
        }
        return Arrays.stream(excludedGameTypesFilter.split(",")).noneMatch(gameType -> hasGameType(gameType, game));
    }

    private static boolean filterOnHasWinner(Boolean hasWinnerFilter, Game game) {
        return hasWinnerFilter == null
                || (hasWinnerFilter && game.getWinner().isPresent())
                || (!hasWinnerFilter && game.getWinner().isEmpty());
    }

    private static boolean filterAbortedGames(Game game) {
        return !game.isHasEnded() || game.getWinner().isPresent();
    }

    private static boolean filterEarlyRounds(Game game) {
        return game.getRound() >= MINIMUM_ROUND;
    }

    private static boolean filterOnHomebrew(Boolean homebrewFilter, Game game) {
        return homebrewFilter == null || homebrewFilter == game.hasHomebrew();
    }

    private static boolean filterOnIsNormal(Boolean isNormalFilter, Game game) {
        return isNormalFilter == null || isNormalFilter == game.isNormalGame();
    }

    private static boolean filterOnGalacticEvent(Boolean galacticEventFilter, Game game) {
        if (galacticEventFilter == null) {
            return true;
        }
        boolean hasEvent = game.isAdventOfTheWarsunMode()
                || game.isStellarAtomicsMode()
                || game.isAgeOfFightersMode()
                || game.isCivilizedSocietyMode()
                || game.isDangerousWildsMode()
                || game.isCallOfTheVoidMode()
                || game.isHiddenAgendaMode()
                || game.isWildWildGalaxyMode()
                || game.isCulturalExchangeProgramMode()
                || game.isCosmicPhenomenaeMode()
                || game.isMercenariesForHireMode()
                || game.isRapidMobilizationMode()
                || game.isWeirdWormholesMode()
                || game.isMonumentToTheAgesMode()
                || game.isZealousOrthodoxyMode()
                || game.isConventionsOfWarAbandonedMode()
                || game.isAgeOfExplorationMode()
                || game.isTotalWarMode()
                || game.isAgeOfCommerceMode()
                || game.isMinorFactionsMode();
        return galacticEventFilter == hasEvent;
    }

    private static boolean filterOnScenario(Boolean scenarioFilter, Game game) {
        if (scenarioFilter == null) {
            return true;
        }
        boolean hasScenario = game.isLiberationC4Mode() || game.isOrdinianC1Mode() || game.isAllianceMode();
        return scenarioFilter == hasScenario;
    }

    private static boolean filterOnFractureInPlay(Boolean fractureInPlayFilter, Game game) {
        return fractureInPlayFilter == null || fractureInPlayFilter == FractureService.isFractureInPlay(game);
    }

    private static boolean filterOnStartedAfter(LocalDate startedAfterDate, Game game) {
        return startedAfterDate == null
                || GameHelper.getCreationDateAsLocalDate(game).isAfter(startedAfterDate);
    }

    private static boolean isDiscordantStarsGame(Game game) {
        return game.isDiscordantStarsMode()
                || Mapper.getFactionsValues().stream()
                        .filter(faction -> faction.getSource() == ComponentSource.ds)
                        .anyMatch(faction -> game.getFactions().contains(faction.getAlias()));
    }

    private static boolean isMiltyModGame(Game game) {
        return game.isMiltyModMode()
                || Mapper.getFactionsValues().stream()
                        .filter(faction -> faction.getSource() == ComponentSource.miltymod)
                        .anyMatch(faction -> game.getFactions().contains(faction.getAlias()));
    }

    private static boolean filterOnVictoryPointGoal(Integer victoryPointGoal, Game game) {
        return victoryPointGoal == null || victoryPointGoal == game.getVp();
    }

    private static boolean filterOnPlayerCount(Integer playerCount, Game game) {
        return playerCount == null
                || playerCount == game.getRealAndEliminatedPlayers().size();
    }

    private static boolean filterOnMinPlayerCount(Integer minPlayerCount, Game game) {
        int realAndEliminatedPlayersCount = game.getRealAndEliminatedPlayers().size();
        return realAndEliminatedPlayersCount > 2
                && (minPlayerCount == null || minPlayerCount <= realAndEliminatedPlayersCount);
    }
}
