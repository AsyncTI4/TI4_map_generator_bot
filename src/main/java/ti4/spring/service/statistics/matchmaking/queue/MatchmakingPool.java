package ti4.spring.service.statistics.matchmaking.queue;

import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.Channel;
import ti4.discord.JdaService;
import ti4.discord.RecruitmentHub;
import ti4.i18n.SupportedLanguage;

public enum MatchmakingPool {
    EN,
    RU;

    public static MatchmakingPool of(Channel channel) {
        return RecruitmentHub.RUSSIAN.contains(channel) ? RU : EN;
    }

    public SupportedLanguage language() {
        return this == RU ? SupportedLanguage.RU : SupportedLanguage.EN;
    }

    @Nullable
    Guild guild() {
        Guild guild = JdaService.guildPrimary;
        return this == EN || RecruitmentHub.RUSSIAN.ready(guild) ? guild : null;
    }
}
