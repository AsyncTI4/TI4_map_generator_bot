package ti4.discord;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.entities.channel.attribute.ICategorizableChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ForumChannel;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;

public enum RecruitmentHub {
    RUSSIAN;

    private static final String FORUM = "создание-игр";
    private static final String PRIVATE_FORUM = "создание-закрытых-игр";
    private static final String PRIMARY_HELPER_ID = "1585327334129405963";
    public static final String SATELLITE_HELPER = "Помощник бота";
    private static final String STAFF_LOG = "журнал-обращений";
    private static final String CHRONICLES = "летопись-партий";
    static final String REPLACEMENTS_CHANNEL = "поиск-замены";

    public SupportedLanguage language() {
        return SupportedLanguage.RU;
    }

    @Nullable
    private static <T> T unique(List<T> matches) {
        return matches.size() == 1 ? matches.getFirst() : null;
    }

    @Nullable
    public ForumChannel forum(Guild guild) {
        return primary(guild) ? unique(guild.getForumChannelsByName(FORUM, true)) : null;
    }

    public boolean configured() {
        Guild guild = JdaService.guildPrimary;
        return guild != null
                && (guild.getRoleById(PRIMARY_HELPER_ID) != null
                        || !guild.getForumChannelsByName(FORUM, true).isEmpty());
    }

    private static boolean primary(Guild guild) {
        return guild != null && guild.equals(JdaService.guildPrimary);
    }

    public boolean contains(@Nullable Channel channel) {
        if (!(channel instanceof GuildChannel local) || !primary(local.getGuild())) return false;
        Channel parent = channel instanceof ThreadChannel thread ? thread.getParentChannel() : channel;
        return local.getGuild().getForumChannelsByName(FORUM, true).stream()
                .anyMatch(forum -> forum.getId().equals(parent.getId())
                        || (parent instanceof ICategorizableChannel grouped
                                && forum.getParentCategory() != null
                                && forum.getParentCategory().equals(grouped.getParentCategory())));
    }

    public boolean isForum(ThreadChannel thread) {
        ForumChannel forum = forum(thread.getGuild());
        return forum != null && forum.getId().equals(thread.getParentChannel().getId());
    }

    public boolean isSignupForum(ThreadChannel thread) {
        return isForum(thread) || isPrivateForum(thread);
    }

    public boolean isPrivateForum(ThreadChannel thread) {
        return contains(thread)
                && PRIVATE_FORUM.equalsIgnoreCase(thread.getParentChannel().getName());
    }

    public boolean isHost(Guild guild) {
        return primary(guild) || (guild != null && JdaService.serversToCreateNewGamesOn.contains(guild));
    }

    public boolean supports(Game game) {
        return Lang.of(game) == language() && isHost(game.getGuild());
    }

    @Nullable
    public Role helper(Guild guild) {
        if (!isHost(guild)) return null;
        if (primary(guild)) return guild.getRoleById(PRIMARY_HELPER_ID);
        Role role = unique(guild.getRolesByName(SATELLITE_HELPER, false));
        return role == null || role.isManaged() || role.isPublicRole() ? null : role;
    }

    public String helperLabel(Guild guild) {
        Role role = helper(guild);
        return role == null ? "@Bothelper" : "@" + role.getName().replace("`", "");
    }

    @Nullable
    public TextChannel staffLog(Guild guild) {
        return primary(guild) ? unique(guild.getTextChannelsByName(STAFF_LOG, true)) : null;
    }

    @Nullable
    public TextChannel chronicles(Guild guild) {
        return primary(guild) ? unique(guild.getTextChannelsByName(CHRONICLES, true)) : null;
    }

    @Nullable
    public GuildChannel replacements(Guild guild) {
        if (!primary(guild)) return null;
        var matches = Stream.concat(
                        guild.getTextChannelsByName(REPLACEMENTS_CHANNEL, true).stream(),
                        guild.getForumChannelsByName(REPLACEMENTS_CHANNEL, true).stream())
                .toList();
        return unique(matches);
    }

    public String replacementLink() {
        Guild guild = JdaService.guildPrimary;
        GuildChannel channel = replacements(guild);
        return channel == null
                ? helperLabel(guild)
                : "https://discord.com/channels/" + guild.getId() + "/" + channel.getId();
    }

    public boolean ready(Guild guild) {
        ForumChannel recruitment = forum(guild);
        return recruitment != null
                && recruitment.getParentCategory() != null
                && helper(guild) != null
                && staffLog(guild) != null
                && chronicles(guild) != null
                && replacements(guild) != null;
    }

    public boolean canLaunch(Member member, Channel channel) {
        return ready(JdaService.guildPrimary) && contains(channel) && hasHelperRole(member, JdaService.guildPrimary);
    }

    public boolean canRepair(Member member, Guild host, SupportedLanguage gameLanguage) {
        return gameLanguage == language() && hasHelperRole(member, host);
    }

    public boolean isPrimaryHelper(User user) {
        Guild guild = JdaService.guildPrimary;
        return guild != null && hasHelperRole(guild.getMember(user), guild);
    }

    private boolean hasHelperRole(Member member, Guild host) {
        if (member == null || host == null || !host.equals(member.getGuild())) return false;
        Role role = helper(host);
        return role != null && member.getRoles().contains(role);
    }

    public void reportGame(Msg message) {
        TextChannel log = staffLog(JdaService.guildPrimary);
        if (log != null)
            log.sendMessage(message.build(language()))
                    .setAllowedMentions(Set.of())
                    .queue(null, BotLogger::catchRestError);
    }
}
