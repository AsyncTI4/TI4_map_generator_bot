package ti4.discord;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.Builder;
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
import ti4.discord.utility.DiscordRoleUtility;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;

public enum DiscordLanguageConstants {
    ENGLISH(
            SupportedLanguage.EN,
            Names.builder()
                    .forum("making-new-games")
                    .privateForum("making-private-games")
                    .primaryHelperId("1166011604488425482")
                    .helper("Bothelper")
                    .staffLog("bothelper-ping-log")
                    .chronicles("the-pbd-chronicles")
                    .rules("ti4-rules")
                    .lfgRole("LFG")
                    .lfgPings("lfg-pings")
                    .actionsChannelSuffix("-actions")
                    .build(),
            ThreadNames.builder()
                    .botMapSuffix("-bot-map-updates")
                    .cardsInfoPrefix("Cards Info-")
                    .draftBagPrefix("Draft Bag-")
                    .fogDraftBagInfix("-bag-info-")
                    .draftedComponents("Drafted Components")
                    .undoLogSuffix("-undo-log")
                    .newPlayers("Info for Players new to AsyncTI4")
                    .round("-round-")
                    .system("-system-")
                    .turn("-turn-")
                    .versus("-vs-")
                    .benediction("-benediction")
                    .statusSummaries("Status Summaries")
                    .activityLogSuffix("-activity-log")
                    .fogSetupInfix("-setup-")
                    .fogInbox("Inbox")
                    .fogCommsSuffix("-comms")
                    .build()),
    RUSSIAN(
            SupportedLanguage.RU,
            Names.builder()
                    .forum("создание-игр")
                    .privateForum("создание-закрытых-игр")
                    .primaryHelperId("1585327334129405963")
                    .helper("Помощник бота")
                    .staffLog("журнал-обращений")
                    .chronicles("летопись-партий")
                    .rules("вопросы-по-правилам")
                    .lfgRole("Ищу партию")
                    .lfgPings("поиск-игроков")
                    .actionsChannelSuffix("-действия")
                    .replacements("поиск-замены")
                    .build(),
            ThreadNames.builder()
                    .botMapSuffix("-снимки-карты")
                    .cardsInfoPrefix("Сведения о картах-")
                    .draftBagPrefix("Мешок драфта-")
                    .fogDraftBagInfix("-мешок-драфта-")
                    .draftedComponents("Выбранные компоненты")
                    .undoLogSuffix("-журнал-отмен")
                    .newPlayers("Новым игрокам AsyncTI4")
                    .round("-раунд-")
                    .system("-система-")
                    .turn("-ход-")
                    .versus("-против-")
                    .benediction("-благословление")
                    .statusSummaries("Сводки фазы статуса")
                    .activityLogSuffix("-журнал-событий")
                    .fogSetupInfix("-подготовка-")
                    .fogInbox("Входящие")
                    .fogCommsSuffix("-связь")
                    .build());

    @Builder
    public record Names(
            String forum,
            String privateForum,
            String primaryHelperId,
            String helper,
            String staffLog,
            String chronicles,
            String rules,
            String lfgRole,
            String lfgPings,
            String actionsChannelSuffix,
            @Nullable String replacements) {}

    @Builder
    public record ThreadNames(
            String botMapSuffix,
            String cardsInfoPrefix,
            String draftBagPrefix,
            String fogDraftBagInfix,
            String draftedComponents,
            String undoLogSuffix,
            String newPlayers,
            String round,
            String system,
            String turn,
            String versus,
            String benediction,
            String statusSummaries,
            String activityLogSuffix,
            String fogSetupInfix,
            String fogInbox,
            String fogCommsSuffix) {}

    private final SupportedLanguage language;
    private final Names names;
    private final ThreadNames threadNames;

    DiscordLanguageConstants(SupportedLanguage language, Names names, ThreadNames threadNames) {
        this.language = language;
        this.names = names;
        this.threadNames = threadNames;
    }

    @Nullable
    public static DiscordLanguageConstants of(SupportedLanguage language) {
        return Arrays.stream(values())
                .filter(hub -> hub.language == language)
                .findFirst()
                .orElse(null);
    }

    public static DiscordLanguageConstants orEnglish(SupportedLanguage language) {
        DiscordLanguageConstants constants = of(language);
        return constants == null ? ENGLISH : constants;
    }

    public ThreadNames threadNames() {
        return threadNames;
    }

    public Names names() {
        return names;
    }

    public SupportedLanguage language() {
        return language;
    }

    @Nullable
    private static <T> T unique(List<T> matches) {
        return matches.size() == 1 ? matches.getFirst() : null;
    }

    @Nullable
    public ForumChannel forum(Guild guild) {
        return primary(guild) ? unique(guild.getForumChannelsByName(names.forum(), true)) : null;
    }

    public boolean configured() {
        Guild guild = JdaService.guildPrimary;
        return guild != null
                && (guild.getRoleById(names.primaryHelperId()) != null
                        || !guild.getForumChannelsByName(names.forum(), true).isEmpty());
    }

    private static boolean primary(Guild guild) {
        return guild != null && guild.equals(JdaService.guildPrimary);
    }

    public boolean contains(@Nullable Channel channel) {
        if (!(channel instanceof GuildChannel local) || !primary(local.getGuild())) return false;
        Channel parent = channel instanceof ThreadChannel thread ? thread.getParentChannel() : channel;
        return local.getGuild().getForumChannelsByName(names.forum(), true).stream()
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
                && names.privateForum()
                        .equalsIgnoreCase(thread.getParentChannel().getName());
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
        if (primary(guild)) return guild.getRoleById(names.primaryHelperId());
        Role role = unique(guild.getRolesByName(names.helper(), false));
        return role == null || role.isManaged() || role.isPublicRole() ? null : role;
    }

    public String helperLabel(Guild guild) {
        Role role = helper(guild);
        return role == null ? "@Bothelper" : "@" + role.getName().replace("`", "");
    }

    @Nullable
    public TextChannel staffLog(Guild guild) {
        return primary(guild) ? unique(guild.getTextChannelsByName(names.staffLog(), true)) : null;
    }

    @Nullable
    public TextChannel chronicles(Guild guild) {
        return primary(guild) ? unique(guild.getTextChannelsByName(names.chronicles(), true)) : null;
    }

    @Nullable
    public TextChannel rulesQuestions(Guild guild) {
        return primary(guild) ? unique(guild.getTextChannelsByName(names.rules(), true)) : null;
    }

    @Nullable
    public Role lfgRole(Guild guild) {
        return DiscordRoleUtility.getRole(names.lfgRole(), guild);
    }

    @Nullable
    public TextChannel lfgPings(Guild guild) {
        return primary(guild)
                ? guild.getTextChannelsByName(names.lfgPings(), true).stream()
                        .findFirst()
                        .orElse(null)
                : null;
    }

    @Nullable
    public GuildChannel replacements(Guild guild) {
        if (!primary(guild) || names.replacements() == null) return null;
        var matches = Stream.concat(
                        guild.getTextChannelsByName(names.replacements(), true).stream(),
                        guild.getForumChannelsByName(names.replacements(), true).stream())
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
