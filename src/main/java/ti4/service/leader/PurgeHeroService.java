package ti4.service.leader;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.LeaderModel;
import ti4.service.franken.FrankenAlternateTextService;

@UtilityClass
public class PurgeHeroService {

    public static void purgeHeroPreamble(
            ButtonInteractionEvent event, Player player, Game game, String heroId, String heroTitle) {
        if (heroId.contains("redcreuss") && player.hasLeaderUnlocked("crimsonhero")) {
            heroId = "crimsonhero";
        }
        Leader playerLeader = player.unsafeGetLeader(heroId);
        LeaderModel leaderModel = playerLeader.getLeaderModel().orElse(null);
        boolean showFlavourText = Constants.VERBOSITY_VERBOSE.equals(game.getOutputVerbosity());
        if (leaderModel != null) {
            MessageHelper.sendMessageToChannelWithEmbed(
                    player.getCorrectChannel(),
                    playingMessage(game, player, heroTitle),
                    FrankenAlternateTextService.getLeaderEmbed(
                            game, leaderModel, false, true, true, showFlavourText, game.isTwilightsFallMode()));
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    playingMessage(game, player, heroTitle) + "\n"
                            + Helper.getLeaderFullRepresentation(playerLeader, Lang.of(game)));
        }
        boolean purged = PlayHeroService.removeLeader(game, player, playerLeader);
        if (purged) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("leader.purgeHero.purged").with("hero", heroTitle).build(game));
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("leader.purgeHero.failed").with("hero", heroTitle).build(game));
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    private static String playingMessage(Game game, Player player, String heroTitle) {
        return Msg.of("leader.purgeHero.playing")
                .withPlayer(player)
                .with("hero", heroTitle)
                .build(game);
    }
}
