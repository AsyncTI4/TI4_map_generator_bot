package ti4.discord.interactions.commands.statistics;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.function.Consumer;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.executors.ExecutionLockType;
import ti4.game.Expeditions;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.ConsumeGameUtility;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.statistics.StatisticsPipeline;

@UtilityClass
class ExpeditionWinRateStatisticsService {

    private static final Set<String> FIRMAMENT_AND_OBSIDIAN_FACTION_NAMES = Set.of("obsidian", "firmament");
    private static final String ANY_EXPEDITIONS = "Any expeditions";
    private static final String NO_EXPEDITIONS = "No expeditions";
    private static final String THUNDERS_EDGE = "thundersedge";

    public void queueReply(SlashCommandInteractionEvent event) {
        StatisticsPipeline.queue(event, () -> showExpeditionWinRates(event));
    }

    private static void showExpeditionWinRates(SlashCommandInteractionEvent event) {
        Map<String, Map<String, WinRateCount>> factionExpeditionStats = new LinkedHashMap<>();
        Map<String, WinRateCount> expeditionFollowStats = new LinkedHashMap<>();
        Map<Integer, WinRateCount> expeditionCountStats = new LinkedHashMap<>();
        WinRateCount lastExpeditionStats = new WinRateCount();
        WinRateCount thundersEdgeControlStats = new WinRateCount();
        int[] gamesThatDidNotFinishExpeditionsVersusDid = {0, 0};
        int[] playersWithBreakthroughWithoutExpeditionVersusWithBreakthrough = {0, 0};
        int[] lastExpeditionPlayersControllingThundersEdgeVersusTotal = {0, 0};
        int[] mostExpeditionsPlayerControllingThundersEdgeVersusTotal = {0, 0};

        ConsumeGameUtility.consumeAllGames(
                GameStatisticsFilterer.getStandardCompetitiveGamesFilter().and(Game::isThundersEdge),
                game -> consumeGame(
                        game,
                        factionExpeditionStats,
                        expeditionFollowStats,
                        expeditionCountStats,
                        lastExpeditionStats,
                        thundersEdgeControlStats,
                        gamesThatDidNotFinishExpeditionsVersusDid,
                        playersWithBreakthroughWithoutExpeditionVersusWithBreakthrough,
                        lastExpeditionPlayersControllingThundersEdgeVersusTotal,
                        mostExpeditionsPlayerControllingThundersEdgeVersusTotal),
                ExecutionLockType.READ);

        StringBuilder sb = new StringBuilder("__**Thunder's Edge Win Rate Correlations**__\n");
        sb.append("_6-player, 10-victory-point, non-homebrew, non-Galactic-Event, non-Scenario Thunder's Edge games"
                + " with winners._\n");

        sb.append("\n**By expedition followed**\n");
        expeditionFollowStats.entrySet().stream()
                .sorted(Entry.comparingByKey())
                .forEach(e -> sb.append("- ")
                        .append(e.getKey())
                        .append(": ")
                        .append(e.getValue())
                        .append('\n'));

        sb.append("\n**By number of expeditions completed**\n");
        expeditionCountStats.entrySet().stream()
                .sorted(Entry.comparingByKey())
                .forEach(entry -> sb.append("- ")
                        .append(entry.getKey())
                        .append(" expeditions: ")
                        .append(entry.getValue())
                        .append('\n'));
        int expeditionCountPlayerCount = expeditionCountStats.values().stream()
                .mapToInt(count -> count.total)
                .sum();
        double averageExpeditionsCompleted = expeditionCountStats.entrySet().stream()
                        .mapToInt(entry -> entry.getKey() * entry.getValue().total)
                        .sum()
                / (double) expeditionCountPlayerCount;
        sb.append("- Average: ")
                .append(String.format("%.2f", averageExpeditionsCompleted))
                .append('\n');

        sb.append("\n**Who completed the last expedition**\n");
        sb.append("- ").append(lastExpeditionStats).append('\n');
        int lastExpeditionPlayersControllingThundersEdge = lastExpeditionPlayersControllingThundersEdgeVersusTotal[0];
        int lastExpeditionPlayersTotal = lastExpeditionPlayersControllingThundersEdgeVersusTotal[1];
        long lastExpeditionThundersEdgePercent = lastExpeditionPlayersTotal > 0
                ? Math.round(lastExpeditionPlayersControllingThundersEdge * 100.0 / lastExpeditionPlayersTotal)
                : 0;
        sb.append("- Also controlled Thunder's Edge: ")
                .append(lastExpeditionPlayersControllingThundersEdge)
                .append('/')
                .append(lastExpeditionPlayersTotal)
                .append(" (")
                .append(lastExpeditionThundersEdgePercent)
                .append("%)\n");

        sb.append(
                "\n**Player who completed the most expeditions (ties go to the last expedition) also controlling Thunder's Edge**\n");
        int mostExpeditionsPlayerControllingThundersEdge = mostExpeditionsPlayerControllingThundersEdgeVersusTotal[0];
        int mostExpeditionsPlayerTotal = mostExpeditionsPlayerControllingThundersEdgeVersusTotal[1];
        long mostExpeditionsThundersEdgePercent = mostExpeditionsPlayerTotal > 0
                ? Math.round(mostExpeditionsPlayerControllingThundersEdge * 100.0 / mostExpeditionsPlayerTotal)
                : 0;
        sb.append("- ")
                .append(mostExpeditionsPlayerControllingThundersEdge)
                .append('/')
                .append(mostExpeditionsPlayerTotal)
                .append(" (")
                .append(mostExpeditionsThundersEdgePercent)
                .append("%)\n");

        sb.append("\n**Who controls Thunder's Edge**\n");
        sb.append("- ").append(thundersEdgeControlStats).append('\n');

        sb.append("\n**Expedition win rate by faction**\n");
        combineObsidianFirmament(factionExpeditionStats);
        factionExpeditionStats.entrySet().stream()
                .sorted(Entry.comparingByKey())
                .forEach(e -> {
                    sb.append("- **").append(e.getKey()).append("**:\n");
                    e.getValue().entrySet().stream()
                            .sorted((a, b) -> {
                                if (NO_EXPEDITIONS.equals(a.getKey())) return -1;
                                if (NO_EXPEDITIONS.equals(b.getKey())) return 1;
                                if (ANY_EXPEDITIONS.equals(a.getKey())) return -1;
                                if (ANY_EXPEDITIONS.equals(b.getKey())) return 1;
                                return a.getKey().compareTo(b.getKey());
                            })
                            .forEach(e2 -> sb.append("  - ")
                                    .append(e2.getKey())
                                    .append(": ")
                                    .append(e2.getValue())
                                    .append('\n'));
                });

        sb.append("\n**Expedition completion rate**\n");
        int uncompletedExpeditions = gamesThatDidNotFinishExpeditionsVersusDid[0];
        int totalGames = gamesThatDidNotFinishExpeditionsVersusDid[1];
        int completedExpeditions = totalGames - uncompletedExpeditions;
        long percent = totalGames > 0 ? Math.round(completedExpeditions * 100.0 / totalGames) : 0;
        sb.append("- ")
                .append(completedExpeditions)
                .append('/')
                .append(totalGames)
                .append(" (")
                .append(percent)
                .append("%)\n");

        sb.append("\n**Players with their breakthrough but no expedition followed**\n");
        int playersWithBreakthroughWithoutExpedition =
                playersWithBreakthroughWithoutExpeditionVersusWithBreakthrough[0];
        int playersWithBreakthrough = playersWithBreakthroughWithoutExpeditionVersusWithBreakthrough[1];
        long playerPercent = playersWithBreakthrough > 0
                ? Math.round(playersWithBreakthroughWithoutExpedition * 100.0 / playersWithBreakthrough)
                : 0;
        sb.append("- ")
                .append(playersWithBreakthroughWithoutExpedition)
                .append('/')
                .append(playersWithBreakthrough)
                .append(" (")
                .append(playerPercent)
                .append("%)\n");

        MessageHelper.sendMessageToThread(
                (MessageChannelUnion) event.getMessageChannel(),
                Msg.of("common.expeditionWinRateStatistics.thunderSEdgeExpeditionWin"),
                Lang.of(event, null),
                sb.toString());
    }

