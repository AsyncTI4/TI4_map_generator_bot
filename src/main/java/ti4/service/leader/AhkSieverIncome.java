package ti4.service.leader;

import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;

@UtilityClass
public class AhkSieverIncome {

    private static final String BUTTON_MARKER = "_ahkSiever";

    public static String buttonIdSuffix(Tile tile) {
        return "_" + tile.getPosition() + BUTTON_MARKER;
    }

    public static boolean isFromAhkSiever(String buttonId) {
        return buttonId.endsWith(BUTTON_MARKER);
    }

    public static void recordGained(Player player, int commodities) {
        player.setAhkSieverCommoditiesGained(player.getAhkSieverCommoditiesGained() + commodities);
    }

    public static void recordConverted(Player player, int commodities) {
        player.setAhkSieverCommoditiesConverted(player.getAhkSieverCommoditiesConverted() + commodities);
    }

    public static String totalNote(Game game, Player player) {
        return Msg.of("leader.teCommanders.ahkSiever.total")
                .withPlayer(player, PlayerForm.FACTION_EMOJI)
                .with("gained", player.getAhkSieverCommoditiesGained())
                .with("converted", player.getAhkSieverCommoditiesConverted())
                .with("hasConverted", Arg.yesNo(player.getAhkSieverCommoditiesConverted() > 0))
                .build(game);
    }
}
