package ti4.service.fow;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.thirtyk.ThirtyKTransactions;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.option.FOWOptionService.FOWOption;

@UtilityClass
public class FowCommunicationThreadService {

    private static final String YES_CHAR = "↔";
    private static final String NO_CHAR = "X";
    private static final String GUILD_SHIPS = "guild_ships";
    private static final String COLOR_SEPARATOR = "-";
    static final String ENCOUNTERED_KEY_PREFIX = "fowCommsEncountered_";
    public static final Pattern THREAD_NAME_PATTERN =
            Pattern.compile("^(\\w+)\\s*(?:" + YES_CHAR + "|" + NO_CHAR + ")\\s*(\\w+)");

    private static final Map<String, Boolean> validationRunning = new HashMap<>();

    public static boolean isActive(Game game) {
        return game.isFowMode() && game.getFowOption(FOWOption.MANAGED_COMMS);
    }

    public static void checkAllCommThreads(Game game) {
        checkNewCommPartners(game, null);
    }

    public static void checkNewCommPartners(Game game, Player player) {
        if (!AnonymousCommsService.isActive(game) && !isActive(game)) return;
        Map<Player, Set<Player>> basePartners = recordEncounters(game);
        if (AnonymousCommsService.isActive(game)) {
            AnonymousCommsService.refreshPartners(game, basePartners);
            return;
        }

        Set<String> checkedPairs = new HashSet<>();
        getGameThreadChannels(game).thenAccept(threads -> {
            for (Player p : game.getRealPlayers()) {
                Set<Player> commPartners = getCommPartners(game, p);
                Map<ThreadChannel, Player> commThreadsWithPlayer = findPlayersCommThreads(game, threads, p);
                validateCommPartners(p, commPartners, commThreadsWithPlayer, checkedPairs, game);

                // If checking from a specific player perspective, check for new comm partners
                if (player != null && player == p) {
                    Set<Player> newCommPartners = findNewCommPartners(player, commPartners, commThreadsWithPlayer);
                    if (!newCommPartners.isEmpty()) {
                        MessageHelper.sendMessageToChannelWithButton(
                                player.getPrivateChannel(),
                                Msg.of("fow.newCommsAvailable").build(game),
                                Buttons.blue(
                                        "fowComms_"
                                                + newCommPartners.stream()
                                                        .map(Player::getColor)
                                                        .collect(Collectors.joining("-")),
                                        Msg.of("fow.comms.open.button"),
                                        Lang.of(game)));
                    }
                }
            }
        });
    }

    private static boolean areAllowedToTalkInAgenda(Game game) {
        return game.getPhaseOfGame().startsWith("agenda")
                && game.getFowOption(FOWOption.ALLOW_AGENDA_COMMS)
                && !game.isHiddenAgendaMode();
    }

    private static boolean isHiddenAgenda(Game game) {
        return game.getPhaseOfGame().startsWith("agenda") && game.isHiddenAgendaMode();
    }

    static Set<Player> getCommPartners(Game game, Player player) {
        return getCommPartners(game, player, null);
    }

    static Set<Player> getCommPartners(Game game, Player player, @Nullable Set<Player> basePartners) {
        if (areAllowedToTalkInAgenda(game)) {
            Set<Player> allPlayers = new HashSet<>(game.getRealPlayers());
            allPlayers.remove(player);
            return allPlayers;
        }
        Set<Player> commPartners = new HashSet<>(basePartners == null ? baseCommPartners(game, player) : basePartners);
        commPartners.addAll(ThirtyKTransactions.partnersOf(game, player));
        if (AnonymousCommsService.isActive(game) && hasGuildShips(player)) {
            commPartners.addAll(guildShipsPartners(game, player));
        }
        return commPartners;
    }

    static boolean hasGuildShips(Player player) {
        return player.hasAbility(GUILD_SHIPS);
    }

    private static Set<Player> baseCommPartners(Game game, Player player) {
        Set<Player> commPartners = new HashSet<>(player.getNeighbouringPlayers(true));
        if (player.hasSpaceStation()) {
            game.getRealPlayers().stream()
                    .filter(p -> p.hasSpaceStation() && !p.equals(player))
                    .forEach(commPartners::add);
        }
        return commPartners;
    }

    private static Set<Player> guildShipsPartners(Game game, Player player) {
        Set<String> encountered = encounteredColors(game, player);
        return game.getRealPlayers().stream()
                .filter(other -> !other.equals(player) && encountered.contains(other.getColor()))
                .collect(Collectors.toSet());
    }

