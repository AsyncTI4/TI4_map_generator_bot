package ti4.spring.service.statistics.matchmaking.queue;

import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.Channel;
import ti4.discord.DiscordLanguageConstants;
import ti4.discord.JdaService;
import ti4.i18n.SupportedLanguage;

public enum MatchmakingPool {
    EN,
    RU;

    public static MatchmakingPool of(Channel channel) {
        return DiscordLanguageConstants.RUSSIAN.contains(channel) ? RU : EN;
    }

    public SupportedLanguage language() {
        return this == RU ? SupportedLanguage.RU : SupportedLanguage.EN;
    }

    static List<MatchmakingPool> shared(List<List<String>> preferences, MatchmakingPool origin, boolean tigl) {
        return Arrays.stream(values())
                .filter(pool -> !tigl || pool == EN)
                .filter(pool -> preferences.stream()
                        .allMatch(tags -> tags.isEmpty()
                                ? pool == origin
                                : tags.contains(pool.language().tag())))
                .toList();
    }

    public static List<MatchmakingPool> available() {
        return DiscordLanguageConstants.RUSSIAN.ready(JdaService.guildPrimary) ? List.of(EN, RU) : List.of(EN);
    }

    @Nullable
    Guild guild() {
        return available().contains(this) ? JdaService.guildPrimary : null;
    }
}
