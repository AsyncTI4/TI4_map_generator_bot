package ti4.service.leader;

import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.ButtonHelperAbilities;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
public class RefreshLeaderService {

    public static void refreshLeader(Player player, Leader playerLeader, Game game) {
        int tgCount = playerLeader.getTgCount();
        playerLeader.setExhausted(false);
        if (tgCount > 0) {
            int tg = player.getTg();
            tg += tgCount;
            player.setTg(tg);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("leader.artuno.tradeGoodsOnReady")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("count", tgCount)
                            .with("before", tg - tgCount)
                            .with("after", tg)
                            .with("agent", playerLeader.getId())
                            .with("name", Arg.model(ModelType.LEADER, playerLeader.getId())),
                    game);
            ButtonHelperAbilities.pillageCheck(player, game);
            playerLeader.setTgCount(0);
        }
    }
}
