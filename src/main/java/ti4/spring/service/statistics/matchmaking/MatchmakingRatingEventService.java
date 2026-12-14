package ti4.spring.service.statistics.matchmaking;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import de.gesundkrank.jskills.Rating;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.springframework.stereotype.Service;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.spring.context.SpringContext;
import ti4.spring.service.persistence.PlayerEntity;
import ti4.spring.service.persistence.PlayerEntityRepository;
import ti4.spring.service.statistics.matchmaking.queue.MatchQualityCalculator;

@Service
@RequiredArgsConstructor
public class MatchmakingRatingEventService {

    private static final int MAX_LIST_SIZE = 50;
    private static final int MAX_CODE_BLOCK_LENGTH = 1900;
    private static final int INACTIVITY_MONTHS = 6;
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final Duration RATINGS_CACHE_TTL = Duration.ofHours(8);
    private static final Duration AVERAGE_RATING_CACHE_TTL = Duration.ofHours(8);
    private static final String RATINGS_CACHE_KEY = "key";
    private static final Rating DEFAULT_NEW_PLAYER_RATING =
            MatchmakingGameInfo.create().getDefaultRating();

    private final Cache<String, List<MatchmakingRating>> unconservativeRatingsCache = createRatingsCache();
    private final Cache<String, List<MatchmakingRating>> conservativeRatingsCache = createRatingsCache();
    private final Cache<String, BigDecimal> averageConservativeRatingCache = Caffeine.newBuilder()
            .maximumSize(1)
            .expireAfterWrite(AVERAGE_RATING_CACHE_TTL)
            .build();

    private final PlayerEntityRepository playerEntityRepository;

    public void calculateRatings(SlashCommandInteractionEvent event) {
        boolean onlyTiglGames = event.getOption("tigl_only", Boolean.FALSE, OptionMapping::getAsBoolean);
        boolean showRating = event.getOption("show_my_rating", Boolean.FALSE, OptionMapping::getAsBoolean);

        List<PlayerEntity> players =
                playerEntityRepository.findAllWithUsersAndGamesByCompletedNonAllianceGame(onlyTiglGames);
        List<MatchmakingGame> games = MatchmakingGame.getMatchmakingGames(players);
        List<MatchmakingRating> playerRatings = TrueSkillMatchmakingRatingService.calculateRatings(games, true);
        sendMessage(event, playerRatings, games, showRating);
    }

    public void showRatingHistory(SlashCommandInteractionEvent event, String userId, String username) {
        List<PlayerEntity> players = playerEntityRepository.findAllWithUsersAndGamesByCompletedNonAllianceGame(false);
        List<MatchmakingGame> games = MatchmakingGame.getMatchmakingGames(players);
        List<MatchmakingRatingHistoryEntry> history =
                TrueSkillMatchmakingRatingService.calculateRatingHistory(games, userId, true);
        sendRatingHistory(event, username, history);
    }