    private static void combineObsidianFirmament(Map<String, Map<String, WinRateCount>> factionExpeditionStats) {
        Map<String, WinRateCount> obsidianStats = factionExpeditionStats.remove("obsidian");
        Map<String, WinRateCount> firmamentStats = factionExpeditionStats.remove("firmament");

        Map<String, WinRateCount> combined = new LinkedHashMap<>();

        Consumer<Map<String, WinRateCount>> mergeIntoCombined = (sourceMap) -> {
            if (sourceMap == null) return;
            sourceMap.forEach((expedition, stats) -> {
                WinRateCount combinedStats = combined.computeIfAbsent(expedition, _ -> new WinRateCount());
                combinedStats.wins += stats.wins;
                combinedStats.total += stats.total;
            });
        };

        mergeIntoCombined.accept(obsidianStats);
        mergeIntoCombined.accept(firmamentStats);

        factionExpeditionStats.put("obsidian & firmament", combined);
    }

    private static void consumeGame(
            Game game,
            Map<String, Map<String, WinRateCount>> factionExpeditionStats,
            Map<String, WinRateCount> expeditionFollowStats,
            Map<Integer, WinRateCount> expeditionCountStats,
            WinRateCount lastExpeditionStats,
            WinRateCount thundersEdgeControlStats,
            int[] gamesThatDidNotFinishExpeditionsVersusDid,
            int[] playersWithBreakthroughWithoutExpeditionVersusWithBreakthrough,
            int[] lastExpeditionPlayersControllingThundersEdgeVersusTotal,
            int[] mostExpeditionsPlayerControllingThundersEdgeVersusTotal) {

        Player winner = game.getWinner().orElse(null);
        if (winner == null) {
            return;
        }

        // Get the win rate based on which expedition was followed
        Expeditions expeditions = game.getExpeditions();
        for (Entry<String, String> expedition :
                expeditions.getExpeditionFactions().entrySet()) {
            String faction = expedition.getValue();
            if (faction == null) {
                continue;
            }
            WinRateCount count = expeditionFollowStats.computeIfAbsent(
                    toExpeditionLabel(expedition.getKey()), key -> new WinRateCount());
            count.total++;
            if (checkFactionsEqual(faction, winner.getFaction())) {
                count.wins++;
            }
        }

        String lastExpeditionFaction = expeditions.getLastExpeditionFaction();
        if (lastExpeditionFaction == null) {
            gamesThatDidNotFinishExpeditionsVersusDid[0] += 1;
        }
        gamesThatDidNotFinishExpeditionsVersusDid[1] += 1;

        Map<String, Integer> factionCompletedExpeditionCounts = new LinkedHashMap<>();

        // Get win rate of number of expeditions followed, controlling TE at the end of the game,
        // and faction expeditions
        for (Player player : game.getRealAndEliminatedPlayers()) {
            String faction = player.getFaction();
            boolean isWinner = checkFactionsEqual(faction, winner.getFaction());
            if (player.hasPlanet(THUNDERS_EDGE)) {
                thundersEdgeControlStats.total++;
                if (isWinner) {
                    thundersEdgeControlStats.wins++;
                }
            }

            List<String> completedExpeditions = expeditions.getExpeditionFactions().entrySet().stream()
                    .filter(entry -> checkFactionsEqual(faction, entry.getValue()))
                    .map(Map.Entry::getKey)
                    .toList();
            factionCompletedExpeditionCounts.put(faction, completedExpeditions.size());

            if (hasTheirBreakthrough(player)) {
                playersWithBreakthroughWithoutExpeditionVersusWithBreakthrough[1] += 1;
                if (completedExpeditions.isEmpty()) {
                    playersWithBreakthroughWithoutExpeditionVersusWithBreakthrough[0] += 1;
                }
            }

            WinRateCount count =
                    expeditionCountStats.computeIfAbsent(completedExpeditions.size(), key -> new WinRateCount());
            count.total++;
            if (isWinner) {
                count.wins++;
            }

            Map<String, WinRateCount> expeditionWinRates =
                    factionExpeditionStats.computeIfAbsent(faction, _ -> new LinkedHashMap<>());
            if (completedExpeditions.isEmpty()) {
                WinRateCount noExpeditionsCount =
                        expeditionWinRates.computeIfAbsent(NO_EXPEDITIONS, _ -> new WinRateCount());
                noExpeditionsCount.total++;
                if (isWinner) {
                    noExpeditionsCount.wins++;
                }
            } else {
                WinRateCount anyExpeditionsCount =
                        expeditionWinRates.computeIfAbsent(ANY_EXPEDITIONS, _ -> new WinRateCount());
                anyExpeditionsCount.total++;
                if (isWinner) {
                    anyExpeditionsCount.wins++;
                }

                completedExpeditions.forEach(expedition -> {
                    WinRateCount count2 =
                            expeditionWinRates.computeIfAbsent(toExpeditionLabel(expedition), _ -> new WinRateCount());
                    count2.total++;
                    if (isWinner) {
                        count2.wins++;
                    }
                });
            }

            if (checkFactionsEqual(faction, lastExpeditionFaction)) {
                lastExpeditionStats.total++;
                if (isWinner) {
                    lastExpeditionStats.wins++;
                }
                lastExpeditionPlayersControllingThundersEdgeVersusTotal[1] += 1;
                if (player.hasPlanet(THUNDERS_EDGE)) {
                    lastExpeditionPlayersControllingThundersEdgeVersusTotal[0] += 1;
                }
            }
        }

        if (lastExpeditionFaction != null) {
            tallyMostExpeditionsPlayerControllingThundersEdge(
                    game,
                    factionCompletedExpeditionCounts,
                    lastExpeditionFaction,
                    mostExpeditionsPlayerControllingThundersEdgeVersusTotal);
        }
    }

