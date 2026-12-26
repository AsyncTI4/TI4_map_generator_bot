package ti4.discord.interactions.listeners;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import javax.annotation.Nonnull;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.DiscordHubConstants;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.utility.DiscordRoleUtility;
import ti4.executors.ExecutionLockManager;
import ti4.executors.ExecutionLockType;
import ti4.executors.ExecutorServiceManager;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.game.persistence.ManagedPlayer;
import ti4.helpers.AliasHandler;
import ti4.helpers.async.RoundSummaryHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MentionGuard;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.async.BanCleanupService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ColorEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.fow.AnonymousCommsService;
import ti4.service.fow.FOWCombatThreadMirroring;
import ti4.service.fow.WhisperService;
import ti4.service.game.GameNameService;
import ti4.service.testbed.TestBedService;
import ti4.spring.service.deploy.ActiveLeaseService;
import ti4.spring.service.messagecache.SavedBotMessagesService;
import ti4.spring.service.statistics.UserGameInfoService;

class MessageListener extends ListenerAdapter {

    private static final int EXECUTION_TIME_WARNING_THRESHOLD_SECONDS = 1;
    private static final Pattern FUTURE = Pattern.compile("future");
    private static final Pattern TRAILING_NON_ALPHANUMERIC_PATTERN = Pattern.compile("[^a-zA-Z0-9]+$");
    // The mention itself is 23 characters long
    private static final int BOTHELPER_MENTION_REMINDER_MESSAGE_LENGTH_THRESHOLD = 53;
    private static final String BOTHELPER_MENTION_REMINDER_TEXT = """
        Friendly reminder in case you forgot, please include the specific reason for the ping (e.g. something is not working, there is a bug, or you're not sure how to do something) and any other relevant information. This will speed up the process by allowing the staff to know how they can help. Thanks!

        Please do not ping bothelper again, the first ping is enough, just explain without a 2nd ping.
        """;
    private static final List<String> INTERESTING_MESSAGES = List.of(
            "please stop",
            "stop pinging",
            "stop messaging",
            "crybaby",
            "stop crying",
            "don’t talk to me",
            "do not message me",
            "this isn’t okay",
            "crossed a line",
            "personal attack",
            "you’re being rude",
            "you insulted me",
            "trying to cheat",
            "so sensitive",
            "cry about it",
            "bad faith",
            "calm down",
            "don’t make it personal",
            "keep it game-related");

