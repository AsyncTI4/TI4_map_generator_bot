package ti4.spring.service.statistics.matchmaking.queue;

import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.Guild;
import ti4.discord.JdaService;
import ti4.discord.RecruitmentHub;
import ti4.i18n.SupportedLanguage;

public enum MatchmakingPool {
    EN,
    RU;

    public static MatchmakingPool of(Guild guild) {
        return RecruitmentHub.RUSSIAN.owns(guild) ? RU : EN;
    }

    public SupportedLanguage language() {
        return this == RU ? SupportedLanguage.RU : SupportedLanguage.EN;
    }

    @Nullable
    Guild guild() {
        if (this == EN) return JdaService.guildPrimary;
        var hub = RecruitmentHub.RUSSIAN;
        if (!hub.complete() || JdaService.jda == null) return null;
        Guild guild = JdaService.jda.getGuildById(hub.guildId());
        return hub.ready(guild) ? guild : null;
    }
}
