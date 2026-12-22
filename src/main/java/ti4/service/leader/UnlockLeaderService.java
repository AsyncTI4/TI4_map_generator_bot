package ti4.service.leader;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithLeadersHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.LeaderModel;
import ti4.service.emoji.LeaderEmojis;
import ti4.service.franken.FrankenAlternateTextService;
import ti4.service.info.CardsInfoService;

@UtilityClass
public class UnlockLeaderService {

    public static void unlockLeader(String leaderID, Game game, Player player) {
        Leader playerLeader = player.unsafeGetLeader(leaderID);
        if (playerLeader == null) {
            MessageHelper.sendMessageToChannel(getOutputChannel(game, player), "Leader " + leaderID + " not found");
            return;
        }
        LeaderModel leaderModel = playerLeader.getLeaderModel().orElse(null);
        String message;
        if (leaderModel != null) {
            message = Msg.of("leader.unlockLeader.unlockedType")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .with("type", leaderModel.getType())
                    .build(game);
        } else {
            message = Msg.of("leader.unlockLeader.unlocked")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .with("leader", Helper.getLeaderFullRepresentation(playerLeader))
                    .build(game);
        }
        unlockLeader(leaderID, game, player, message);
    }

    public static void unlockLeader(String leaderID, Game game, Player player, String message) {
        Leader playerLeader = player.unsafeGetLeader(leaderID);
        MessageChannel channel = getOutputChannel(game, player);

        if (playerLeader == null) {
            MessageHelper.sendMessageToChannel(channel, "Leader " + leaderID + " not found");
            return;
        }
        playerLeader.setLocked(false);

        if (Constants.COMMANDER.equals(playerLeader.getType())) {
            CommanderUnlockCheckService.checkAllPlayersInGame(game, "revenant");
        }

        LeaderModel leaderModel = playerLeader.getLeaderModel().orElse(null);
        boolean showFlavourText = Constants.VERBOSITY_VERBOSE.equals(game.getOutputVerbosity());

        if (leaderModel != null) {
            MessageHelper.sendMessageToChannelWithEmbed(
                    channel,
                    message,
                    FrankenAlternateTextService.getLeaderEmbed(
                            game, leaderModel, false, true, true, showFlavourText, game.isTwilightsFallMode()));
        } else {
            MessageHelper.sendMessageToChannel(
                    channel, LeaderEmojis.getLeaderEmoji(playerLeader).toString());
            MessageHelper.sendMessageToChannel(channel, message);
        }
        if (player.hasAbility("commanding_presence")) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", **Commanding Presence** allows you to gain 1 command token after unlocking "
                            + Helper.getLeaderFullRepresentation(playerLeader) + ".",
                    ButtonHelper.getGainCCButtons(player));
        }

        if (leaderID.contains("bentorcommander")) {
            MessageHelper.sendMessageToChannel(
                    channel,
                    player.getFactionEmoji() + ", your commodity value has been set to " + player.getCommoditiesTotal()
                            + ".");
        }

        if (leaderID.contains("naalucommander")) {
            CardsInfoService.sendVariousAdditionalButtons(game, player);
            MessageHelper.sendMessageToChannel(
                    channel,
                    Msg.of("leader.unlockLeader.naaluCommander")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
        }

        if ("xxchahero".equals(leaderID)) {
            MessageHelper.sendMessageToChannel(
                    channel,
                    Msg.of("leader.unlockLeader.xxchaHeroReminder")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("both", Arg.yesNo(game.getPhaseOfGame().contains("status")))
                            .build(game));
        }

        if ("veylorhero".equals(leaderID)) {
            game.setStoredValue("veylorHeroActive_" + player.getFaction(), "yes");
            MessageHelper.sendMessageToChannel(
                    game.getActionsChannel(),
                    game.getPing() + ", there will now be a third agenda each agenda phase. Congratulations "
                            + player.getRepresentationNoPing() + ", you are now the senate!");
        }

        if ("revenanthero".equals(leaderID)) {
            RevenantLeadersHandler.offerRevenantHeroChoices(game, player);
        }
        if ("verydithcommander".equals(leaderID)) {
            VerydithLeadersHandler.checkVerydithCommander(game);
        }

        if (playerLeader.isExhausted()) {
            MessageHelper.sendMessageToChannel(
                    channel, Msg.of("leader.leaderAlsoExhausted").build(game));
        }
    }

    private static MessageChannel getOutputChannel(Game game, Player player) {
        if (game.isFowMode()) {
            return player.getPrivateChannel();
        }
        return game.getMainGameChannel();
    }
}