    @Override
    public void onMessageReceived(@Nonnull MessageReceivedEvent event) {
        if (!JdaService.isReadyToReceiveCommands()
                || !JdaService.isValidGuild(event.getGuild().getId())) {
            return;
        }
        if (!ActiveLeaseService.shouldHandleCurrentProcessInteraction()) {
            return;
        }

        Message message = event.getMessage();
        if (message.getContentRaw().startsWith("[DELETE]")) {
            message.delete().queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        ExecutorServiceManager.runAsync(
                "MessageListener task", EXECUTION_TIME_WARNING_THRESHOLD_SECONDS, () -> processMessage(event, message));
    }

    private static void sendMessageToModLog(String msg) {
        JdaService.guildPrimary.getTextChannelsByName("interesting-messages-log", true).stream()
                .findFirst()
                .ifPresent(moderationLogChannel -> MessageHelper.sendMessageToChannel(moderationLogChannel, msg));
    }

    private static void processMessage(@Nonnull MessageReceivedEvent event, Message message) {
        try {
            String gameName = GameNameService.getGameNameFromChannel(event.getChannel());
            boolean isValidGameMessage = GameManager.isValid(gameName);
            if (isValidGameMessage) {
                SavedBotMessagesService.getBean().cache(message);
            }

            if (!event.getAuthor().isBot()) {
                if (respondToBotHelperPing(message)) return;
                if (checkForFogOfWarInvitePrompt(message)) return;
                if (checkForCalmDownBot(message)) return;
                if (!DiscordHubConstants.RUSSIAN.contains(message.getChannel())) {
                    if (copyLFGPingsToLFGPingsChannel(event, message)) return;
                    reportInterestingMessages(message);
                }

                if (isValidGameMessage) {
                    if (handleAnonymousComms(event, message, gameName)) return;
                    if (handleWhispers(event, message, gameName)) return;
                    if (endOfRoundSummary(event, message, gameName)) return;
                    if (addFactionEmojiReactionsToMessages(event, gameName)) return;
                }
            }
            handleFogOfWarCombatThreadMirroring(event);
        } catch (Exception e) {
            BotLogger.error(
                    "`MessageListener.onMessageReceived`   Error trying to handle a received message:\n> "
                            + event.getMessage().getJumpUrl(),
                    e);
        }
    }

    private static void reportInterestingMessages(Message message) {
        String messageRaw = message.getContentRaw().toLowerCase();
        for (String phrase : INTERESTING_MESSAGES) {
            if (messageRaw.contains(phrase) && !messageRaw.contains("gif")) {
                String msg = "Someone used \"" + phrase + "\" at " + message.getJumpUrl() + ". Full message:\n> "
                        + message.getContentRaw().replace("\n", "\n> ");
                sendMessageToModLog(msg);
            }
        }
    }

    private static boolean respondToLocalHelperPing(Message message, DiscordHubConstants hub) {
        Role helper = hub.helper(message.getGuild());
        var mentions = message.getMentions().getRoles();
        boolean localPing = helper != null && mentions.contains(helper);
        if (!localPing && mentions.stream().noneMatch(JdaService.bothelperRoles::contains)) return false;
        TextChannel log = hub.staffLog(JdaService.guildPrimary);
        Role primaryHelper = hub.helper(JdaService.guildPrimary);
        if (log != null && !message.getChannel().getId().equals(log.getId())) {
            String link = "<" + message.getJumpUrl() + ">";
            if (primaryHelper != null
                    && (!localPing
                            || !primaryHelper.equals(helper)
                            || message.getChannel().getType() == ChannelType.GUILD_PRIVATE_THREAD)) {
                link = primaryHelper.getAsMention() + " " + link;
            }
            MessageHelper.sendMessageToChannelWithButtons(
                    log,
                    link,
                    List.of(Buttons.green("markResolved", Msg.of("common.support.resolved"), hub.language())));
        }
        if (message.getContentRaw().length() < BOTHELPER_MENTION_REMINDER_MESSAGE_LENGTH_THRESHOLD) {
            message.reply(Msg.of("common.support.explain").build(hub.language()))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
        return true;
    }

    private static boolean respondToBotHelperPing(Message message) {
        if (message.getMentions().getRoles().isEmpty()) return false;
        if (DiscordHubConstants.RUSSIAN.isHost(message.getGuild())
                && Lang.forChannel(message.getChannel()) == DiscordHubConstants.RUSSIAN.language())
            return respondToLocalHelperPing(message, DiscordHubConstants.RUSSIAN);
        boolean messageLikelyMissingExplanation =
                message.getContentRaw().length() < BOTHELPER_MENTION_REMINDER_MESSAGE_LENGTH_THRESHOLD;
        boolean messageMentionsBotHelper = message.getMentions().getRoles().stream()
                .anyMatch(mentionedRole -> JdaService.bothelperRoles.stream()
                        .anyMatch(bothelperRole -> bothelperRole.getIdLong() == mentionedRole.getIdLong()));
        boolean shouldRespondToBotHelperPing = messageLikelyMissingExplanation && messageMentionsBotHelper;
        if (messageMentionsBotHelper) {
            TextChannel bothelperLogChannel =
                    JdaService.guildPrimary
                            .getTextChannelsByName(
                                    DiscordHubConstants.ENGLISH.names().staffLog(), true)
                            .stream()
                            .findFirst()
                            .orElse(null);
            if (bothelperLogChannel != null) {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green("markResolved", "Resolved?"));

                String msgWithoutMentions = message.getContentRaw();
                for (Role role : message.getMentions().getRoles()) {
                    msgWithoutMentions = msgWithoutMentions.replace(role.getAsMention(), role.getName());
                }
                String msg = message.getJumpUrl() + ". Full message:\n> " + msgWithoutMentions.replace("\n", "\n> ");
                MessageHelper.sendMessageToChannelWithButtons(bothelperLogChannel, msg, buttons);
            }
        }
        if (messageMentionsBotHelper
                && message.getChannel().getName().toLowerCase().contains("cards info")
                && !message.getAuthor().isBot()) {
            message.reply(
                            withOnlyBothelperMentions(message)
                                    + "\n\nEchoing because normal users cant ping bothelpers into private threads created by the bot.")
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return true;
        }
        if (shouldRespondToBotHelperPing) {
            message.reply(BOTHELPER_MENTION_REMINDER_TEXT).queue(Consumers.nop(), BotLogger::catchRestError);
        }
        return shouldRespondToBotHelperPing;
    }

    private static String withOnlyBothelperMentions(Message message) {
        String text = MentionGuard.withoutAnyMentions(message.getContentRaw());
        for (Role bothelperRole : JdaService.bothelperRoles) {
            if (message.getMentions().getRoles().contains(bothelperRole)) {
                text = bothelperRole.getAsMention() + " " + text;
                break;
            }
        }
        return text;
    }

    private static Player getPlayer(MessageReceivedEvent event, Game game) {
        Player player = getAuthorPlayer(event, game);
        return TestBedService.resolveActingPlayer(
                game,
                event.getMember(),
                event.getAuthor().getId(),
                event.getChannel().getId(),
                player);
    }

    private static Player getAuthorPlayer(MessageReceivedEvent event, Game game) {
        Player player = game.getPlayer(event.getAuthor().getId());
        if (!game.isCommunityMode()) {
            return player;
        }
        List<Role> roles = event.getMember().getRoles();
        for (Player player2 : game.getRealPlayers()) {
            if (roles.contains(player2.getRoleForCommunity())) {
                return player2;
            }
            if (player2.getTeamMateIDs().contains(event.getMember().getUser().getId())) {
                return player2;
            }
        }
        return player;
    }

    private static boolean checkForFogOfWarInvitePrompt(Message message) {
        if (!message.getContentRaw().toLowerCase().contains("where no stroter has gone before")) {
            return false;
        }
        message.reply(
                        "to explore strange new maps; to seek out new tiles and new factions\nhttps://discord.gg/RZ7qg9kbVZ")
                .queue(Consumers.nop(), BotLogger::catchRestError);
        return true;
    }

    private static boolean checkForCalmDownBot(Message message) {
        if (!message.getContentRaw().toLowerCase().contains("calm down bot")) {
            return false;
        }
        message.reply(
                        "I am a robot " + message.getAuthor().getAsMention()
                                + ", so I am always calm. This is simply my job, which I am executing faithfully, unlike *certain* people who are currently playing a boardgame over discord. \n-# smh no respect for the help these days")
                .queue(Consumers.nop(), BotLogger::catchRestError);
        return true;
    }

    private static boolean copyLFGPingsToLFGPingsChannel(MessageReceivedEvent event, Message message) {

        Role lfgRole = DiscordRoleUtility.getRole("LFG", event.getGuild()); // 947310962485108816
        if (lfgRole == null || !message.getContentRaw().contains(lfgRole.getAsMention())) {
            return false;
        }
        if (!message.getAttachments().isEmpty() && !(event.getChannel() instanceof ThreadChannel)) {
            Member member = event.getMember();
            ManagedPlayer managedPlayer = GameManager.getManagedPlayer(member.getId());
            if (!UserGameInfoService.hasSeatInAnUnabandonedGame(managedPlayer)) {
                BanCleanupService.banSpamAccount(event, event.getAuthor());
                return true;
            }
        }
        if (!(event.getChannel() instanceof ThreadChannel)) {
            return false;
        }
        String msg2 = lfgRole.getAsMention()
                + " this game is looking for more members (it's old if it has -launched [FULL] in its title) "
                + message.getJumpUrl();
        TextChannel lfgPings = JdaService.guildPrimary.getTextChannelsByName("lfg-pings", true).stream()
                .findFirst()
                .orElse(null);
        MessageHelper.sendMessageToChannel(lfgPings, msg2);
        return true;
    }

    private static boolean endOfRoundSummary(MessageReceivedEvent event, Message message, String gameName) {
        if (!message.getContentRaw().toLowerCase().startsWith("endofround")) {
            return false;
        }
        String messageText = message.getContentRaw();
        String messageBeginning = StringUtils.substringBefore(messageText, " ");
        String messageContent = StringUtils.substringAfter(messageText, " ");

        ExecutionLockManager.wrapWithLockAndRelease(gameName, ExecutionLockType.WRITE, () -> {
                    Game game = GameManager.getManagedGame(gameName).getGame();
                    Player player = getPlayer(event, game);
                    RoundSummaryHelper.storeEndOfRoundSummary(
                            game, player, messageBeginning, messageContent, true, event.getChannel());
                    GameManager.save(game, "End of round summary.");
                })
                .run();

        return true;
    }

    private static boolean handleAnonymousComms(MessageReceivedEvent event, Message message, String gameName) {
        if (!AnonymousCommsService.isCommsThread(event.getChannel())) {
            return false;
        }
        ManagedGame managedGame = GameManager.getManagedGame(gameName);
        if (managedGame == null || !managedGame.isFowMode()) {
            return false;
        }
        boolean[] handled = {false};
        ExecutionLockManager.wrapWithLockAndRelease(gameName, ExecutionLockType.WRITE, () -> {
                    Game game = managedGame.getGame();
                    handled[0] = AnonymousCommsService.handleMessage(game, getPlayer(event, game), message);
                    if (handled[0]) GameManager.save(game, "Anonymous comms");
                })
                .run();
        return handled[0];
    }

    private static boolean handleWhispers(MessageReceivedEvent event, Message message, String gameName) {
        if (message.getContentRaw().contains("used /fow whisper")) {
            message.delete().queue(Consumers.nop(), BotLogger::catchRestError);
        }

        String messageText = message.getContentRaw();
        if (!messageText.toLowerCase().startsWith("to") || !messageText.contains(" ")) {
            return false;
        }

        ManagedGame managedGame = GameManager.getManagedGame(gameName);
        if (managedGame == null) {
            return true;
        }

        // Prevent whispers from fow combat threads
        if (managedGame.isFowMode()
                && event.getChannel() instanceof ThreadChannel
                && event.getChannel().getName().contains("vs")
                && event.getChannel().getName().contains("private")) {
            return false;
        }

        ExecutionLockManager.wrapWithLockAndRelease(gameName, ExecutionLockType.WRITE, () -> {
                    Game game = managedGame.getGame();
                    Player sender = getPlayer(event, game);
                    if (sender == null || !sender.isRealPlayer()) {
                        return;
                    }

                    String messageLowerCase = messageText.toLowerCase();
                    String receivingColorOrFaction = TRAILING_NON_ALPHANUMERIC_PATTERN
                            .matcher(StringUtils.substringBetween(messageLowerCase, "to", " "))
                            .replaceAll("");

                    if ("futureme".equals(receivingColorOrFaction)) {
                        whisperToFutureMe(event, game, sender);
                        GameManager.save(game, "Whisper to future by " + sender.getUserName());
                        return;
                    }

                    boolean future = receivingColorOrFaction.startsWith("future");
                    receivingColorOrFaction =
                            FUTURE.matcher(receivingColorOrFaction).replaceFirst("");
                    if (receivingColorOrFaction.isEmpty()) {
                        return;
                    }

                    receivingColorOrFaction = AliasHandler.resolveFaction(receivingColorOrFaction);
                    if (!Mapper.isValidColor(receivingColorOrFaction)
                            && !Mapper.isValidFaction(receivingColorOrFaction)) {
                        return;
                    }

                    if (game.isWhispersDisabled()) {
                        MessageHelper.sendMessageToChannel(
                                event.getChannel(),
                                Msg.of("fow.whisper.disabled").build(game));
                        message.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                        return;
                    }

                    String messageContent = StringUtils.substringAfter(messageText, " ");
                    if (messageContent.isEmpty()) {
                        message.reply(Msg.of("fow.whisper.empty").build(game))
                                .queue(Consumers.nop(), BotLogger::catchRestError);
                        return;
                    }

                    Player receiver = getPlayer(game, receivingColorOrFaction);
                    if (receiver == null) {
                        MessageHelper.sendMessageToChannel(
                                event.getChannel(),
                                Msg.of("fow.whisper.missing")
                                        .with("target", receivingColorOrFaction)
                                        .build(game));
                        return;
                    }

                    if (future) {
                        whisperToFutureColorOrFaction(event, game, messageContent, sender, receiver);
                    } else {
                        WhisperService.sendWhisper(
                                game, sender, receiver, messageContent, "n", event.getChannel(), event.getGuild());
                        message.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                    }
                    GameManager.save(game, "Whisper");
                })
                .run();

        return true;
    }

    private static Player getPlayer(Game game, String receivingColorOrFaction) {
        for (Player player : game.getRealPlayers()) {
            if (Objects.equals(receivingColorOrFaction, player.getFaction())
                    || Objects.equals(receivingColorOrFaction, player.getColor())) {
                return player;
            }
        }
        return null;
    }

    static Msg scheduledWhisperNotice(Player sender) {
        return Msg.of("fow.whisper.scheduled").with("sender", Arg.player(sender, PlayerForm.FACTION_EMOJI));
    }

    static Msg scheduledSelfWhisperNotice(Player sender) {
        return Msg.of("fow.whisper.scheduledSelf").with("sender", Arg.player(sender, PlayerForm.FACTION_EMOJI));
    }

    private static void whisperToFutureColorOrFaction(
            MessageReceivedEvent event, Game game, String messageContent, Player sender, Player receiver) {
        String futureMsgKey = "futureMessageFor_" + receiver.getFaction() + "_" + sender.getFaction();
        game.setStoredValue(futureMsgKey, game.getStoredValue(futureMsgKey) + "\n\n" + messageContent);
        MessageHelper.sendMessageToChannel(
                event.getChannel(), scheduledWhisperNotice(sender).build(game));
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                sender,
                Msg.of("fow.whisper.future")
                        .with("target", Arg.player(receiver, PlayerForm.REPRESENTATION_NO_PING))
                        .with("body", messageContent)
                        .build(game));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static void whisperToFutureMe(MessageReceivedEvent event, Game game, Player player) {
        String messageContent = StringUtils.substringAfter(event.getMessage().getContentRaw(), " ");

        String previousThoughts = "";
        if (!game.getStoredValue("futureMessageFor" + player.getFaction()).isEmpty()) {
            previousThoughts = game.getStoredValue("futureMessageFor" + player.getFaction()) + "\n\n";
        }
        game.setStoredValue("futureMessageFor" + player.getFaction(), previousThoughts + messageContent);
        MessageHelper.sendMessageToChannel(
                event.getChannel(), scheduledSelfWhisperNotice(player).build(game));
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                player,
                Msg.of("fow.whisper.futureSelf").with("body", messageContent).build(game));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static boolean addFactionEmojiReactionsToMessages(MessageReceivedEvent event, String gameName) {

        ManagedGame managedGame = GameManager.getManagedGame(gameName);

        if (managedGame.getGame().isHiddenAgendaMode()
                && managedGame.getGame().getStoredValue("executiveOrder").isEmpty()
                && managedGame.getGame().getPhaseOfGame().toLowerCase().contains("agenda")) {
            Player player = getPlayer(event, managedGame.getGame());
            if (player == null
                    || !player.isRealPlayer()
                    || event.getChannel().getId().equals(player.getCardsInfoThreadID())
                    || managedGame.isFowMode() && event.getChannel().equals(player.getPrivateChannel())) {
                return false;
            }
            if (!player.isSpeaker()) {
                event.getChannel().getHistory().retrievePast(1).queue(messages -> {
                    var emoji = Emoji.fromFormatted("🤫");
                    messages.getFirst().addReaction(emoji).queue(Consumers.nop(), BotLogger::catchRestError);
                });
            }
        }
        if (!managedGame.isFactionReactMode()
                        && !managedGame.isColorReactMode()
                        && !managedGame.isStratReactMode()
                        && managedGame.getGame().getStoredValue("skulls").isEmpty()
                || managedGame.isFowMode()) {
            return false;
        }
        Game game = managedGame.getGame();
        Player player = getPlayer(event, game);
        if (player == null || !player.isRealPlayer()) {
            return false;
        }
        try {
            event.getChannel().getHistory().retrievePast(2).queue(messages -> {
                if (messages.size() == 2
                        && !event.getMessage()
                                .getAuthor()
                                .getId()
                                .equalsIgnoreCase(messages.get(1).getAuthor().getId())) {
                    if (managedGame.isFactionReactMode()) {
                        var emoji = Emoji.fromFormatted(player.getFactionEmoji());
                        messages.getFirst().addReaction(emoji).queue(Consumers.nop(), BotLogger::catchRestError);
                    }
                    if (!managedGame.getGame().getStoredValue("skulls").isEmpty()) {
                        if (!managedGame
                                .getGame()
                                .getStoredValue(player.getFaction() + "skulls")
                                .isEmpty()) {
                            int skulls = Integer.parseInt(
                                    managedGame.getGame().getStoredValue(player.getFaction() + "skulls"));
                            for (int x = 1; x < skulls + 1; x++) {
                                Emoji emoji;
                                switch (x) {
                                    case 2 -> emoji = MiscEmojis.skull2.asEmoji();
                                    case 3 -> emoji = MiscEmojis.skull3.asEmoji();
                                    case 4 -> emoji = MiscEmojis.skull4.asEmoji();
                                    case 5 -> emoji = MiscEmojis.skull5.asEmoji();
                                    case 6 -> emoji = MiscEmojis.skull6.asEmoji();
                                    default -> emoji = MiscEmojis.skull1.asEmoji();
                                }
                                messages.getFirst()
                                        .addReaction(emoji)
                                        .queue(Consumers.nop(), BotLogger::catchRestError);
                            }
                        }
                    }
                    if (managedGame.isColorReactMode()) {
                        var emoji = ColorEmojis.getColorEmoji(player.getColor()).asEmoji();
                        messages.getFirst().addReaction(emoji).queue(Consumers.nop(), BotLogger::catchRestError);
                    }
                    if (managedGame.isStratReactMode()) {
                        if (game.getPhaseOfGame().contains("action")
                                && !game.isHomebrewSCMode()
                                && player.getLowestSC() != 100) {

                            for (Integer sc : player.getSCs()) {
                                var emoji2 = CardEmojis.getSCFrontFromInteger(sc);
                                if (game.getPlayedSCs().contains(sc)) {
                                    emoji2 = CardEmojis.getSCBackFromInteger(sc);
                                }
                                if (emoji2 != null && emoji2.asEmoji() != null) {
                                    var demoji2 = emoji2.asEmoji();
                                    messages.getFirst()
                                            .addReaction(demoji2)
                                            .queue(Consumers.nop(), BotLogger::catchRestError);
                                }
                            }
                        }
                    }
                }
            });
        } catch (Exception e) {
            BotLogger.error("Reading previous message", e);
        }
        return true;
    }

    /**
     * replicate messages in combat threads so that observers can see
     */
    private static void handleFogOfWarCombatThreadMirroring(MessageReceivedEvent event) {
        if (shouldSkipEvent(event)) {
            return;
        }
        FOWCombatThreadMirroring.mirrorEvent(event);
    }

    private static boolean shouldSkipEvent(MessageReceivedEvent event) {
        return hasFowServers()
                && isNotInFowServers(event)
                && isDifferentCommunityPlayGuild(event)
                && JdaService.isProduction();
    }

    private static boolean hasFowServers() {
        return !JdaService.fowServers.isEmpty();
    }

    private static boolean isNotInFowServers(MessageReceivedEvent event) {
        return !JdaService.fowServers.contains(event.getGuild());
    }

    private static boolean isDifferentCommunityPlayGuild(MessageReceivedEvent event) {
        return JdaService.guildCommunityPlays != null
                && !JdaService.guildCommunityPlays
                        .getId()
                        .equals(event.getGuild().getId());
    }
}