    private static void tallyMostExpeditionsPlayerControllingThundersEdge(
            Game game,
            Map<String, Integer> factionCompletedExpeditionCounts,
            String lastExpeditionFaction,
            int[] mostExpeditionsPlayerControllingThundersEdgeVersusTotal) {
        int maxCompletedExpeditions = factionCompletedExpeditionCounts.values().stream()
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);
        List<String> factionsWithMostExpeditions = factionCompletedExpeditionCounts.entrySet().stream()
                .filter(entry -> entry.getValue() == maxCompletedExpeditions)
                .map(Map.Entry::getKey)
                .toList();
        String topExpeditionCompleterFaction = factionsWithMostExpeditions.size() == 1
                ? factionsWithMostExpeditions.getFirst()
                : factionsWithMostExpeditions.stream()
                        .filter(faction -> checkFactionsEqual(faction, lastExpeditionFaction))
                        .findFirst()
                        .orElseGet(factionsWithMostExpeditions::getFirst);

        boolean topExpeditionCompleterControlsThundersEdge = game.getRealAndEliminatedPlayers().stream()
                .filter(player -> checkFactionsEqual(player.getFaction(), topExpeditionCompleterFaction))
                .findFirst()
                .map(player -> player.hasPlanet(THUNDERS_EDGE))
                .orElse(false);