    public static Set<String> encounteredColors(Game game, Player player) {
        String stored = game.getStoredValue(ENCOUNTERED_KEY_PREFIX + player.getColor());
        return Arrays.stream(stored.split(COLOR_SEPARATOR))
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    static Map<Player, Set<Player>> recordEncounters(Game game) {
        Map<Player, Set<Player>> basePartners = new HashMap<>();
        for (Player player : game.getRealPlayers()) {
            Set<Player> partners = baseCommPartners(game, player);
            basePartners.put(player, partners);
            Set<String> encountered = encounteredColors(game, player);
            partners.stream().filter(Player::isRealPlayer).map(Player::getColor).forEach(encountered::add);
            if (encountered.isEmpty()) continue;
            game.setStoredValue(ENCOUNTERED_KEY_PREFIX + player.getColor(), String.join(COLOR_SEPARATOR, encountered));
        }
        return basePartners;
    }

    public static CompletableFuture<List<ThreadChannel>> getGameThreadChannels(Game game) {
        CompletableFuture<List<ThreadChannel>> future = new CompletableFuture<>();

        List<ThreadChannel> result = new ArrayList<>(game.getMainGameChannel().getThreadChannels());

        game.getMainGameChannel()
                .retrieveArchivedPrivateThreadChannels()
                .queue(
                        pagination -> {
                            result.addAll(pagination);
                            future.complete(result);
                        },
                        future::completeExceptionally);

        return future;
    }

    public static void deleteManagedThreads(Game game, MessageChannel feedback) {
        getGameThreadChannels(game).thenAccept(threads -> {
            for (ThreadChannel thread : threads) {
                if (!THREAD_NAME_PATTERN.matcher(thread.getName()).find()) continue;
                String threadName = thread.getName();
                thread.delete()
                        .onErrorFlatMap(err -> {
                            MessageHelper.sendMessageToChannel(
                                    feedback,
                                    Msg.of("fow.fowCommunicationThread.errorDeletingThread")
                                            .with("threadName", String.valueOf(threadName))
                                            .with("error", String.valueOf(err.getMessage()))
                                            .build(game));
                            return null;
                        })
                        .queueAfter(1, TimeUnit.SECONDS);
                MessageHelper.sendMessageToChannel(
                        feedback,
                        Msg.of("fow.fowCommunicationThread.deletedThread")
                                .with("threadName", String.valueOf(threadName))
                                .build(game));
            }
        });
    }

    public static Optional<ThreadChannel> findOpenCommThread(Game game, Player p1, Player p2) {
        if (!isActive(game) || p1 == null || p2 == null || game.getMainGameChannel() == null) {
            return Optional.empty();
        }
        return game.getMainGameChannel().getThreadChannels().stream()
                .filter(thread -> !thread.getName().contains(NO_CHAR))
                .filter(thread -> isThreadForPair(game, thread, p1, p2))
                .findFirst();
    }

    private static boolean isThreadForPair(Game game, ThreadChannel thread, Player p1, Player p2) {
        Matcher matcher = THREAD_NAME_PATTERN.matcher(thread.getName());
        if (!matcher.find()) {
            return false;
        }
        Player a = game.getPlayerFromColorOrFaction(matcher.group(1));
        Player b = game.getPlayerFromColorOrFaction(matcher.group(2));
        return (p1.equals(a) && p2.equals(b)) || (p1.equals(b) && p2.equals(a));
    }

    // TODO: pair parsing duplicated in findPlayersCommThreads, isThreadForPair, DeleteFOWCommThreads.
    private static Map<ThreadChannel, Player> findPlayersCommThreads(
            Game game, List<ThreadChannel> threads, Player player) {
        Map<ThreadChannel, Player> threadMap = new HashMap<>();
        for (ThreadChannel thread : threads) {
            Matcher matcher = THREAD_NAME_PATTERN.matcher(thread.getName());
            if (matcher.find()) {
                Player p1 = game.getPlayerFromColorOrFaction(matcher.group(1));
                Player p2 = game.getPlayerFromColorOrFaction(matcher.group(2));
                if (p1 != null && p2 != null && (player.equals(p1) || player.equals(p2))) {
                    threadMap.put(thread, player.equals(p1) ? p2 : p1);
                }
            }
        }
        return threadMap;
    }

    private static void validateCommPartners(
            Player player,
            Set<Player> commPartners,
            Map<ThreadChannel, Player> commThreads,
            Set<String> checkedPairs,
            Game game) {
        if (validationRunning.getOrDefault(game.getName(), false)) {
            return;
        }
        validationRunning.put(game.getName(), true);
        try {
            boolean areAllowedToTalkInAgenda = areAllowedToTalkInAgenda(game);
            for (Entry<ThreadChannel, Player> thread : commThreads.entrySet()) {
                ThreadChannel threadChannel = thread.getKey();
                String threadName = thread.getKey().getName();
                Player otherPlayer = thread.getValue();

                String pairKey = Stream.of(player.getColor(), otherPlayer.getColor())
                        .sorted()
                        .collect(Collectors.joining("-"));
                if (checkedPairs.contains(pairKey)) {
                    continue; // Skip if we already checked this pair
                }
                checkedPairs.add(pairKey);

                boolean areAbleToCommunicate = commPartners.contains(otherPlayer);
                boolean threadLocked = threadName.contains(NO_CHAR);

                Msg notice = Msg.of("fow.comms.access")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("other", Arg.player(otherPlayer, PlayerForm.REPRESENTATION_NO_PING));
                if (!threadLocked && isHiddenAgenda(game)) {
                    // Reminder of Hidden Agenda mode
                    threadChannel
                            .getManager()
                            .setArchived(false)
                            .queue(success -> threadChannel
                                    .sendMessage(Msg.of("fow.comms.hidden").build(game))
                                    .queue(Consumers.nop(), BotLogger::catchRestError));
                } else if (areAbleToCommunicate && threadLocked) {
                    // Allow talking
                    threadChannel
                            .getManager()
                            .setArchived(false)
                            .queue(success -> threadChannel
                                    .getManager()
                                    .setName(threadName.replace(NO_CHAR, YES_CHAR))
                                    .queue(nameUpdated -> threadChannel
                                            .sendMessage(notice.with(
                                                            "state",
                                                            Arg.choice(
                                                                    areAllowedToTalkInAgenda ? "agenda" : "regained"))
                                                    .build(game))
                                            .queue(Consumers.nop(), BotLogger::catchRestError)));

                } else if (!areAbleToCommunicate && !threadLocked) {
                    // Deny talking
                    threadChannel
                            .getManager()
                            .setArchived(false)
                            .queue(success -> threadChannel
                                    .getManager()
                                    .setName(threadName.replace(YES_CHAR, NO_CHAR))
                                    .queue(nameUpdated -> threadChannel
                                            .sendMessage(
                                                    notice.with("state", "lost").build(game))
                                            .queue(Consumers.nop(), BotLogger::catchRestError)));
                }
            }
        } finally {
            validationRunning.remove(game.getName());
        }
    }

    private static Set<Player> findNewCommPartners(
            Player player, Set<Player> commPartners, Map<ThreadChannel, Player> commThreads) {
        Set<Player> newCommPartners = new HashSet<>();
        for (Player commPartner : commPartners) {
            boolean hasExistingThread = commThreads.values().stream().anyMatch(p -> p.equals(commPartner));
            if (!hasExistingThread) {
                newCommPartners.add(commPartner);
            }
        }

        return newCommPartners;
    }

    @ButtonHandler(value = "fowComms_", save = false)
    public static void showComms(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (String color : buttonID.replace("fowComms_", "").split("-")) {
            buttons.add(Buttons.blue("fowCommsSuggest_" + color, StringUtils.capitalize(color)));
        }
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        String msg = Msg.of("fow.comms.choose").build(player);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
    }

    @ButtonHandler("fowCommsAccept_")
    public static void acceptComms(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String color = buttonID.replace("fowCommsAccept_", "");
        Player inviteePlayer = game.getPlayerFromColorOrFaction(color);

        String threadName = StringUtils.capitalize(inviteePlayer.getColor()) + " " + YES_CHAR + " "
                + StringUtils.capitalize(player.getColor());
        game.getMainGameChannel()
                .createThreadChannel(threadName, true)
                .setAutoArchiveDuration(ThreadChannel.AutoArchiveDuration.TIME_1_WEEK)
                .queue(t -> MessageHelper.sendMessageToChannel(
                        t,
                        Msg.of("fow.comms.opened")
                                .with("first", inviteePlayer.getRepresentation(true, true, false, true))
                                .with("second", player.getRepresentation(true, true, false, true))
                                .with("gm", GMService.gmPing(game))
                                .build(game)));

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("fow.comms.accepted")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("sender", Arg.player(inviteePlayer, PlayerForm.REPRESENTATION_NO_PING))
                        .build(player));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("fowCommsSuggest_")
    public static void suggestComms(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String color = buttonID.replace("fowCommsSuggest_", "");
        Player targetPlayer = game.getPlayerFromColorOrFaction(color);
        if (targetPlayer != null) {
            String msg = Msg.of("fow.comms.invited")
                    .with("target", Arg.player(targetPlayer, PlayerForm.UNFOGGED))
                    .with("sender", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                    .build(targetPlayer);
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    "fowCommsAccept_" + player.getColor(), Msg.of("common.accept.button"), Lang.of(targetPlayer)));
            buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(targetPlayer.getCorrectChannel(), msg, buttons);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("fow.comms.sent")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .with("target", Arg.player(targetPlayer, PlayerForm.REPRESENTATION_NO_PING))
                            .build(player));
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("fow.fowCommunicationThread.playerWasNotFound")
                            .with("color", String.valueOf(color))
                            .build(game));
        }
    }
}
