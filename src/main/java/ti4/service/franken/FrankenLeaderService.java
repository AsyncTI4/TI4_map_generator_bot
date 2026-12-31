package ti4.service.franken;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.message.MessageHelper;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.service.VeiledHeartService;
import ti4.service.leader.HeroUnlockCheckService;

@UtilityClass
public class FrankenLeaderService {

    public static void addLeaders(GenericInteractionCreateEvent event, Player player, List<String> leaderIDs) {
        if (player.getGame().isVeiledHeartMode()) {
            for (String leader : leaderIDs) {
                VeiledHeartService.addVeiledCard(player, leader);
            }
            String msg = "Added veiled cards. Refresh your `#cards-info` thread to find buttons to reveal them.";
            MessageHelper.sendEphemeralMessageToEventChannel(event, msg);
            return;
        }

        StringBuilder sb = new StringBuilder(player.getRepresentation()).append(" added leaders:\n");
        Boolean fakeCommanders = false;
        if (event instanceof SlashCommandInteractionEvent slash) {
            fakeCommanders = slash.getOption(Constants.FAKE_COMMANDERS, OptionMapping::getAsBoolean);
        }
        for (String leaderID : leaderIDs) {
            sb.append(getAddLeaderText(player, leaderID));
            player.addLeader(leaderID);
            LeaderModel leaderModel = Mapper.getLeader(leaderID);
            if ("hero".equals(leaderModel.getType())) {
                HeroUnlockCheckService.checkIfHeroUnlocked(player.getGame(), player);
            }
            if (fakeCommanders != null && fakeCommanders) {
                player.getGame().addFakeCommander(leaderID);
                player.getLeader(leaderID).ifPresent(leader -> leader.setLocked(false));
            }
        }
        MessageHelper.sendEphemeralMessageToEventChannel(event, sb.toString());
    }

    public static String getAddLeaderText(Player player, String leaderID) {
        StringBuilder sb = new StringBuilder();
        if (player.hasLeader(leaderID)) {
            sb.append("> ").append(leaderID).append(" (player had this leader)");
        } else {
            Leader leader = new Leader(leaderID);
            LeaderModel leaderModel = Mapper.getLeader(leaderID);
            sb.append("> ")
                    .append(FrankenAlternateTextService.getRepresentationWithAlternateText(
                            player.getGame(),
                            FrankenAlternateTextService.getLeaderCategory(leaderModel),
                            leaderID,
                            leaderModel.getNameRepresentation(),
                            Helper.getLeaderFullRepresentation(leader, Lang.of(player))));
        }
        sb.append('\n');
        return sb.toString();
    }

    public static void removeLeaders(GenericInteractionCreateEvent event, Player player, List<String> leaderIDs) {
        StringBuilder sb = new StringBuilder(player.getRepresentation()).append(" removed leaders:\n");
        Game game = player.getGame();
        for (String leaderID : leaderIDs) {
            if (player.getGame().isVeiledHeartMode()) {
                VeiledHeartService.removeVeiledCard(player, leaderID);
                sb.append("> veiled ").append(Helper.getLeaderFullRepresentation(new Leader(leaderID), Lang.of(game)));
            } else {
                if (!player.hasLeader(leaderID)) {
                    sb.append("> ").append(leaderID).append(" (player did not have this leader)");
                } else {
                    Leader leader = new Leader(leaderID);
                    sb.append("> ").append(Helper.getLeaderFullRepresentation(leader, Lang.of(game)));
                }
                sb.append('\n');
                player.removeLeader(leaderID);
                game.setStoredValue(
                        "savedParadigms",
                        game.getStoredValue("savedParadigms")
                                .replace(leaderID, "")
                                .replace("__", "_"));
            }
        }
        MessageHelper.sendEphemeralMessageToEventChannel(event, sb.toString());
    }
}
