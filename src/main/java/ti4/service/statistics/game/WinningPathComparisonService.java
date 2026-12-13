package ti4.service.statistics.game;

import static ti4.helpers.StringHelper.ordinal;

import java.text.NumberFormat;
import java.util.Map;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;

@UtilityClass
public class WinningPathComparisonService {

    public static String compareWinningPathToAllOthers(
            String winningPath, int playerCount, int victoryPointTotal, Game game) {
        StringBuilder sb = new StringBuilder();
        Map<String, Integer> winningPathCounts =
                WinningPathPersistenceService.getWinningPathCounts(playerCount, victoryPointTotal);
        int gamesWithWinnerCount = winningPathCounts.values().stream().reduce(0, Integer::sum);
        if (gamesWithWinnerCount >= 100) {
            int winningPathCount = winningPathCounts.getOrDefault(winningPath, 1);
            double winningPathPercent = winningPathCount / (double) gamesWithWinnerCount;
            int rank = getWinningPathCommonality(winningPathCounts, winningPathCount);
            sb.append(Texts.getBean()
                            .render(
                                    Msg.of("common.conclusion.stats")
                                            .with("games", Integer.toString(gamesWithWinnerCount))
                                            .with("vp", victoryPointTotal)
                                            .with("players", playerCount)
                                            .with("times", winningPathCount - 1)
                                            .with(
                                                    "ordinal",
                                                    Lang.of(game).isEnglish()
                                                            ? (rank == 1 ? "" : ordinal(rank))
                                                            : Integer.toString(rank))
                                            .with("paths", winningPathCounts.size())
                                            .with("percent", formatPercent(winningPathPercent)),
                                    Lang.of(game),
                                    game))
                    .append('\n');
            if (winningPathCount == 1) {
                sb.append(Texts.getBean().render(Msg.of("common.conclusion.first"), Lang.of(game), game))
                        .append('\n');
            } else if (winningPathPercent <= 0.005) {
                sb.append(Texts.getBean().render(Msg.of("common.conclusion.rare"), Lang.of(game), game))
                        .append('\n');
            } else if (winningPathPercent <= 0.01) {
                sb.append(Texts.getBean().render(Msg.of("common.conclusion.unusual"), Lang.of(game), game))
                        .append('\n');
            }
        }
        return sb.toString();
    }

    private static int getWinningPathCommonality(Map<String, Integer> winningPathCounts, int winningPathCount) {
        int commonality = 1;
        for (int i : winningPathCounts.values()) {
            if (i > winningPathCount) {
                commonality++;
            }
        }
        return commonality;
    }

    private static String formatPercent(double d) {
        NumberFormat numberFormat = NumberFormat.getPercentInstance();
        numberFormat.setMinimumFractionDigits(1);
        return numberFormat.format(d);
    }
}
