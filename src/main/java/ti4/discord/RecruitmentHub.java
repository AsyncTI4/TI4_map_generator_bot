package ti4.discord;

import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import ti4.discord.utility.DiscordRoleUtility;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;

public record RecruitmentHub(
        String guildId,
        String forumId,
        String helperId,
        String logId,
        String archiveId,
        String chroniclesId,
        SupportedLanguage language) {
    static final String REPLACEMENTS_CHANNEL = "поиск-замены";
    public static final RecruitmentHub RUSSIAN = fromEnvironment(System.getenv());

    static RecruitmentHub fromEnvironment(Map<String, String> env) {
        return new RecruitmentHub(
                id(env, "GUILD"),
                id(env, "FORUM"),
                id(env, "BOTHELPER_ROLE"),
                id(env, "BOTHELPER_LOG"),
                id(env, "ARCHIVE_CATEGORY"),
                id(env, "CHRONICLES"),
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

    public boolean complete() {
        return Stream.of(guildId, forumId, helperId, logId, archiveId, chroniclesId)
                        .filter(id -> !id.isEmpty())
                        .distinct()
                        .count()
                == 6;
    }

    @Nullable
    public TextChannel staffLog(Guild guild) {
        return owns(guild) && !logId.isEmpty() ? guild.getTextChannelById(logId) : null;
    }

    @Nullable
    public TextChannel chronicles(Guild guild) {
        return owns(guild) && !chroniclesId.isEmpty() ? guild.getTextChannelById(chroniclesId) : null;
    }

    @Nullable
    public Category archive(Guild guild) {
        if (!owns(guild))
            return guild.getCategoriesByName("The in-limbo PBD Archive", true).stream()
                    .findFirst()
                    .orElse(null);
        return archiveId.isEmpty() ? null : guild.getCategoryById(archiveId);
    }

    @Nullable
    public GuildChannel replacements(Guild guild) {
        if (!owns(guild)) return null;
        var matches = Stream.concat(
                        guild.getTextChannelsByName(REPLACEMENTS_CHANNEL, true).stream(),
                        guild.getForumChannelsByName(REPLACEMENTS_CHANNEL, true).stream())
                .toList();
        if (matches.size() != 1) return null;
        GuildChannel channel = matches.getFirst();
        return forumId.equals(channel.getId()) || logId.equals(channel.getId()) || chroniclesId.equals(channel.getId())
                ? null
                : channel;
    }

    public String replacementLink(Guild guild) {
        GuildChannel channel = replacements(guild);
        return channel == null ? helperLabel(guild) : "https://discord.com/channels/" + guildId + "/" + channel.getId();
    }

    public boolean ready(Guild guild) {
        return owns(guild)
                && complete()
                && guild.getForumChannelById(forumId) != null
                && helper(guild) != null
                && staffLog(guild) != null
                && archive(guild) != null
                && chronicles(guild) != null
                && replacements(guild) != null;
    }

    public boolean canRepair(@Nullable Member member, @Nullable Guild target) {
        if (member == null || !owns(target) || !owns(member.getGuild())) return false;
        Role role = helper(target);
        return role != null && member.getRoles().contains(role);
    }

    @Nullable
    public TextChannel moderationLog(Guild source, String primaryChannel) {
        if (owns(source)) return staffLog(source);
        return JdaService.guildPrimary.getTextChannelsByName(primaryChannel, true).stream()
                .findFirst()
                .orElse(null);
    }

    public void reportGame(Guild guild, Msg message) {
        TextChannel log = staffLog(guild);
        if (log != null)
            log.sendMessage(message.build(language))
                    .setAllowedMentions(Set.of())
                    .queue(null, BotLogger::catchRestError);
    }
}
