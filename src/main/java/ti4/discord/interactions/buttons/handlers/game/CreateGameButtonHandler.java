package ti4.discord.interactions.buttons.handlers.game;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.selections.EntitySelectMenu;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.modals.Modal;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.DiscordHubConstants;
import ti4.discord.JdaService;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.game.Game;
import ti4.game.persistence.DatabasePersistenceGate;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedPlayer;
import ti4.helpers.SearchGameHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.message.componentsV2.PanelPickers;
import ti4.service.game.CreateGameService;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.service.statistics.UserGameInfoService;
import ti4.spring.service.statistics.matchmaking.queue.JoinBlocker;
import ti4.spring.service.statistics.matchmaking.queue.LaunchName;
import ti4.spring.service.statistics.matchmaking.queue.LaunchNameRepository;
import ti4.spring.service.statistics.matchmaking.queue.MatchmakerService;
import ti4.spring.service.statistics.matchmaking.queue.MatchmakingPool;
import ti4.spring.service.statistics.matchmaking.queue.MatchmakingQueueSearchService;
import ti4.spring.service.statistics.matchmaking.queue.PlayerSearchCriteria;
import ti4.spring.service.statistics.matchmaking.queue.PlayerSearchService;

@UtilityClass
public class CreateGameButtonHandler {

    private static final Pattern USER_MENTION = Pattern.compile("<@!?(\\d+)>");

