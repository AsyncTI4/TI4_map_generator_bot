package ti4.discord;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.entities.channel.attribute.ICategorizableChannel;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;

public record RecruitmentHub(
        String forumId,
        String helperId,
        String logId,
        Set<String> satelliteHelperIds,
        String chroniclesId,
        SupportedLanguage language) {
    static final String REPLACEMENTS_CHANNEL = "поиск-замены";
    public static final RecruitmentHub RUSSIAN = fromEnvironment(System.getenv());

    static RecruitmentHub fromEnvironment(Map<String, String> env) {
        return new RecruitmentHub(
                id(env, "FORUM"),
                id(env, "BOTHELPER_ROLE"),
                id(env, "BOTHELPER_LOG"),
                Stream.of(env.getOrDefault("TI4_RU_SATELLITE_HELPER_IDS", "").split(","))
                        .map(String::strip)
                        .map(RecruitmentHub::validId)
                        .filter(value -> !value.isEmpty())
                        .collect(Collectors.toUnmodifiableSet()),
                id(env, "CHRONICLES"),
                SupportedLanguage.RU);
    }

    private static String id(Map<String, String> env, String key) {
        String value = env.getOrDefault("TI4_RU_" + key + "_ID", "").strip();
        return validId(value);
    }

    private static String validId(String value) {
        if (!value.matches("[1-9][0-9]{0,18}")) return "";
        try {
            return Long.toString(Long.parseLong(value));
        } catch (NumberFormatException ignored) {
            return "";
        }
    }

    public boolean configured() {
        return !forumId.isEmpty()
                || !helperId.isEmpty()
                || !logId.isEmpty()
                || !chroniclesId.isEmpty()
                || !satelliteHelperIds.isEmpty();
    }

    private static boolean primary(Guild guild) {
        return guild != null && guild.equals(JdaService.guildPrimary);
    }

    public boolean contains(@Nullable Channel channel) {
        if (forumId.isEmpty() || !(channel instanceof GuildChannel local) || !primary(local.getGuild())) return false;
        Channel parent = channel instanceof ThreadChannel thread ? thread.getParentChannel() : channel;
        if (forumId.equals(parent.getId())) return true;
        if (!(parent instanceof ICategorizableChannel grouped)) return false;
        var forum = local.getGuild().getForumChannelById(forumId);
        return forum != null
                && forum.getParentCategory() != null
                && forum.getParentCategory().equals(grouped.getParentCategory());
    }

    public boolean isForum(ThreadChannel thread) {
        return primary(thread.getGuild())
                && !forumId.isEmpty()
                && forumId.equals(thread.getParentChannel().getId());
    }

    public boolean isHost(Guild guild) {
        return primary(guild) || (guild != null && JdaService.serversToCreateNewGamesOn.contains(guild));
    }

    public boolean supports(Game game) {
        return complete() && Lang.of(game) == language && isHost(game.getGuild());
    }

    @Nullable
    public Role helper(Guild guild) {
        if (!isHost(guild) || !complete()) return null;
        if (primary(guild)) return helperId.equals(guild.getId()) ? null : guild.getRoleById(helperId);
        return satelliteHelperIds.stream()
                .filter(id -> !id.equals(guild.getId()))
                .map(guild::getRoleById)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    public String helperLabel(Guild guild) {
        Role role = helper(guild);
        return role == null ? "@Bothelper" : "@" + role.getName().replace("`", "");
    }

    public boolean complete() {
        return Stream.of(forumId, helperId, logId, chroniclesId)
                        .filter(id -> !id.isEmpty())
                        .distinct()
                        .count()
                == 4;
    }

    @Nullable
    public TextChannel staffLog(Guild guild) {
        return primary(guild) && !logId.isEmpty() ? guild.getTextChannelById(logId) : null;
    }

    @Nullable
    public TextChannel chronicles(Guild guild) {
        return primary(guild) && !chroniclesId.isEmpty() ? guild.getTextChannelById(chroniclesId) : null;
    }

    @Nullable
    public GuildChannel replacements(Guild guild) {
        if (!primary(guild)) return null;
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

    public String replacementLink() {
        Guild guild = JdaService.guildPrimary;
        GuildChannel channel = replacements(guild);
        return channel == null
                ? helperLabel(guild)
                : "https://discord.com/channels/" + guild.getId() + "/" + channel.getId();
    }

    public boolean ready(Guild guild) {
        return primary(guild)
                && complete()
                && guild.getForumChannelById(forumId) != null
                && helper(guild) != null
                && staffLog(guild) != null
                && chronicles(guild) != null
                && replacements(guild) != null;
    }

    public boolean canLaunch(Member member, Channel channel) {
        return contains(channel) && hasHelperRole(member, JdaService.guildPrimary);
    }

    public boolean canRepair(Member member, Guild host, SupportedLanguage gameLanguage) {
        return gameLanguage == language && hasHelperRole(member, host);
    }

    private boolean hasHelperRole(Member member, Guild host) {
        if (member == null || host == null || !host.equals(member.getGuild())) return false;
        Role role = helper(host);
        return role != null && member.getRoles().contains(role);
    }

    public void reportGame(Msg message) {
        TextChannel log = staffLog(JdaService.guildPrimary);
        if (log != null)
            log.sendMessage(message.build(language))
                    .setAllowedMentions(Set.of())
                    .queue(null, BotLogger::catchRestError);
    }
}
