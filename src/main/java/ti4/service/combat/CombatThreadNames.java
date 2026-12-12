package ti4.service.combat;

import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import ti4.discord.utility.DiscordThreadUtility;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.service.strategycard.StrategyCardThreads;

@UtilityClass
public class CombatThreadNames {

    public static String of(
            Game game, Player player1, @Nullable Player player2, Tile tile, @Nullable String specialCombatSuffix) {
        boolean fog = game.isFowMode();
        return of(
                game.getName(),
                game.getRound(),
                tile.getPosition(),
                player1.getInRoundTurnCount(),
                fog,
                seatKey(player1, fog),
                player2 == null ? null : seatKey(player2, fog),
                specialCombatSuffix);
    }

    static String of(
            String gameName,
            int round,
            String position,
            int turnCount,
            boolean fog,
            String seat1Key,
            @Nullable String seat2Key,
            @Nullable String specialCombatSuffix) {
        StringBuilder sb = new StringBuilder();
        sb.append(gameName)
                .append(StrategyCardThreads.roundMarker(round))
                .append("-system-")
                .append(position)
                .append("-turn-")
                .append(turnCount)
                .append("-")
                .append(seat1Key);
        if (seat2Key != null) {
            sb.append("-vs-").append(seat2Key);
        }
        sb.append(specialCombatSuffix != null ? specialCombatSuffix : "");
        if (fog) {
            sb.append("-private");
        }
        return DiscordThreadUtility.fitThreadName(sb.toString());
    }

    private static String seatKey(Player player, boolean fog) {
        return fog ? player.getColor() : player.getFaction();
    }
}
