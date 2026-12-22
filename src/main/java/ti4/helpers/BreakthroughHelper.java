package ti4.helpers;

import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.leader.UnlockLeaderService;

public final class BreakthroughHelper {

    public static void resolveYinBreakthroughAbility(Game game, Player player) {
        String leaderID = UnusedCommanderHelper.getUnusedCommander(game);
        if (leaderID == null || leaderID.isBlank()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.yinAscendant.none")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .build(game));
            return;
        }
        player.addLeader(leaderID);
        game.addFakeCommander(leaderID);
        UnlockLeaderService.unlockLeader(
                leaderID,
                game,
                player,
                Msg.of("common.yinAscendant.gained")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("breakthrough", Arg.model(ModelType.BREAKTHROUGH, "yinbt"))
                        .with("leader", Arg.raw(Mapper.getLeader(leaderID).localizedName(Lang.of(game))))
                        .build(game));
    }
}
