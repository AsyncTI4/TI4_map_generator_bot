package ti4.service.actioncard;

import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.FoWHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
public class LieInWaitService {

    private static final String LIE_IN_WAIT_ID = "lieinwait";

    public static void check(Player p1, Player p2, Game game) {
        for (Player p3 : game.getRealPlayers()) {
            if (p3 == p1 || p3 == p2 || !p3.getPlayableActionCards().contains(LIE_IN_WAIT_ID)) {
                continue;
            }
            Set<Player> neighbours = p3.getAbilityNeighbours();
            if (!neighbours.contains(p1) || !neighbours.contains(p2)) {
                continue;
            }
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    p3,
                    Msg.of("ac.lieInWait.reminder")
                            .with("player", Arg.player(p3, PlayerForm.REPRESENTATION))
                            .with(
                                    "first",
                                    Arg.raw(FoWHelper.identityOrColorIfCanSeeStats(
                                            game, p1, p3, p1.getRepresentationNoPing())))
                            .with(
                                    "second",
                                    Arg.raw(FoWHelper.identityOrColorIfCanSeeStats(
                                            game, p2, p3, p2.getRepresentationNoPing()))));
        }
    }
}
