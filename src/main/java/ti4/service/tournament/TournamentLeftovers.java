package ti4.service.tournament;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Guild;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.game.Game;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.logging.BotLogger;
import ti4.spring.service.tournament.Tournament;
import ti4.spring.service.tournament.TournamentEntry;

@UtilityClass
class TournamentLeftovers {

    static boolean isLeftover(Tournament tournament, String gameName, List<TournamentEntry> group) {
        if (gameName.equalsIgnoreCase(tournament.getSetupSourceGame())) return false;
        try {
            ManagedGame managedGame = GameManager.getManagedGame(gameName);
            if (managedGame == null) return false;
            Game game = managedGame.getGame();
            return game != null && isUnstartedAttempt(game, userIds(group));
        } catch (RuntimeException e) {
            BotLogger.warning("Could not check whether " + gameName + " is left over from a failed attempt", e);
            return false;
        }
    }

    static boolean isUnstartedAttempt(Game game, Collection<String> groupUserIds) {
        Set<String> playerIds = game.getPlayerIDs();
        return game.getRound() <= 1
                && game.getRealPlayers().isEmpty()
                && playerIds.size() == 1
                && groupUserIds.containsAll(playerIds)
                && hasNoChannel(game.getMainChannelID())
                && hasNoChannel(game.getTableTalkChannelID());
    }

    static void remove(Guild guild, String gameName) {
        if (!GameManager.delete(gameName)) {
            BotLogger.warning("Could not delete the unfinished tournament game " + gameName);
        }
        guild.getRolesByName(gameName, false)
                .forEach(role -> role.delete().queue(Consumers.nop(), BotLogger::catchRestError));
        guild.getTextChannels().stream()
                .filter(channel -> channel.getName().startsWith(gameName + "-"))
                .forEach(channel -> channel.delete().queue(Consumers.nop(), BotLogger::catchRestError));
    }

    private static boolean hasNoChannel(String channelId) {
        return StringUtils.isBlank(channelId) || "null".equals(channelId);
    }

    private static Set<String> userIds(List<TournamentEntry> group) {
        return group.stream().map(TournamentEntry::getUserId).collect(Collectors.toSet());
    }
}
