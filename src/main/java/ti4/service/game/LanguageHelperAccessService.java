package ti4.service.game;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.PermissionOverride;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.DiscordLanguageConstants;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;

@UtilityClass
public class LanguageHelperAccessService {

    private static final int SECONDS_FOR_OTHER_CHANNEL_EDITS_TO_FINISH = 5;

    public static void grant(Game game) {
        grantAfter(game, 0);
    }

    public static void grantAfterOtherChannelEdits(Game game) {
        grantAfter(game, SECONDS_FOR_OTHER_CHANNEL_EDITS_TO_FINISH);
    }

    private static void grantAfter(Game game, int seconds) {
        if (game.isFowMode()) return;
        Role helperRole = helperNeedingAccess(game.getGuild(), Lang.of(game));
        if (helperRole == null) return;

        List<Member> helpersOutsideGame = game.getGuild().getMembersWithRoles(helperRole).stream()
                .filter(helper -> game.getPlayer(helper.getId()) == null)
                .toList();
        for (TextChannel channel : channelsOf(game)) {
            channel.upsertPermissionOverride(helperRole)
                    .grant(Permission.VIEW_CHANNEL)
                    .queueAfter(seconds, TimeUnit.SECONDS, Consumers.nop(), BotLogger::catchRestError);
            for (Member helper : helpersOutsideGame) {
                channel.upsertPermissionOverride(helper)
                        .grant(Permission.MANAGE_THREADS)
                        .queueAfter(seconds, TimeUnit.SECONDS, Consumers.nop(), BotLogger::catchRestError);
            }
        }
    }

    public static void moveToCurrentLanguage(Game game) {
        SupportedLanguage current = Lang.of(game);
        Arrays.stream(SupportedLanguage.values())
                .filter(language -> language != current)
                .map(language -> helperNeedingAccess(game.getGuild(), language))
                .filter(Objects::nonNull)
                .forEach(helperRole -> revoke(game, helperRole));
        grant(game);
    }

    @Nullable
    static Role helperNeedingAccess(Guild guild, SupportedLanguage language) {
        DiscordLanguageConstants hub = DiscordLanguageConstants.of(language);
        return hub == null || hub == DiscordLanguageConstants.ENGLISH ? null : hub.helper(guild);
    }

    private static void revoke(Game game, Role helperRole) {
        for (TextChannel channel : channelsOf(game)) {
            PermissionOverride override = channel.getPermissionOverride(helperRole);
            if (override != null) override.delete().queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    private static List<TextChannel> channelsOf(Game game) {
        return Stream.of(game.getTableTalkChannel(), game.getMainGameChannel())
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }
}
