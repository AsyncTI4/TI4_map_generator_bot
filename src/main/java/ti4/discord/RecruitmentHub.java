package ti4.discord;

import java.util.Map;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import ti4.discord.utility.DiscordRoleUtility;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;

public record RecruitmentHub(
        String guildId, String forumId, String helperId, String logId, SupportedLanguage language) {
    public static final RecruitmentHub RUSSIAN = fromEnvironment(System.getenv());

    static RecruitmentHub fromEnvironment(Map<String, String> env) {
        return new RecruitmentHub(
                id(env, "GUILD"),
                id(env, "FORUM"),
                id(env, "BOTHELPER_ROLE"),
                id(env, "BOTHELPER_LOG"),
                SupportedLanguage.RU);
    }

    private static String id(Map<String, String> env, String key) {
        String value = env.getOrDefault("TI4_RU_" + key + "_ID", "").strip();
        if (!value.matches("[1-9][0-9]{0,18}")) return "";
        try {
            return Long.toString(Long.parseLong(value));
        } catch (NumberFormatException ignored) {
            return "";
        }
    }

    public boolean owns(@Nullable Guild guild) {
        return !guildId.isEmpty() && guild != null && guildId.equals(guild.getId());
    }

    public boolean contains(@Nullable Channel channel) {
        return channel instanceof GuildChannel local && owns(local.getGuild());
    }

    public boolean isForum(ThreadChannel thread) {
        return owns(thread.getGuild())
                && !forumId.isEmpty()
                && forumId.equals(thread.getParentChannel().getId());
    }

    @Nullable
    public Role helper(Guild guild) {
        if (!owns(guild)) return DiscordRoleUtility.getRole("Bothelper", guild);
        if (helperId.isEmpty() || helperId.equals(guildId)) return null;
        return guild.getRoleById(helperId);
    }

    public String helperLabel(Guild guild) {
        if (!owns(guild)) return "@Bothelper";
        Role role = helper(guild);
        return role == null ? "support" : "@" + role.getName().replace("`", "");
    }

    public void validate(Guild guild) {
        if (forumId.isEmpty() || guild.getForumChannelById(forumId) == null)
            BotLogger.warning("Russian recruitment forum missing");
        if (helper(guild) == null) BotLogger.warning("Russian Bothelper role missing");
        if (logId.isEmpty() || guild.getTextChannelById(logId) == null)
            BotLogger.warning("Russian Bothelper log missing");
    }
}