        mostExpeditionsPlayerControllingThundersEdgeVersusTotal[1] += 1;
        if (topExpeditionCompleterControlsThundersEdge) {
            mostExpeditionsPlayerControllingThundersEdgeVersusTotal[0] += 1;
        }
    }

    private static boolean checkFactionsEqual(String faction1, String faction2) {
        if (faction1 == null || faction2 == null) return false;
        if (faction1.equals(faction2)) return true;

        Set<String> factions = Set.of(faction1, faction2);
        return FIRMAMENT_AND_OBSIDIAN_FACTION_NAMES.equals(factions);
    }

    private static boolean hasTheirBreakthrough(Player player) {
        var factionModel = player.getFactionModel();
        if (factionModel == null) {
            return false;
        }
        return player.hasBreakthrough(factionModel.getBreakthrough());
    }

    private static String toExpeditionLabel(String expeditionKey) {
        return switch (expeditionKey) {
            case "techSkip" -> "Tech skip";
            case "tradeGoods" -> "Trade goods";
            case "fiveRes" -> "5 resources";
            case "fiveInf" -> "5 influence";
            case "secret" -> "Secret objective";
            case "actionCards" -> "Action cards";
            default -> expeditionKey;
        };
    }

    private static class WinRateCount {
        int wins;
        int total;

        @Override
        public String toString() {
            if (total == 0) {
                return "No data";
            }
            return wins + "/" + total + " (" + Math.round(wins * 100.0 / total) + "%)";
        }
    }
}
