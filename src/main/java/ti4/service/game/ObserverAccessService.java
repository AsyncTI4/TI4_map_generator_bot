package ti4.service.game;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import org.apache.commons.lang3.Strings;
import org.apache.commons.lang3.function.Consumers;
import ti4.game.Game;
import ti4.logging.BotLogger;

@UtilityClass
public class ObserverAccessService {

    private static final List<Permission> OBSERVER_PERMISSIONS =
            List.of(Permission.VIEW_CHANNEL, Permission.MESSAGE_SEND);

    public static void grant(Game game, Member observer) {
        for (GuildChannel channel : channelsOf(game)) {
            channel.getPermissionContainer()
                    .upsertPermissionOverride(observer)
                    .grant(OBSERVER_PERMISSIONS)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    public static void resetToDefault(Game game, Member observer) {
        for (GuildChannel channel : channelsOf(game)) {
            channel.getPermissionContainer()
                    .upsertPermissionOverride(observer)
                    .clear(OBSERVER_PERMISSIONS)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    public static List<GuildChannel> channelsToReport(Game game) {
        if (!game.isFowMode()) return channelsOf(game);
        return sharedChannels(game).toList();
    }

    private static List<GuildChannel> channelsOf(Game game) {
        Guild guild = game.getGuild();
        Stream<GuildChannel> named =
                guild.getChannels().stream().filter(channel -> belongsToGame(channel.getName(), game.getName()));
        return Stream.concat(sharedChannels(game), named).distinct().toList();
    }

    private static Stream<GuildChannel> sharedChannels(Game game) {
        return Stream.<GuildChannel>of(game.getTableTalkChannel(), game.getMainGameChannel())
                .filter(Objects::nonNull)
                .distinct();
    }

    private static boolean belongsToGame(String channelName, String gameName) {
        return channelName.equalsIgnoreCase(gameName) || Strings.CI.startsWith(channelName, gameName + "-");
    }
}