    private static void sendRatingHistory(
            SlashCommandInteractionEvent event, String username, List<MatchmakingRatingHistoryEntry> history) {
        if (history.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.matchmakingRatingEvent.noCompletedNonAllianceGames")
                                            .with("username", String.valueOf(username)),
                                    Lang.of(event, null),
                                    null));
            return;
        }

        MessageHelper.sendMessageToThread(
                (MessageChannelUnion) event.getMessageChannel(),
                Msg.of("common.matchmakingRatingEvent.mmrHistory").with("username", String.valueOf(username)),
                Lang.of(event, null),
                ratingHistoryBlocks(username, history));
    }

    static List<String> ratingHistoryBlocks(String username, List<MatchmakingRatingHistoryEntry> history) {
        long firstRating = toDisplayRating(history.getFirst().startRating());
        long currentRating = toDisplayRating(history.getLast().endRating());
        List<String> blocks = new ArrayList<>();
        blocks.add(String.format(
                "__**Matchmaking rating history for %s**__\n%d games, `%d` → `%d` (`%+d`)\n",
                username, history.size(), firstRating, currentRating, currentRating - firstRating));
        blocks.addAll(toCodeBlocks(ratingHistoryTable(history)));
        return blocks;
    }

    private static List<String> ratingHistoryTable(List<MatchmakingRatingHistoryEntry> history) {
        int numberWidth = String.valueOf(history.size()).length();
        int gameNameWidth = Math.max(
                "Game".length(),
                history.stream()
                        .mapToInt(entry -> entry.gameName().length())
                        .max()
                        .orElse(0));
        String rowFormat = "%" + numberWidth + "s  %-" + gameNameWidth + "s  %-10s  %-11s  %5s  %5s  %6s";

        List<String> rows = new ArrayList<>();
        rows.add(String.format(rowFormat, "#", "Game", "Ended", "Result", "Start", "End", "Change"));
        int gameNumber = 0;
        for (MatchmakingRatingHistoryEntry entry : history) {
            gameNumber++;
            long startRating = toDisplayRating(entry.startRating());
            long endRating = toDisplayRating(entry.endRating());
            rows.add(String.format(
                    rowFormat,
                    gameNumber,
                    entry.gameName(),
                    Instant.ofEpochMilli(entry.endedDate())
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate(),
                    MatchmakingGame.describeRank(entry.rank()),
                    startRating,
                    endRating,
                    String.format("%+d", endRating - startRating)));
        }
        return rows;
    }

    private static List<String> toCodeBlocks(List<String> tableRows) {
        String header = tableRows.getFirst();
        List<String> codeBlocks = new ArrayList<>();
        StringBuilder rows = new StringBuilder();
        for (String row : tableRows.subList(1, tableRows.size())) {
            if (toCodeBlock(header, rows).length() + row.length() + 1 > MAX_CODE_BLOCK_LENGTH) {
                codeBlocks.add(toCodeBlock(header, rows));
                rows.setLength(0);
            }
            rows.append(row).append('\n');
        }
        codeBlocks.add(toCodeBlock(header, rows));
        return codeBlocks;
    }

    private static String toCodeBlock(String header, StringBuilder rows) {
        return "```\n" + header + "\n" + rows + "```\n";
    }

    public static long toDisplayRating(BigDecimal rating) {
        return rating.multiply(ONE_HUNDRED).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    public String describeGameRatings(String gameName, Map<String, String> usernameByUserId) {
        Set<String> userIds = usernameByUserId.keySet();
        Map<String, MatchmakingRating> ratingByUserId = getCachedConservativePlayerRatings().stream()
                .filter(rating -> userIds.contains(rating.userId()))
                .collect(Collectors.toMap(MatchmakingRating::userId, rating -> rating));
        return GameRatingDescriber.describe(new GameRatingDescriber.GameRatings(
                gameName,
                usernameByUserId,
                ratingByUserId,
                getAverageDisplayRating(userIds),
                toDisplayRating(getAverageConservativeRating()),
                getSkillTier(userIds),
                matchQuality(userIds)));
    }

    private double matchQuality(Set<String> userIds) {
        Map<String, Rating> ratings = getPlayerRatings(userIds);
        return MatchQualityCalculator.matchQuality(userIds.stream()
                .map(userId -> ratings.getOrDefault(userId, DEFAULT_NEW_PLAYER_RATING))
                .toList());
    }

    public Map<String, Rating> getPlayerRatings(Set<String> userIds) {
        return getCachedDefaultPlayerRatings().stream()
                .filter(mr -> userIds.contains(mr.userId()))
                .collect(Collectors.toMap(
                        MatchmakingRating::userId,
                        mr -> new Rating(mr.rating().doubleValue(), mr.sigma().doubleValue())));
    }

    public Map<String, BigDecimal> getConservativePlayerRatings(Set<String> userIds) {
        return filterRatingsByUserIds(getCachedConservativePlayerRatings(), userIds);
    }

    private Long getAverageDisplayRating(Collection<String> userIds) {
        if (userIds.isEmpty()) {
            return null;
        }
        return averageDisplayRating(userIds, getConservativePlayerRatings(new HashSet<>(userIds)));
    }

    public SkillTier getSkillTier(Collection<String> userIds) {
        if (userIds.isEmpty()) {
            return null;
        }
        Map<String, BigDecimal> ratings = getConservativePlayerRatings(new HashSet<>(userIds));
        long ratedCount = userIds.stream().filter(ratings::containsKey).count();
        if (!hasRatedQuorum(userIds.size(), ratedCount)) {
            return null;
        }
        return SkillTier.fromDisplayRating(averageDisplayRating(userIds, ratings));
    }

    private static boolean hasRatedQuorum(int playerCount, long ratedCount) {
        return ratedCount * 2 >= playerCount;
    }

    private long averageDisplayRating(Collection<String> userIds, Map<String, BigDecimal> ratings) {
        BigDecimal defaultRating = getAverageConservativeRating();
        BigDecimal average = userIds.stream()
                .map(userId -> ratings.getOrDefault(userId, defaultRating))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(userIds.size()), MathContext.DECIMAL64);
        return toDisplayRating(average);
    }

    public BigDecimal getAverageConservativeRating() {
        return averageConservativeRatingCache.get(RATINGS_CACHE_KEY, _ -> computeAverageConservativeRating());
    }

    private BigDecimal computeAverageConservativeRating() {
        List<MatchmakingRating> ratings = getCachedConservativePlayerRatings();
        return ratings.stream()
                .map(MatchmakingRating::rating)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(ratings.size()), java.math.MathContext.DECIMAL64);
    }

    private static Map<String, BigDecimal> filterRatingsByUserIds(
            List<MatchmakingRating> ratings, Set<String> userIds) {
        return ratings.stream()
                .filter(matchmakingRating -> userIds.contains(matchmakingRating.userId()))
                .collect(Collectors.toMap(MatchmakingRating::userId, MatchmakingRating::rating));
    }

    private List<MatchmakingRating> getCachedDefaultPlayerRatings() {
        return unconservativeRatingsCache.get(RATINGS_CACHE_KEY, _ -> getPlayerRatings(false, false));
    }

    private List<MatchmakingRating> getCachedConservativePlayerRatings() {
        return conservativeRatingsCache.get(RATINGS_CACHE_KEY, _ -> getPlayerRatings(false, true));
    }

    private static Cache<String, List<MatchmakingRating>> createRatingsCache() {
        return Caffeine.newBuilder()
                .maximumSize(1)
                .expireAfterWrite(RATINGS_CACHE_TTL)
                .recordStats()
                .build();
    }

    private List<MatchmakingRating> getPlayerRatings(boolean onlyTiglGames, boolean useConservativeRating) {
        List<PlayerEntity> players =
                playerEntityRepository.findAllWithUsersAndGamesByCompletedNonAllianceGame(onlyTiglGames);
        List<MatchmakingGame> games = MatchmakingGame.getMatchmakingGames(players);
        return TrueSkillMatchmakingRatingService.calculateRatings(games, useConservativeRating);
    }

    private static void sendMessage(
            SlashCommandInteractionEvent event,
            List<MatchmakingRating> playerRatings,
            List<MatchmakingGame> games,
            boolean showRating) {
        int maxListSize = Math.min(MAX_LIST_SIZE, playerRatings.size());
        String ratingLabel = "Rating";
        long inactivityCutoff = Instant.now()
                .atZone(ZoneOffset.UTC)
                .minusMonths(INACTIVITY_MONTHS)
                .toInstant()
                .toEpochMilli();
        StringBuilder stringBuilder = new StringBuilder().append("__**Player Matchmaking Ratings:**__\n");
        for (int i = 0, listSize = 0; i < playerRatings.size() && listSize < maxListSize; i++) {
            var playerRating = playerRatings.get(i);
            if (playerRating.calibrationPercent().compareTo(ONE_HUNDRED) < 0) continue;
            if (playerRating.lastGameEndedDate() < inactivityCutoff) continue;

            listSize++;
            String formattedString = String.format(
                    "%d. `%s` `%s=%d`\n",
                    listSize, playerRating.username(), ratingLabel, toDisplayRating(playerRating.rating()));
            stringBuilder.append(formattedString);
        }

        BigDecimal averageRating = playerRatings.isEmpty()
                ? BigDecimal.ZERO
                : playerRatings.stream()
                        .map(MatchmakingRating::rating)
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(playerRatings.size()), java.math.MathContext.DECIMAL64);
        String formattedString =
                String.format("""

                This list only includes the top %d players with a high confidence in their rating.

                The average %s of the player base is `%d`
                """, maxListSize, ratingLabel.toLowerCase(), toDisplayRating(averageRating));
        stringBuilder.append(formattedString);

        appendBracketDistribution(
                stringBuilder,
                "Calibrated players per " + ratingLabel.toLowerCase() + " bracket",
                "players",
                playerDisplayRatings(playerRatings));
        appendActiveCalibrationShare(stringBuilder, games, playerRatings, inactivityCutoff);
        appendBracketDistribution(
                stringBuilder,
                "Games per average-" + ratingLabel.toLowerCase() + " bracket",
                "games",
                gameAverageDisplayRatings(games, playerRatings));

        playerRatings.stream()
                .filter(playerRating ->
                        playerRating.userId().equals(event.getUser().getId()))
                .findFirst()
                .ifPresent(playerRating -> {
                    if (showRating && playerRating.calibrationPercent().compareTo(ONE_HUNDRED) == 0) {
                        stringBuilder.append(String.format(
                                "\nYour %s is `%d`.",
                                ratingLabel.toLowerCase(), toDisplayRating(playerRating.rating())));
                        appendRecentTrend(stringBuilder, playerRating);
                    } else {
                        stringBuilder.append(String.format(
                                "\nWe are `%.1f%%` of the way to a high confidence in your rating.",
                                playerRating.calibrationPercent()));
                        if (showRating) {
                            stringBuilder.append(" We cannot show your rating until it reaches high confidence.");
                        }
                    }
                    if (showRating) {
                        appendAverageOpponentRating(
                                stringBuilder, ratingLabel, playerRating.userId(), games, playerRatings, averageRating);
                    }
                });

        MessageHelper.sendMessageToThread(
                (MessageChannelUnion) event.getMessageChannel(),
                Msg.of("common.matchmakingRatingEvent.playerMatchmakingRatings"),
                Lang.of(event, null),
                stringBuilder.toString());
    }

    private static void appendRecentTrend(StringBuilder stringBuilder, MatchmakingRating playerRating) {
        BigDecimal recentRatingDelta = playerRating.recentRatingDelta();
        if (recentRatingDelta == null) return;
        stringBuilder.append(String.format(
                " That is `%+d` over your last %d games.",
                toDisplayRating(recentRatingDelta), TrueSkillMatchmakingRatingService.RECENT_GAMES_WINDOW));
    }

    private static void appendAverageOpponentRating(
            StringBuilder stringBuilder,
            String ratingLabel,
            String userId,
            List<MatchmakingGame> games,
            List<MatchmakingRating> playerRatings,
            BigDecimal defaultRating) {
        Map<String, BigDecimal> ratingByUserId =
                playerRatings.stream().collect(Collectors.toMap(MatchmakingRating::userId, MatchmakingRating::rating));

        BigDecimal opponentRatingSum = BigDecimal.ZERO;
        int opponentCount = 0;
        int gameCount = 0;
        for (MatchmakingGame game : games) {
            if (game.players().stream().noneMatch(player -> player.userId().equals(userId))) continue;

            gameCount++;
            for (MatchmakingPlayer opponent : game.players()) {
                if (opponent.userId().equals(userId)) continue;
                opponentRatingSum =
                        opponentRatingSum.add(ratingByUserId.getOrDefault(opponent.userId(), defaultRating));
                opponentCount++;
            }
        }
        if (opponentCount == 0) return;

        BigDecimal averageOpponentRating =
                opponentRatingSum.divide(BigDecimal.valueOf(opponentCount), MathContext.DECIMAL64);
        stringBuilder.append(String.format(
                "\nThe average %s of your opponents across your %d games is `%d`.",
                ratingLabel.toLowerCase(), gameCount, toDisplayRating(averageOpponentRating)));
    }

    private static void appendActiveCalibrationShare(
            StringBuilder stringBuilder,
            List<MatchmakingGame> games,
            List<MatchmakingRating> playerRatings,
            long inactivityCutoff) {
        Set<String> activeUserIds = games.stream()
                .filter(game -> game.endedDate() >= inactivityCutoff)
                .flatMap(game -> game.players().stream())
                .map(MatchmakingPlayer::userId)
                .collect(Collectors.toSet());
        if (activeUserIds.isEmpty()) return;
        long calibratedCount = playerRatings.stream()
                .filter(playerRating -> activeUserIds.contains(playerRating.userId()))
                .filter(playerRating -> playerRating.calibrationPercent().compareTo(ONE_HUNDRED) >= 0)
                .count();
        stringBuilder.append(String.format(
                "%.1f%% of players who played in the last %d months are calibrated (%d of %d).\n",
                100.0 * calibratedCount / activeUserIds.size(),
                INACTIVITY_MONTHS,
                calibratedCount,
                activeUserIds.size()));
    }

    private static List<Long> playerDisplayRatings(List<MatchmakingRating> playerRatings) {
        return playerRatings.stream()
                .filter(playerRating -> playerRating.calibrationPercent().compareTo(ONE_HUNDRED) >= 0)
                .map(playerRating -> toDisplayRating(playerRating.rating()))
                .toList();
    }

    private static List<Long> gameAverageDisplayRatings(
            List<MatchmakingGame> games, List<MatchmakingRating> playerRatings) {
        Map<String, BigDecimal> ratingByUserId =
                playerRatings.stream().collect(Collectors.toMap(MatchmakingRating::userId, MatchmakingRating::rating));
        List<Long> averageDisplayRatings = new ArrayList<>();
        for (MatchmakingGame game : games) {
            BigDecimal sum = BigDecimal.ZERO;
            int ratedPlayers = 0;
            for (MatchmakingPlayer player : game.players()) {
                BigDecimal rating = ratingByUserId.get(player.userId());
                if (rating == null) continue;
                sum = sum.add(rating);
                ratedPlayers++;
            }
            if (ratedPlayers == 0) continue;
            BigDecimal averageRating = sum.divide(BigDecimal.valueOf(ratedPlayers), java.math.MathContext.DECIMAL64);
            averageDisplayRatings.add(toDisplayRating(averageRating));
        }
        return averageDisplayRatings;
    }

    private static Map<Long, Long> bucketByBracket(List<Long> displayRatings) {
        Map<Long, Long> counts = new TreeMap<>(Comparator.reverseOrder());
        for (long displayRating : displayRatings) {
            counts.merge(bracketFor(displayRating), 1L, Long::sum);
        }
        return counts;
    }

    private static long bracketFor(long displayRating) {
        return Math.floorDiv(displayRating, 100) * 100;
    }

    private static void appendBracketDistribution(
            StringBuilder stringBuilder, String heading, String unitLabel, List<Long> displayRatings) {
        if (displayRatings.isEmpty()) return;
        Map<Long, Long> countsByBracket = bucketByBracket(displayRatings);
        long total = displayRatings.size();
        stringBuilder.append("\n**").append(heading).append(":**\n");
        for (Map.Entry<Long, Long> entry : countsByBracket.entrySet()) {
            long bracket = entry.getKey();
            long count = entry.getValue();
            String separator = bracket < 0 ? " to " : "-";
            String label = count == 1 ? unitLabel.substring(0, unitLabel.length() - 1) : unitLabel;
            double percent = 100.0 * count / total;
            stringBuilder.append(String.format(
                    "- `%d%s%d`: %d %s (%.1f%%)\n", bracket, separator, bracket + 99, count, label, percent));
        }
        stringBuilder.append(String.format(
                "%s %s\n",
                describeTierShare(SkillTier.LOWER, unitLabel, displayRatings),
                describeTierShare(SkillTier.HIGHER, unitLabel, displayRatings)));
    }

    private static String describeTierShare(SkillTier skillTier, String unitLabel, List<Long> displayRatings) {
        long inTier = displayRatings.stream().filter(skillTier::contains).count();
        double percent = 100.0 * inTier / displayRatings.size();
        return String.format(
                "%.1f%% of %s are in the %s tier (%s).",
                percent, unitLabel, skillTier.getDisplayName(), skillTier.getLabel());
    }

    public static MatchmakingRatingEventService get() {
        return SpringContext.getBean(MatchmakingRatingEventService.class);
    }
}
