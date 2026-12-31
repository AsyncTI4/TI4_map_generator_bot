package ti4.helpers;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.MessageEmbed;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;
import ti4.service.fow.GMService;

@UtilityClass
public class ObjectiveHelper {

    public void secondHalfOfPeakStage1(Game game, Player player, int loc) {
        String obj = game.peekAtStage1(loc, player);
        PublicObjectiveModel po = Mapper.getPublicObjective(obj);
        if (po != null) {
            MessageEmbed embed = po.getRepresentationEmbed(Lang.of(game));
            String msg = Msg.of("common.peek.objectiveAtLocation")
                    .withPlayer(player, PlayerForm.UNFOGGED)
                    .with("stage", "1")
                    .with("location", loc)
                    .build(game);
            MessageHelper.sendMessageToChannelWithEmbed(player.getCardsInfoThread(), msg, embed);
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("common.couldNotFindObjectiveLocation").build(game));
        }
        report(game, player, "1", loc);
    }

    public void secondHalfOfPeakStage2(Game game, Player player, int loc) {
        String obj = game.peekAtStage2(loc, player);
        PublicObjectiveModel po = Mapper.getPublicObjective(obj);
        if (po != null) {
            MessageEmbed embed = po.getRepresentationEmbed(Lang.of(game));
            String msg = Msg.of("common.peek.objectiveAtLocation")
                    .withPlayer(player, PlayerForm.UNFOGGED)
                    .with("stage", "2")
                    .with("location", loc)
                    .build(game);
            MessageHelper.sendMessageToChannelWithEmbed(player.getCardsInfoThread(), msg, embed);
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("common.couldNotFindObjectiveLocation").build(game));
        }
        report(game, player, "2", loc);
    }

    private void report(Game game, Player peeker, String stage, int loc) {
        String msg = Msg.of("common.peek.objectiveReport")
                .withPlayer(peeker, PlayerForm.UNFOGGED_NO_PING)
                .with("stage", stage)
                .with("location", loc)
                .build(game);
        if (game.isFowMode()) {
            GMService.logActivity(game, msg, false);
        } else {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), msg);
        }
    }
}