    @ButtonHandler("launchGame")
    public static void createGameChannelsButton(ButtonInteractionEvent event) {
        List<Member> members = new ArrayList<>();
        members.add(event.getMember());
        Member member = event.getMember();

        boolean owner = false;
        if (event.getChannel() instanceof ThreadChannel threadChannel) {
            if (threadChannel.getOwnerId().equals(member.getId())) {
                owner = true;
            }
        }

        int completedAndOngoingAmount =
                SearchGameHelper.searchGames(member.getUser(), null, false, true, false, true, false, true, true, true);
        if (completedAndOngoingAmount < 1
                && !owner
                && !DiscordHubConstants.RUSSIAN.canLaunch(event.getMember(), event.getChannel())) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    DiscordHubConstants.RUSSIAN.contains(event.getChannel())
                            ? Msg.of("setup.launch.experience")
                                    .with("player", member.getAsMention())
                                    .with("role", DiscordHubConstants.RUSSIAN.helperLabel(event.getGuild()))
                                    .build(DiscordHubConstants.RUSSIAN.language())
                            : member.getUser().getAsMention() + """
                     You need to have completed at least one game (or be currently in a game) to create new games via this button. \
                    This is to prevent mistakes by people who don't know what they're doing. There are a few ways to get around this:
                    1) Have someone else who has completed a game press the button for you; or
                    2) Ping a bothelper for help; or
                    3) Have the player who made the post press the button.""");
            return;
        }

        int rosterSize =
                resolveMembers(event, event.getMessage().getContentRaw()).size();
        Optional<String> launchBlocker =
                MatchmakingQueueSearchService.get().findLaunchBlocker(event.getChannelId(), rosterSize);
        if (launchBlocker.isPresent()) {
            event.getHook()
                    .setEphemeral(true)
                    .sendMessage(
                            DiscordHubConstants.RUSSIAN.contains(event.getChannel())
                                    ? Msg.of("setup.queue.blocked").build(DiscordHubConstants.RUSSIAN.language())
                                    : "This game can't launch because " + launchBlocker.get()
                                            + " You must first leave matchmaking.")
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        boolean claimed = LaunchPostClaims.launchOnce(event.getMessageId(), () -> createGameAndChannels(event));
        if (!claimed) refuseBecauseLaunching(event);
    }

    private static boolean refuseIfLaunching(IReplyCallback event, Message launchPost) {
        if (!LaunchPostClaims.isClaimed(launchPost.getId())) return false;
        refuseBecauseLaunching(event);
        return true;
    }

    private static void refuseBecauseLaunching(IReplyCallback event) {
        event.getHook()
                .setEphemeral(true)
                .sendMessage(Msg.of("setup.launch.already").build(Lang.forChannel(event.getMessageChannel())))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ModalHandler("signupModal")
    public static void finishSignup(ModalInteractionEvent event) {
        if (refuseIfLaunching(event, event.getMessage())) return;
        List<Member> members = event.getValue("players").getAsMentions().getMembers();
        List<Member> membersOG = fetchMembersFromMessage(event);
        boolean addedByPlayerInTheGame = membersOG.contains(event.getMember());
        List<String> blocked = new ArrayList<>();
        List<String> exemptedIds = new ArrayList<>();
        for (Member member : members) {
            if (membersOG.contains(member)) continue;
            Optional<JoinBlocker> blocker = addedByPlayerInTheGame
                    ? findMemberAddBlocker(event.getChannelId(), member.getId(), membersOG)
                    : findQueueJoinBlocker(event.getChannelId(), member.getId(), membersOG);
            if (blocker.isPresent()) {
                blocked.add(
                        DiscordHubConstants.RUSSIAN.contains(event.getChannel())
                                ? member.getAsMention() + " "
                                        + Msg.of("setup.queue.incompatible")
                                                .build(DiscordHubConstants.RUSSIAN.language())
                                : member.getAsMention() + " can't join because "
                                        + blocker.get().reason());
                continue;
            }
            membersOG.add(member);
            if (addedByPlayerInTheGame) exemptedIds.add(member.getId());
            MatchmakerService.get().leaveQueue(member.getId());
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("setup.launch.added")
                            .with("actor", event.getUser().getEffectiveName())
                            .with("player", member.getAsMention())
                            .build(Lang.forChannel(event.getChannel())));
        }
        event.getMessage()
                .editMessage(generateMemberListMessage(
                        membersOG, fetchSillyNameFromMessage(event), event.getGuild(), event.getChannel()))
                .queue();
        MatchmakingQueueSearchService.get().addExemptMembers(event.getChannelId(), exemptedIds);
        MatchmakingQueueSearchService.get().updateForRoster(event.getChannelId(), memberIds(membersOG));
        if (!blocked.isEmpty()) {
            event.getHook()
                    .setEphemeral(true)
                    .sendMessage(String.join("\n", blocked))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    @ButtonHandler(value = "editPlayers~MDL", save = false)
    public static void editPlayers(ButtonInteractionEvent event) {
        String modalID = "signupModal";
        String fieldID = "players";
        EntitySelectMenu menu = PanelPickers.users(
                fieldID, Msg.of("setup.launch.choose").build(Lang.forChannel(event.getChannel())), List.of(), 1, 8);

        Modal modal = Modal.create(modalID, Msg.of("setup.launch.players").build(Lang.forChannel(event.getChannel())))
                .addComponents(PanelPickers.inForm(
                        Msg.of("setup.launch.select").build(Lang.forChannel(event.getChannel())), menu))
                .build();
        event.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ModalHandler("removeSignupModal")
    public static void removeSignup(ModalInteractionEvent event) {
        if (refuseIfLaunching(event, event.getMessage())) return;
        List<Member> members = event.getValue("players").getAsMentions().getMembers();
        List<Member> membersOG = fetchMembersFromMessage(event);
        for (Member member : members) {
            if (!membersOG.contains(member)) continue;
            membersOG.remove(member);
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("setup.launch.removed")
                            .with("actor", event.getUser().getEffectiveName())
                            .with("player", member.getAsMention())
                            .build(Lang.forChannel(event.getChannel())));
        }
        event.getMessage()
                .editMessage(generateMemberListMessage(
                        membersOG, fetchSillyNameFromMessage(event), event.getGuild(), event.getChannel()))
                .queue();
        MatchmakingQueueSearchService.get().updateForRoster(event.getChannelId(), memberIds(membersOG));
    }

    @ModalHandler("addSillyNameModal")
    public static void addSillyNameModal(ModalInteractionEvent event) {
        if (refuseIfLaunching(event, event.getMessage())) return;
        String sillyName = safeName(event.getValue("sillyName").getAsString());
        if (sillyName.isBlank()) return;
        rememberName(event.getMessage(), sillyName);
        List<Member> membersOG = fetchMembersFromMessage(event);
        event.getMessage()
                .editMessage(generateMemberListMessage(membersOG, sillyName, event.getGuild(), event.getChannel()))
                .queue();
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("setup.launch.named")
                        .with("actor", event.getUser().getEffectiveName())
                        .with("name", sillyName.replace(":", ""))
                        .build(Lang.forChannel(event.getChannel())));
    }

    @ButtonHandler(value = "addSillyName~MDL", save = false)
    public static void addSillyName(ButtonInteractionEvent event) {
        String modalID = "addSillyNameModal";
        String fieldID = "sillyName";
        TextInput summary = TextInput.create(fieldID, TextInputStyle.SHORT)
                .setMaxLength(80)
                .setPlaceholder(Msg.of("setup.launch.placeholder").build(Lang.forChannel(event.getChannel())))
                .setValue(safeName(CreateGameService.autoGenerateGameName()))
                .build();
        Modal modal = Modal.create(modalID, Msg.of("setup.launch.name").build(Lang.forChannel(event.getChannel())))
                .addComponents(
                        Label.of(Msg.of("setup.launch.edit").build(Lang.forChannel(event.getChannel())), summary))
                .build();
        event.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler(value = "removePlayers~MDL", save = false)
    public static void removePlayers(ButtonInteractionEvent event) {
        String modalID = "removeSignupModal";
        String fieldID = "players";
        EntitySelectMenu menu = PanelPickers.users(
                fieldID, Msg.of("setup.launch.remove").build(Lang.forChannel(event.getChannel())), List.of(), 1, 8);

        Modal modal = Modal.create(modalID, Msg.of("setup.launch.removing").build(Lang.forChannel(event.getChannel())))
                .addComponents(PanelPickers.inForm(
                        Msg.of("setup.launch.select").build(Lang.forChannel(event.getChannel())), menu))
                .build();
        event.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    static List<Member> fetchMembersFromMessage(String buttonMsg, Guild guild) {
        List<Member> members = new ArrayList<>();
        Matcher mention = USER_MENTION.matcher(buttonMsg);
        while (mention.find()) {
            Member member = guild.getMemberById(mention.group(1));
            if (member != null) {
                members.add(member);
            }
        }
        return members;
    }

    public static List<Member> fetchMembersFromMessage(Message message, Guild guild) {
        return fetchMembersFromMessage(message.getContentRaw(), guild);
    }

    private static Optional<JoinBlocker> findQueueJoinBlocker(
            String threadId, String joiningUserId, List<Member> existingMembers) {
        return MatchmakingQueueSearchService.get().findJoinBlocker(threadId, joiningUserId, memberIds(existingMembers));
    }

    private static Optional<JoinBlocker> findMemberAddBlocker(
            String threadId, String joiningUserId, List<Member> existingMembers) {
        return MatchmakingQueueSearchService.get()
                .findMemberAddBlocker(threadId, joiningUserId, memberIds(existingMembers));
    }

    private static List<String> memberIds(List<Member> members) {
        return members.stream().map(Member::getId).toList();
    }

    private static List<Member> fetchMembersFromMessage(ButtonInteractionEvent event) {
        return fetchMembersFromMessage(event.getMessage().getContentRaw(), event.getGuild());
    }

    private static List<Member> fetchMembersFromMessage(ModalInteractionEvent event) {
        return fetchMembersFromMessage(event.getMessage().getContentRaw(), event.getGuild());
    }

    public static void rememberName(Message message, String gameName) {
        if (DiscordHubConstants.RUSSIAN.contains(message.getChannel())
                && !DatabasePersistenceGate.isDisabled()
                && !StringUtils.isBlank(gameName)) {
            LaunchNameRepository.getBean().save(new LaunchName(message.getId(), safeName(gameName)));
        }
    }

    static String safeName(String name) {
        return StringUtils.left(
                StringUtils.defaultString(name)
                        .replace(":", "")
                        .replace("<", "＜")
                        .replace("@", "＠")
                        .replaceAll("\\R", " ")
                        .strip(),
                80);
    }

    private static String fetchSillyNameFromMessage(Message message) {
        if (DiscordHubConstants.RUSSIAN.contains(message.getChannel()) && !DatabasePersistenceGate.isDisabled()) {
            return LaunchNameRepository.getBean()
                    .findById(message.getId())
                    .map(LaunchName::getGameName)
                    .orElseGet(() -> legacyGameName(message.getContentRaw()));
        }
        return legacyGameName(message.getContentRaw());
    }

    private static String legacyGameName(String buttonMsg) {
        return StringUtils.substringBetween(buttonMsg, "Game Fun Name: ", "\n");
    }

    private static String fetchSillyNameFromMessage(ModalInteractionEvent event) {
        return fetchSillyNameFromMessage(event.getMessage());
    }

    private static String fetchSillyNameFromMessage(ButtonInteractionEvent event) {
        return fetchSillyNameFromMessage(event.getMessage());
    }

    public static String generateMemberListMessage(
            List<Member> members, String gameFunName, Guild guild, MessageChannel channel) {
        if (!DiscordHubConstants.RUSSIAN.contains(channel) || DatabasePersistenceGate.isDisabled())
            return generateMemberListMessage(members, gameFunName);
        Msg instructions = channel instanceof ThreadChannel thread && DiscordHubConstants.RUSSIAN.isForum(thread)
                ? Msg.of("setup.launch.instructions")
                : Msg.of("setup.launch.basic");
        return instructions.build(DiscordHubConstants.RUSSIAN.language()) + "\n" + russianRoster(members, gameFunName);
    }

    static String russianRoster(List<Member> members, String gameFunName) {
        var language = DiscordHubConstants.RUSSIAN.language();
        StringBuilder roster = new StringBuilder(Msg.of("setup.roster.players").build(language));
        if (StringUtils.isNotBlank(gameFunName))
            roster.insert(
                    0,
                    Msg.of("setup.roster.name")
                                    .with("name", safeName(gameFunName))
                                    .build(language) + "\n");
        int headerLength = roster.length();
        StringBuilder hours = new StringBuilder();
        int index = 0;
        for (Member member : members) {
            var player = GameManager.getManagedPlayer(member.getId());
            String stats = UserGameInfoService.isOverStandardGameLimit(player)
                    ? Msg.of("setup.roster.limit")
                            .with("active", UserGameInfoService.countOngoingGamesThatAffectJoinLimit(player))
                            .with("limit", UserGameInfoService.standardGameLimit(player))
                            .build(language)
                    : Msg.of("setup.roster.completed")
                            .with("count", UserGameInfoService.countCompletedGamesThatAffectJoinLimit(player))
                            .build(language);
            roster.append("\n")
                    .append(++index)
                    .append(". ")
                    .append(member.getAsMention())
                    .append(" ")
                    .append(stats);
            var fastest = UserGameInfoService.get().getUsersThreeFastestDaysToComplete6PlayerGames(member.getId());
            if (!fastest.isEmpty())
                roster.append(" ")
                        .append(Msg.of("setup.roster.days")
                                .with(
                                        "days",
                                        fastest.stream()
                                                .limit(3)
                                                .map(String::valueOf)
                                                .collect(Collectors.joining(", ")))
                                .build(language));
            String summary = UserSettings.summarizeActiveHoursEmoji(
                    UserSettingsManager.get(member.getId()).getActiveHours());
            if (summary != null) {
                if (hours.isEmpty())
                    hours.append("\n")
                            .append(Msg.of("setup.roster.hours")
                                    .with("start", "<t:1767225600:t>")
                                    .build(language));
                hours.append("\n").append(index).append(". ").append(summary);
            }
        }
        if (roster.length() + hours.length() <= 1600) return roster.toString() + hours;
        if (roster.length() <= 1600) return roster.toString();
        return roster.substring(0, headerLength) + "\n"
                + members.stream().map(Member::getAsMention).collect(Collectors.joining(" "));
    }

    public static String generateMemberListMessage(List<Member> members, String gameFunName) {
        return generateMemberListMessage(members, gameFunName, true);
    }

    public static String generateMemberListMessage(List<Member> members, String gameFunName, boolean ping) {
        StringBuilder memberList = new StringBuilder();

        if (gameFunName == null || gameFunName.isEmpty()) {
            if (ping) {
                memberList.append("## Players Signed Up:\n");
            } else {
                memberList.append("## Players:\n");
            }
        } else {
            if (ping) {
                memberList
                        .append("## Game Fun Name: ")
                        .append(gameFunName.replace(":", ""))
                        .append("\n\nPlayers Signed Up:");
            } else {
                memberList.append(gameFunName.replace(":", "")).append("\n\nPlayers:");
            }
        }

        StringBuilder activityList = new StringBuilder();

        int playerNumber = 1;
        for (Member member : members) {
            String mention = ping ? member.getUser().getAsMention() : member.getEffectiveName();
            memberList.append('\n').append(playerNumber).append(". ").append(mention);

            ManagedPlayer managedPlayer = GameManager.getManagedPlayer(member.getId());
            int ongoingAmount = UserGameInfoService.countOngoingGamesThatAffectJoinLimit(managedPlayer);
            var userSettings = UserSettingsManager.get(member.getId());
            if (UserGameInfoService.isOverStandardGameLimit(managedPlayer)) {
                memberList
                        .append("⚠️ (Above or equal game limit: ")
                        .append(ongoingAmount)
                        .append(" ongoing, ")
                        .append(UserGameInfoService.standardGameLimit(managedPlayer))
                        .append("-game limit) ");
            } else {
                int completedGames = UserGameInfoService.countCompletedGamesThatAffectJoinLimit(managedPlayer);
                memberList.append(' ').append(completedGames).append(" games completed. ");
            }
            List<Integer> threeFastestDays = UserGameInfoService.get()
                    .getUsersThreeFastestDaysToComplete6PlayerGames(
                            member.getUser().getId());
            if (!threeFastestDays.isEmpty()) {
                memberList.append(" (");
                for (int i = 0; i < threeFastestDays.size() && i < 3; i++) {
                    memberList.append("`").append(threeFastestDays.get(i)).append("`");
                    if (i != threeFastestDays.size() - 1) memberList.append(", ");
                }
                memberList.append(" fastest 6 player game length(s) in days) ");
            }
            String activeHoursSummary = UserSettings.summarizeActiveHoursEmoji(userSettings.getActiveHours());
            if (activeHoursSummary != null) {
                if (activityList.isEmpty()) {
                    activityList
                            .append("\n### Players Active Hours (starting from ")
                            .append("<t:" + 1767225600L)
                            .append(":t>")
                            .append("):\n");
                }

                activityList.append('\n').append(playerNumber).append(". ").append(activeHoursSummary);
            }
            playerNumber++;
        }
        return memberList.toString() + activityList;
    }

    @ButtonHandler(value = "joinGameList", save = false)
    public static void joinGameList(ButtonInteractionEvent event) {
        if (refuseIfLaunching(event, event.getMessage())) return;
        List<Member> members = fetchMembersFromMessage(event);
        if (!members.contains(event.getMember())) {
            Optional<JoinBlocker> blocker =
                    findQueueJoinBlocker(event.getChannelId(), event.getUser().getId(), members);
            if (blocker.isPresent()) {
                event.getHook()
                        .setEphemeral(true)
                        .sendMessage(
                                DiscordHubConstants.RUSSIAN.contains(event.getChannel())
                                        ? Msg.of("setup.queue.incompatible")
                                                        .build(DiscordHubConstants.RUSSIAN.language())
                                                + (blocker.get().canBeAddedByMember()
                                                        ? " "
                                                                + Msg.of("setup.queue.ask")
                                                                        .build(DiscordHubConstants.RUSSIAN.language())
                                                        : "")
                                        : "You can't join this game because "
                                                + blocker.get().reason() + askToBeAddedSuggestion(blocker.get()))
                        .queue(Consumers.nop(), BotLogger::catchRestError);
                return;
            }
            members.add(event.getMember());
        }
        event.getMessage()
                .editMessage(generateMemberListMessage(
                        members, fetchSillyNameFromMessage(event), event.getGuild(), event.getChannel()))
                .queue(Consumers.nop(), BotLogger::catchRestError);
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("setup.launch.joined")
                        .with("player", event.getUser().getEffectiveName())
                        .build(Lang.forChannel(event.getChannel())));
        MatchmakingQueueSearchService.get().updateForRoster(event.getChannelId(), memberIds(members));
        if (MatchmakerService.get().leaveQueue(event.getUser().getId())) {
            event.getHook()
                    .setEphemeral(true)
                    .sendMessage(
                            DiscordHubConstants.RUSSIAN.contains(event.getChannel())
                                    ? Msg.of("setup.queue.joined").build(DiscordHubConstants.RUSSIAN.language())
                                    : "Because you joined a game, you are no longer queued to find a game.")
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    private static String askToBeAddedSuggestion(JoinBlocker blocker) {
        if (!blocker.canBeAddedByMember()) return "";
        return "\nIf you believe you would be a good match for this game, ask one of the players currently signed up"
                + " to add you to it. Alternatively, they can leave the matchmaking queue.";
    }

    public static int addPlayersFromQueueSearch(ModalInteractionEvent event, PlayerSearchCriteria criteria) {
        return addPlayersFromQueueSearch(event.getGuild(), event.getMessage(), criteria, Set.of());
    }

    public static int addPlayersFromQueueSearch(
            Guild guild, Message message, PlayerSearchCriteria criteria, Set<String> exemptUserIds) {
        if (LaunchPostClaims.isClaimed(message.getId())) return 0;
        String content = message.getContentRaw();
        List<Member> members = fetchMembersFromMessage(content, guild);
        List<String> existingIds = members.stream().map(Member::getId).toList();

        Duration hostWait = Duration.between(message.getTimeCreated().toInstant(), Instant.now());
        if (hostWait.isNegative()) hostWait = Duration.ZERO;
        List<String> addedIds = PlayerSearchService.get()
                .searchAndAdd(
                        criteria,
                        existingIds,
                        exemptUserIds,
                        hostWait,
                        guild,
                        MatchmakingPool.of(message.getChannel()));

        List<Member> added = new ArrayList<>();
        for (String id : addedIds) {
            Member member = guild.getMemberById(id);
            if (member == null || members.contains(member)) continue;
            members.add(member);
            added.add(member);
        }
        if (added.isEmpty()) return 0;

        message.editMessage(generateMemberListMessage(
                        members, fetchSillyNameFromMessage(message), guild, message.getChannel()))
                .queue(Consumers.nop(), BotLogger::catchRestError);
        String mentions = added.stream().map(Member::getAsMention).collect(Collectors.joining(" & "));
        MessageHelper.sendMessageToChannel(
                message.getChannel(),
                DiscordHubConstants.RUSSIAN.contains(message.getChannel())
                        ? Msg.of("setup.queue.added")
                                .with("players", mentions)
                                .build(DiscordHubConstants.RUSSIAN.language())
                        : mentions + (added.size() == 1 ? " was" : " were")
                                + " added to the game from the matchmaking queue.");
        return added.size();
    }

    @ButtonHandler(value = "leaveGameList", save = false)
    public static void leaveGameList(ButtonInteractionEvent event) {
        if (refuseIfLaunching(event, event.getMessage())) return;
        List<Member> members = fetchMembersFromMessage(event);
        members.remove(event.getMember());
        event.getMessage()
                .editMessage(generateMemberListMessage(
                        members, fetchSillyNameFromMessage(event), event.getGuild(), event.getChannel()))
                .queue(Consumers.nop(), BotLogger::catchRestError);
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("setup.launch.left")
                        .with("player", event.getUser().getEffectiveName())
                        .build(Lang.forChannel(event.getChannel())));
        MatchmakingQueueSearchService.get().updateForRoster(event.getChannelId(), memberIds(members));
    }

    private static synchronized void createGameAndChannels(ButtonInteractionEvent event) {
        String userName = event.getUser().getEffectiveName();
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("setup.launch.pressed").with("actor", userName).build(Lang.forChannel(event.getChannel())));

        if (!CreateGameService.isGameCreationAllowed()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    "Admins have temporarily turned off game creation, most likely to contain a bug. Please be patient.");
            return;
        }

        if (CreateGameService.isLockedFromCreatingGames(event)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("game.createGame.createdGameWithinLast10").build(Lang.of(event, null)));
            return;
        }

        String buttonMessage = event.getMessage().getContentRaw();

        List<Member> members = resolveMembers(event, buttonMessage);
        if (members.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("game.createGame.noValidMembersFound").build(Lang.of(event, null)));
            return;
        }

        if (!validateMembersCanJoin(event, members)) {
            return;
        }

        Member gameOwner = members.isEmpty() ? null : members.getFirst();
        boolean isStaff = isStaff(event);

        if (!isStaff && !members.contains(event.getMember())) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), Msg.of("setup.launch.denied").build(Lang.of(event, null)));
            return;
        }

        if (!isStaff && isLikelyDoublePressedButton(members, event)) return;

        if (DiscordHubConstants.RUSSIAN.contains(event.getChannel())
                && !DiscordHubConstants.RUSSIAN.ready(event.getGuild())) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("setup.launch.unavailable").build(DiscordHubConstants.RUSSIAN.language()));
            return;
        }
        String gameName = CreateGameService.getNextPbdGameName();
        Category categoryChannel = resolveOrCreateCategory(gameName, event);
        if (categoryChannel == null) {
            resetPbdNumber(gameName);
            return;
        }

        String gameSillyName = parseOrGenerateSillyName(event.getMessage());

        Game game = createChannelsForLaunchPost(event, members, gameSillyName, gameName, gameOwner, categoryChannel);

        if (game == null) {
            resetPbdNumber(gameName);
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("game.somethingWentWrong").build(Lang.of(event, game)));
            return;
        }

        LaunchPostClaims.markLaunched(event.getMessageId());
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        if (DiscordHubConstants.RUSSIAN.contains(event.getChannel()) && !DatabasePersistenceGate.isDisabled())
            LaunchNameRepository.getBean().deleteById(event.getMessageId());
        MatchmakingQueueSearchService.get().remove(event.getChannelId());

        CreateGameService.lockFromCreatingGames(event);
        removeLaunchedMembersFromMatchmakingQueue(members, gameName, event);

        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("game.createGame.messagePosterity")
                        .with("buttonMessage", String.valueOf(buttonMessage))
                        .build(game));
        GameManager.save(game, "Created game channels");
    }

    private static Game createChannelsForLaunchPost(
            ButtonInteractionEvent event,
            List<Member> members,
            String gameSillyName,
            String gameName,
            Member gameOwner,
            Category categoryChannel) {
        Message launchPost = event.getMessage();
        launchPost.editMessageComponents(List.of()).queue(Consumers.nop(), BotLogger::catchRestError);
        Game game = null;
        try {
            game = CreateGameService.createGameChannels(
                    members,
                    event,
                    gameSillyName,
                    gameName,
                    gameOwner,
                    categoryChannel,
                    DiscordHubConstants.RUSSIAN.contains(event.getChannel())
                            ? DiscordHubConstants.RUSSIAN.language()
                            : SupportedLanguage.EN);
            return game;
        } finally {
            if (game == null) {
                launchPost
                        .editMessageComponents(launchPost.getComponents())
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
        }
    }

    private static void removeLaunchedMembersFromMatchmakingQueue(
            List<Member> members, String gameName, ButtonInteractionEvent event) {
        List<Member> removed = new ArrayList<>();
        for (Member member : members) {
            if (MatchmakerService.get().leaveQueue(member.getId())) {
                removed.add(member);
                BotLogger.info("Removed user " + member.getId() + " from the matchmaking queue because they are in"
                        + " newly launched game " + gameName + ".");
            }
        }
        if (removed.isEmpty()) return;
        String mentions = removed.stream().map(Member::getAsMention).collect(Collectors.joining(" & "));
        MessageHelper.sendMessageToEventChannel(
                event,
                DiscordHubConstants.RUSSIAN.contains(event.getChannel())
                        ? Msg.of("setup.queue.started")
                                .with("players", mentions)
                                .build(DiscordHubConstants.RUSSIAN.language())
                        : mentions + (removed.size() == 1 ? " was" : " were")
                                + " removed from the matchmaking queue because they are in this newly launched game.");
    }

    private static void resetPbdNumber(String gameName) {
        int pbdNumber = Integer.parseInt(gameName.replace("pbd", ""));
        GameManager.resetLatestPbdNumberFrom(pbdNumber);
    }

    private static String parseOrGenerateSillyName(Message message) {
        String gameSillyName = fetchSillyNameFromMessage(message);
        if (gameSillyName == null || gameSillyName.isEmpty()) {
            gameSillyName = CreateGameService.autoGenerateGameName();
        }
        return gameSillyName;
    }

    private static Category resolveOrCreateCategory(String gameName, ButtonInteractionEvent event) {
        boolean russian = DiscordHubConstants.RUSSIAN.contains(event.getChannel());
        String categoryChannelName = CreateGameService.getCategoryNameForGame(gameName);
        Category categoryChannel = null;
        List<Category> categories = CreateGameService.getAllAvailablePBDCategories();
        for (Category category : categories) {
            if (russian && !DiscordHubConstants.RUSSIAN.isHost(category.getGuild())) continue;
            if (category.getName().toUpperCase(java.util.Locale.ROOT).startsWith(categoryChannelName)) {
                categoryChannel = category;
                break;
            }
        }
        if (categoryChannel == null) categoryChannel = CreateGameService.createNewGameCategory(categoryChannelName);
        if (categoryChannel == null || (russian && !DiscordHubConstants.RUSSIAN.isHost(categoryChannel.getGuild()))) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    russian
                            ? Msg.of("setup.launch.capacity").build(SupportedLanguage.RU)
                            : "Could not automatically find a category that begins with **" + categoryChannelName
                                    + "** - Please create this category.\n# Warning, this may mean all servers are at capacity.");
            return null;
        }
        return categoryChannel;
    }

    private static boolean isStaff(ButtonInteractionEvent event) {
        return DiscordHubConstants.RUSSIAN.canLaunch(event.getMember(), event.getChannel())
                || CommandHelper.hasRole(event, JdaService.bothelperRoles)
                || CommandHelper.hasRole(event, JdaService.developerRoles);
    }

    private static boolean validateMembersCanJoin(ButtonInteractionEvent event, List<Member> members) {
        for (Member member : members) {
            if (!userCanJoinGame(event, member)) {
                return false;
            }
        }
        return true;
    }

    private static List<Member> resolveMembers(ButtonInteractionEvent event, String buttonMessage) {
        List<Member> members = fetchMembersFromMessage(event);
        if (!members.isEmpty()) {
            return members;
        }
        return DiscordHubConstants.RUSSIAN.contains(event.getChannel())
                ? members
                : parseMembersFromButtonMessage(event, buttonMessage);
    }

    private static List<Member> parseMembersFromButtonMessage(ButtonInteractionEvent event, String buttonMsg) {
        List<Member> members = new ArrayList<>();
        String[] parts = buttonMsg.split(":");

        for (int i = 3; i < parts.length; i++) {
            String userId = StringUtils.substringBefore(parts[i], ".");
            Member member = event.getGuild().getMemberById(userId);
            if (member != null) {
                members.add(member);
            }
        }
        return members;
    }

    private static boolean userCanJoinGame(ButtonInteractionEvent event, Member member) {
        if (member == null) return false;
        if (!member.getUser().isBot() && !isStaff(event)) {
            ManagedPlayer managedPlayer = GameManager.getManagedPlayer(member.getId());
            int ongoingAmount = UserGameInfoService.countOngoingGamesThatAffectJoinLimit(managedPlayer);
            int completedGames = UserGameInfoService.countCompletedGamesThatAffectJoinLimit(managedPlayer);
            int limitIncrease = 0;
            if (event.getChannel() instanceof ThreadChannel channel) {
                String parentName = channel.getParentChannel().getName();
                if (DiscordHubConstants.ENGLISH.names().privateForum().equalsIgnoreCase(parentName)
                        || DiscordHubConstants.RUSSIAN.isPrivateForum(channel)) {
                    limitIncrease = 1;
                }
            }
            var userSettings = UserSettingsManager.get(member.getId());
            String trackRecord = userSettings.getTrackRecord();
            int droppedGames = 0;
            droppedGames -= StringUtils.countMatches(trackRecord, "replaced");
            droppedGames -= StringUtils.countMatches(trackRecord, "Dropped");
            limitIncrease += droppedGames;
            if (ongoingAmount > completedGames + 2 + limitIncrease && ongoingAmount != 0) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        DiscordHubConstants.RUSSIAN.contains(event.getChannel())
                                ? Msg.of("setup.launch.limit")
                                        .with("active", ongoingAmount)
                                        .with("completed", completedGames)
                                        .with("dropped", Math.abs(droppedGames))
                                        .with("player", member.getAsMention())
                                        .build(DiscordHubConstants.RUSSIAN.language())
                                : member.getUser().getAsMention()
                                        + " is at their game limit (# of ongoing games must be equal or less than # of completed games + 3 - dropped games) and so cannot join more games at the moment."
                                        + " Their number of ongoing games is " + ongoingAmount
                                        + ", their number of completed games is " + completedGames
                                        + " and their number of dropped games is " + Math.abs(droppedGames) + ".\n\n"
                                        + "If you're playing a private game with friends, you can ping a bothelper for a 1-game exemption from the limit.");
                return false;
            }
            if (ongoingAmount == completedGames + 2 + limitIncrease && ongoingAmount != 0) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        DiscordHubConstants.RUSSIAN.contains(event.getChannel())
                                ? Msg.of("setup.launch.last")
                                        .with("player", member.getAsMention())
                                        .build(DiscordHubConstants.RUSSIAN.language())
                                : member.getUser().getAsMention()
                                        + " this is a notice that you are now at your game limit. Your game limit is equal to your number of completed games + 3. If you are playing a private game with friends, you can ping a bothelper for a 1-game exemption from the limit. If you get replaced or drop any games, your limit decreases by 1.");
            }
            // Used for specific people we are limiting the amount of games of

            if (userSettings.getGameLimit() > 0 && ongoingAmount >= userSettings.getGameLimit()) {

                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        DiscordHubConstants.RUSSIAN.contains(event.getChannel())
                                ? Msg.of("setup.launch.personal")
                                        .with("limit", userSettings.getGameLimit())
                                        .with("player", member.getAsMention())
                                        .build(DiscordHubConstants.RUSSIAN.language())
                                : member.getUser().getAsMention() + " is currently under a "
                                        + userSettings.getGameLimit()
                                        + "-game limit and cannot join more games at this time");
                return false;
            }
        }
        return true;
    }

    private static boolean isLikelyDoublePressedButton(List<Member> members, ButtonInteractionEvent event) {
        String lastGameName = CreateGameService.getLastPbdGameName();
        if (lastGameName == null) return false;

        Game lastGame = GameManager.getManagedGame(lastGameName).getGame();
        for (Member member : members) {
            if (lastGame.getPlayerIDs().contains(member.getId())) {
                continue;
            }
            return false;
        }

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("game.createGame.membersGameIdenticalMembersLast").build(Lang.of(event, null)));
        return true;
    }
}
