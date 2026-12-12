package ti4.service.tournament;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.ToDoubleFunction;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.service.tournament.TournamentGameSnapshot.Seat;
import ti4.service.tournament.TournamentPlayStats.Tally;

public record TournamentFactionPlay(
        String faction,
        String emoji,
        String name,
        int picks,
        int picksWithEvents,
        double victoryPointsPerRound,
        double spentPerRound,
        double hitsVersusExpected,
        Double combatsPerRound,
        Double techsPerRound,
        Double planetsTakenPerGame,
        Double tradesPerGame) {

    public record PlayerPlay(TournamentGameSnapshot game, Seat seat, Tally tally) {

        double perRound(double value) {
            return value / game.roundsPlayed();
        }
    }

    public boolean enoughPicks() {
        return picks >= TournamentFactionTable.FEW_PICKS;
    }

    public static List<PlayerPlay> players(List<TournamentGameSnapshot> games, Map<String, TournamentPlayStats> plays) {
        List<PlayerPlay> players = new ArrayList<>();
        for (TournamentGameSnapshot game : games) {
            TournamentPlayStats play = plays.getOrDefault(game.gameName(), TournamentPlayStats.NONE);
            for (Seat seat : game.seats()) {
                players.add(new PlayerPlay(game, seat, play.hasEvents() ? play.of(seat.faction()) : null));
            }
        }
        return players;
    }

    public static List<TournamentFactionPlay> of(List<PlayerPlay> players) {
        Map<String, List<PlayerPlay>> byFaction = new TreeMap<>();
        for (PlayerPlay player : players) {
            if (player.seat().faction() == null) continue;
            byFaction
                    .computeIfAbsent(player.seat().faction(), faction -> new ArrayList<>())
                    .add(player);
        }
        return byFaction.entrySet().stream()
                .map(entry -> of(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparingInt(TournamentFactionPlay::picks)
                        .reversed()
                        .thenComparing(TournamentFactionPlay::name))
                .toList();
    }

    private static TournamentFactionPlay of(String faction, List<PlayerPlay> seats) {
        List<PlayerPlay> withEvents =
                seats.stream().filter(player -> player.tally() != null).toList();
        int hits = seats.stream().mapToInt(player -> player.seat().actualHits()).sum();
        int expectedTimes10 = seats.stream()
                .mapToInt(player -> player.seat().expectedHitsTimes10())
                .sum();
        return new TournamentFactionPlay(
                faction,
                seats.getFirst().seat().factionEmoji(),
                name(faction),
                seats.size(),
                withEvents.size(),
                average(seats, player -> player.perRound(player.seat().victoryPoints())),
                average(seats, player -> player.perRound(player.seat().totalExpenses())),
                expectedTimes10 == 0 ? 1 : hits * 10.0 / expectedTimes10,
                averageOrNull(
                        withEvents, player -> player.perRound(player.tally().combats())),
                averageOrNull(
                        withEvents, player -> player.perRound(player.tally().techs())),
                averageOrNull(withEvents, player -> player.tally().planetsTaken()),
                averageOrNull(withEvents, player -> player.tally().trades()));
    }

    static String name(String faction) {
        FactionModel model = Mapper.getFaction(faction);
        return model == null ? faction : model.getFactionName();
    }

    private static double average(List<PlayerPlay> players, ToDoubleFunction<PlayerPlay> value) {
        return players.stream().mapToDouble(value).average().orElse(0);
    }

    private static Double averageOrNull(List<PlayerPlay> players, ToDoubleFunction<PlayerPlay> value) {
        return players.isEmpty() ? null : average(players, value);
    }
}
