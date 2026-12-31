package ti4.service.async;

import java.util.Arrays;
import java.util.Objects;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import ti4.discord.DiscordLanguageConstants;
import ti4.discord.JdaService;
import ti4.game.persistence.GameManager;
import ti4.message.MessageHelper;
import ti4.spring.service.statistics.UserGameInfoService;

@UtilityClass
public class LfgPingService {

    public static boolean handle(MessageReceivedEvent event) {
        Message message = event.getMessage();
        if (!pingsAnyLfgRole(message)) return false;
        boolean inThread = event.getChannel() instanceof ThreadChannel;
        if (!inThread && looksLikeSpam(message)) {
            BanCleanupService.banSpamAccount(event, event.getAuthor());
            return true;
        }
        return inThread && copyToPingsChannel(message);
    }

    private static boolean pingsAnyLfgRole(Message message) {
        return Arrays.stream(DiscordLanguageConstants.values())
                .map(hub -> hub.lfgRole(message.getGuild()))
                .filter(Objects::nonNull)
                .anyMatch(role -> pings(message, role));
    }

    private static boolean pings(Message message, Role role) {
        return message.getMentions().getRoles().contains(role);
    }

    private static boolean looksLikeSpam(Message message) {
        return !message.getAttachments().isEmpty()
                && !UserGameInfoService.hasSeatInAnUnabandonedGame(
                        GameManager.getManagedPlayer(message.getAuthor().getId()));
    }

    private static boolean copyToPingsChannel(Message message) {
        boolean russian = DiscordLanguageConstants.RUSSIAN.contains(message.getChannel());
        DiscordLanguageConstants hub = russian ? DiscordLanguageConstants.RUSSIAN : DiscordLanguageConstants.ENGLISH;
        Role role = hub.lfgRole(message.getGuild());
        if (role == null || !pings(message, role)) return false;

        TextChannel pingsChannel = hub.lfgPings(JdaService.guildPrimary);
        if (pingsChannel != null) {
            String explanation = russian
                    ? " "
                    : " this game is looking for more members (it's old if it has -launched [FULL] in its title) ";
            MessageHelper.sendMessageToChannel(pingsChannel, role.getAsMention() + explanation + message.getJumpUrl());
        }
        return true;
    }
}
