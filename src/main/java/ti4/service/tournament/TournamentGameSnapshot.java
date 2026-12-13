package ti4.service.tournament;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import ti4.executors.ExecutionLockManager;
import ti4.executors.ExecutionLockType;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.helpers.Helper;
import ti4.model.Mapper;

public record TournamentGameSnapshot(
        int group,
        String gameName,
        String channelUrl,
        boolean ended,
        int round,
        String phase,
        int vpGoal,
        String activeUserId,
        long onTurnMillis,
        long ageMillis,
        long createdAtMillis,
        long eventCounter,
        List<String> winnerUserIds,
        List<Seat> seats,
        Map<String, TournamentSliceValue.Slice> slices) {

    public record Seat(
            String userId,
            String name,
            String faction,
            String factionEmoji,
            int victoryPoints,
            int resources,
            int influence,
            int planets,
            int tradeGoods,
            String commandTokens,
            int actualHits,
            int expectedHitsTimes10,
            int totalExpenses,
            int turns,
            long turnTimeMillis) {

        public double luck() {
            return actualHits - expectedHitsTimes10 / 10.0;
        }

        public double hoursPerTurn() {
            return turns == 0 ? 0 : turnTimeMillis / (double) turns / 3_600_000;
        }
    }

    private static final List<String> PHASE_ORDER = List.of("strategy", "action", "status", "agenda");

    public static List<TournamentGameSnapshot> load(Map<Integer, String> gameNamesByGroup, boolean withSlices) {
        List<TournamentGameSnapshot> snapshots = new ArrayList<>();
        long now = System.currentTimeMillis();
        gameNamesByGroup.forEach((group, gameName) -> {
            if (gameName == null || !GameManager.isValid(gameName)) return;
            ExecutionLockManager.wrapWithLockAndRelease(gameName, ExecutionLockType.READ, () -> {
                        Game game = GameManager.getManagedGame(gameName).getGame();
                        if (game != null) snapshots.add(of(group, game, now, withSlices));
                    })
                    .run();
        });
        return snapshots;
    }

    static TournamentGameSnapshot of(int group, Game game, long now, boolean withSlices) {
        List<Seat> seats = game.getRealAndEliminatedPlayers().stream()
                .map(player -> seat(player, game))
                .toList();
        List<String> winners = game.isHasEnded()
                ? game.getWinnersOnceEnded().stream().map(Player::getUserID).toList()
                : List.of();
        long onTurn = game.getLastActivePlayerChange() == null
                ? 0
                : now - game.getLastActivePlayerChange().getTime();
        return new TournamentGameSnapshot(
                group,
                game.getName(),
                game.getMainGameChannel() == null
                        ? null
                        : game.getMainGameChannel().getJumpUrl(),
                game.isHasEnded(),
                game.getRound(),
                StringUtils.defaultString(game.getPhaseOfGame()),
                game.getVp(),
                activeUserId(game),
                Math.max(0, onTurn),
                Math.max(0, now - game.getCreationDateTime()),
                game.getCreationDateTime(),
                game.getEventSequenceCounter(),
                winners,
                seats,
                withSlices ? TournamentSliceValue.byUserId(game) : Map.of());
    }

    private static String activeUserId(Game game) {
        Player active = game.isHasEnded() ? null : game.getActivePlayer();
        return active == null ? null : active.getUserID();
    }

    private static Seat seat(Player player, Game game) {
        boolean known = Mapper.isValidFaction(player.getFaction());
        return new Seat(
                player.getUserID(),
                player.getUserName(),
                known ? player.getFaction() : null,
                known ? player.getFactionEmoji() : "",
                player.getTotalVictoryPoints(),
                Helper.getPlayerResourcesTotal(player, game),
                Helper.getPlayerInfluenceTotal(player, game),
                player.getPlanets().size(),
                player.getTg(),
                player.getCCRepresentation(),
                player.getActualHits(),
                player.getExpectedHitsTimes10(),
                player.getTotalExpenses(),
                player.getNumberOfTurns(),
                player.getTotalTurnTime());
    }

    public int leaderVictoryPoints() {
        return seats.stream().mapToInt(Seat::victoryPoints).max().orElse(0);
    }

    public int roundsPlayed() {
        return Math.max(1, round);
    }

    public int phaseRank() {
        String lower = phase.toLowerCase(Locale.ROOT);
        for (int i = 0; i < PHASE_ORDER.size(); i++) {
            if (lower.startsWith(PHASE_ORDER.get(i))) return i;
        }
        return PHASE_ORDER.size();
    }

    public String phaseLabel() {
        if (ended) return "ended";
        if (phase.isBlank()) return "setup";
        int rank = phaseRank();
        return rank < PHASE_ORDER.size() ? StringUtils.capitalize(PHASE_ORDER.get(rank)) : phase;
    }

    public String link() {
        return channelUrl == null ? "**" + gameName + "**" : "**[" + gameName + "](" + channelUrl + ")**";
    }

    public static String duration(long millis) {
        Duration duration = Duration.ofMillis(Math.max(millis, 0));
        if (duration.toDays() > 0) return duration.toDays() + "d " + duration.toHoursPart() + "h";
        return duration.toHours() + "h " + duration.toMinutesPart() + "m";
    }
}
