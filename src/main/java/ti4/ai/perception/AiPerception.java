package ti4.ai.perception;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.utils.TimeUtil;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.AiSettings;
import ti4.ai.actuation.AiActuator;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.tactical.NeutralCombat;
import ti4.discord.JdaService;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.GameClock;
import ti4.logging.BotLogger;
import ti4.message.GameMessage;
import ti4.service.strategycard.StrategyCardMessageService;

@UtilityClass
public class AiPerception {

    public static final String DELEGATION_PREFIX = "aiSeatPick_";
    private static final int COMBAT_THREADS_TO_READ = 2;
    private static final long STRATEGY_THREAD_WINDOW_MILLIS = 15 * 60_000L;
    public static final String OFFER_REJECTED = "has been rejected";
    public static final String LEADERSHIP_RIDER_PAYOUT = " resolve _Leadership Rider_ by using the button";
    private static final Pattern SYSTEM_POSITION = Pattern.compile("-system-([^-]+)-turn-");
    private static final Pattern THREAD_PARTIES = Pattern.compile("-turn-\\d+-(.+?)-vs-(.+)$");

    private record CombatThread(String name, long latestMessageId, List<AiPrompt> prompts) {}

    public static final class Snapshot {
        private final Game game;
        private final Map<String, List<AiPrompt>> privateThreads = new HashMap<>();
        private final List<AiPrompt> main = new ArrayList<>();
        private final List<AiPrompt> strategyThreads = new ArrayList<>();
        private final List<CombatThread> combatThreads = new ArrayList<>();

        Snapshot(Game game) {
            this.game = game;
        }

        public List<AiPrompt> promptsFor(Player seat, Set<String> publicWindowPrefixes) {
            List<AiPrompt> prompts = new ArrayList<>();
            String faction = seat.getFaction();
            for (AiPrompt prompt : privateThreads.getOrDefault(seat.getUserID(), List.of())) {
                if (isRelevantInPrivateThread(prompt, faction, publicWindowPrefixes)) {
                    prompts.add(prompt);
                }
            }
            for (AiPrompt prompt : main) {
                if (isRelevant(PromptSource.PUBLIC, prompt.buttons(), faction, publicWindowPrefixes)
                        || prompt.isTableTalk()
                        || isLeadershipRiderPayout(prompt)) {
                    prompts.add(prompt);
                }
            }
            for (AiPrompt prompt : strategyThreads) {
                if (isRelevant(PromptSource.PUBLIC, prompt.buttons(), faction, Set.of())) {
                    prompts.add(prompt);
                }
            }
            combatThreads.stream()
                    .filter(thread -> involves(game, seat, thread.name()))
                    .sorted(Comparator.comparingLong(CombatThread::latestMessageId)
                            .reversed())
                    .limit(COMBAT_THREADS_TO_READ)
                    .forEach(thread -> thread.prompts().stream()
                            .filter(prompt -> isRelevant(
                                    PromptSource.COMBAT_THREAD, prompt.buttons(), faction, publicWindowPrefixes))
                            .forEach(prompts::add));
            return prompts;
        }

        public List<AiPrompt> publicPrompts(Predicate<PromptButton> wanted) {
            return main.stream()
                    .filter(prompt -> prompt.firstEnabled(wanted).isPresent())
                    .sorted(Comparator.comparingLong(AiPrompt::createdAtMillis).reversed())
                    .toList();
        }
    }

    public static List<AiPrompt> collect(Game game, Player seat, Set<String> publicWindowPrefixes) {
        return read(game, List.of(seat)).promptsFor(seat, publicWindowPrefixes);
    }

    public static Snapshot read(Game game, List<Player> seats) {
        Snapshot snapshot = new Snapshot(game);
        if (JdaService.jda == null) return snapshot;
        String botId = JdaService.jda.getSelfUser().getId();
        for (Player seat : seats) {
            ThreadChannel privateThread = privateThread(seat);
            if (privateThread != null) {
                snapshot.privateThreads.put(seat.getUserID(), read(privateThread, botId, PromptSource.AI_THREAD));
            }
        }
        TextChannel main = game.getMainGameChannel();
        if (main == null) return snapshot;
        List<Message> mainHistory = readHistory(main, PromptSource.PUBLIC);
        snapshot.main.addAll(promptsIn(mainHistory, botId, PromptSource.PUBLIC));
        snapshot.main.addAll(pendingStrategyCardPrompts(game, seats, main, mainHistory, botId));
        for (ThreadChannel strategyThread : recentStrategyThreads(game)) {
            snapshot.strategyThreads.addAll(read(strategyThread, botId, PromptSource.PUBLIC));
        }
        for (ThreadChannel combat : ongoingCombatThreads(game, main, seats)) {
            snapshot.combatThreads.add(new CombatThread(
                    combat.getName(),
                    combat.getLatestMessageIdLong(),
                    read(combat, botId, PromptSource.COMBAT_THREAD)));
        }
        return snapshot;
    }

    private static List<AiPrompt> pendingStrategyCardPrompts(
            Game game, List<Player> seats, TextChannel main, List<Message> mainHistory, String botId) {
        List<AiPrompt> prompts = new ArrayList<>();
        for (int initiative : game.getPlayedSCs()) {
            if (seats.stream()
                    .noneMatch(seat -> !seat.getSCs().contains(initiative) && !seat.hasFollowedSC(initiative))) {
                continue;
            }
            StrategyCardMessageService.getStrategyCardMessage(game.getName(), game.getRound(), initiative)
                    .map(GameMessage::messageId)
                    .filter(id -> mainHistory.stream().noneMatch(message -> id.equals(message.getId())))
                    .flatMap(id -> AiActuator.retrieve(main, id))
                    .flatMap(message -> promptOf(message, botId, PromptSource.PUBLIC))
                    .filter(prompt ->
                            prompt.enabledHandler("sc_no_follow_" + initiative).isPresent())
                    .ifPresent(prompts::add);
        }
        prompts.sort(Comparator.comparingLong(AiPrompt::createdAtMillis).reversed());
        return prompts;
    }

    static List<ThreadChannel> recentStrategyThreads(Game game) {
        long cutoff = GameClock.currentTimeMillis() - STRATEGY_THREAD_WINDOW_MILLIS;
        try {
            return game.getPlayedSCs().stream()
                    .map(initiative -> ButtonHelper.getRightStratThread(game, ButtonHelper.getStratName(initiative)))
                    .filter(Objects::nonNull)
                    .filter(thread -> !thread.isArchived())
                    .filter(thread -> TimeUtil.getTimeCreated(thread.getLatestMessageIdLong())
                                    .toInstant()
                                    .toEpochMilli()
                            >= cutoff)
                    .distinct()
                    .toList();
        } catch (RuntimeException e) {
            BotLogger.warning("AI players could not find the strategy card threads: " + e.getMessage());
            return List.of();
        }
    }

    @Nullable
    public static ThreadChannel privateThread(Player seat) {
        String threadId = seat.getCardsInfoThreadID();
        if (JdaService.jda != null && StringUtils.isNumeric(threadId)) {
            ThreadChannel cached = JdaService.jda.getThreadChannelById(threadId);
            if (cached != null) return cached;
        }
        return seat.getCardsInfoThread();
    }

    static boolean kept(PromptSource source, List<PromptButton> buttons, String content) {
        if (source == PromptSource.COMBAT_THREAD) return true;
        if (source == PromptSource.AI_THREAD && content != null && content.contains(OFFER_REJECTED)) return true;
        if (source != PromptSource.PUBLIC) return false;
        return AiPrompt.isTableTalk(buttons, content) || (content != null && content.contains(LEADERSHIP_RIDER_PAYOUT));
    }

    static boolean isRelevantInPrivateThread(AiPrompt prompt, String faction, Set<String> prefixes) {
        return isRelevant(PromptSource.AI_THREAD, prompt.buttons(), faction, prefixes) || isRejectionNotice(prompt);
    }

    public static boolean isLeadershipRiderPayout(AiPrompt prompt) {
        return prompt.source() == PromptSource.PUBLIC
                && prompt.buttons().isEmpty()
                && prompt.content() != null
                && prompt.content().contains(LEADERSHIP_RIDER_PAYOUT);
    }

    public static boolean isRejectionNotice(AiPrompt prompt) {
        return prompt.source() == PromptSource.AI_THREAD
                && prompt.buttons().isEmpty()
                && prompt.content() != null
                && prompt.content().contains(OFFER_REJECTED);
    }

    static boolean isRelevant(PromptSource source, List<PromptButton> buttons, String faction, Set<String> prefixes) {
        if (buttons.stream().anyMatch(button -> button.handlerId().startsWith(DELEGATION_PREFIX))) return false;
        if (source == PromptSource.COMBAT_THREAD) return true;
        if (buttons.isEmpty()) return false;
        if (source == PromptSource.AI_THREAD) return true;
        return buttons.stream()
                .anyMatch(button -> button.isOwnedBy(faction)
                        || (button.isUnowned() && prefixes.stream().anyMatch(button.handlerId()::startsWith)));
    }

    private static List<AiPrompt> read(MessageChannel channel, String botId, PromptSource source) {
        return promptsIn(readHistory(channel, source), botId, source);
    }

    private static List<Message> readHistory(MessageChannel channel, PromptSource source) {
        try {
            int size = source == PromptSource.COMBAT_THREAD ? AiSettings.COMBAT_HISTORY_SIZE : AiSettings.HISTORY_SIZE;
            return channel.getHistory().retrievePast(size).complete();
        } catch (RuntimeException e) {
            BotLogger.warning("AI players could not read " + channel.getName() + ": " + e.getMessage());
            return List.of();
        }
    }

    private static List<AiPrompt> promptsIn(List<Message> history, String botId, PromptSource source) {
        return history.stream()
                .map(message -> promptOf(message, botId, source))
                .flatMap(Optional::stream)
                .toList();
    }

    private static Optional<AiPrompt> promptOf(Message message, String botId, PromptSource source) {
        boolean fromBot = botId.equals(message.getAuthor().getId());
        if (!fromBot && source != PromptSource.COMBAT_THREAD) return Optional.empty();
        List<PromptButton> buttons = fromBot ? buttonsOf(message) : List.of();
        String content = fromBot ? message.getContentRaw() : "";
        if (buttons.isEmpty() && !kept(source, buttons, content)) return Optional.empty();
        return Optional.of(new AiPrompt(
                message.getChannelId(),
                message.getId(),
                source,
                content,
                buttons,
                message.getTimeCreated().toInstant().toEpochMilli()));
    }

    static List<PromptButton> buttonsOf(Message message) {
        List<PromptButton> buttons = new ArrayList<>();
        int index = 0;
        for (Button button : message.getComponentTree().findAll(Button.class)) {
            if (button.getCustomId() != null) buttons.add(PromptButton.of(index, button));
            index++;
        }
        return buttons;
    }

    private static List<ThreadChannel> ongoingCombatThreads(Game game, TextChannel main, List<Player> seats) {
        String prefix = game.getName() + "-round-";
        List<ThreadChannel> candidates = main.getThreadChannels().stream()
                .filter(thread ->
                        thread.getName().startsWith(prefix) && thread.getName().contains("-vs-"))
                .filter(thread -> !thread.isArchived())
                .toList();
        Map<String, Long> idsByName = new HashMap<>();
        candidates.forEach(thread -> idsByName.merge(thread.getName(), thread.getIdLong(), Math::max));
        Set<String> newest = new HashSet<>(newestPerPair(game, idsByName));
        return candidates.stream()
                .filter(thread -> newest.contains(thread.getName()))
                .filter(thread -> seats.stream().anyMatch(seat -> involves(game, seat, thread.getName())))
                .sorted(Comparator.comparingLong(ThreadChannel::getLatestMessageIdLong)
                        .reversed())
                .limit((long) COMBAT_THREADS_TO_READ * Math.max(1, seats.size()))
                .toList();
    }

    private static boolean involves(Game game, Player seat, String threadName) {
        return ((threadName.contains(seat.getFaction()) || threadName.contains(seat.getColor()))
                        && isOngoing(game, seat, threadName))
                || NeutralCombat.watches(game, seat, threadName);
    }

    static boolean isOngoing(Game game, Player seat, String threadName) {
        Matcher matcher = SYSTEM_POSITION.matcher(threadName);
        if (!matcher.find()) return false;
        Tile tile = game.getTileByPosition(matcher.group(1));
        if (tile == null) return false;
        List<Player> named = participants(game, threadName).stream()
                .filter(other -> other != seat)
                .toList();
        if (opposesSeat(seat, named, ButtonHelper.getPlayersWithShipsInTheSystem(game, tile))) return true;
        for (Planet planet : tile.getPlanetUnitHolders()) {
            if (opposesSeat(seat, named, ButtonHelper.getPlayersWithUnitsOnAPlanet(game, planet))) return true;
        }
        return false;
    }

    private static boolean opposesSeat(Player seat, List<Player> named, List<Player> present) {
        if (!present.contains(seat)) return false;
        return present.stream().anyMatch(other -> other != seat && (named.isEmpty() || named.contains(other)));
    }

    static List<String> newestPerPair(Game game, Map<String, Long> threadIdsByName) {
        Map<String, String> newestByPair = new HashMap<>();
        threadIdsByName.forEach((name, id) -> newestByPair.merge(
                pairKey(game, name),
                name,
                (kept, other) -> threadIdsByName.get(other) > threadIdsByName.get(kept) ? other : kept));
        return List.copyOf(newestByPair.values());
    }

    private static String pairKey(Game game, String threadName) {
        List<Player> pair = participants(game, threadName);
        if (pair.isEmpty()) return threadName;
        String factions = pair.stream().map(Player::getFaction).sorted().collect(Collectors.joining("+"));
        return StringUtils.substringBefore(threadName, "-turn-") + "|" + factions;
    }

    private static List<Player> participants(Game game, String threadName) {
        Matcher matcher = THREAD_PARTIES.matcher(threadName);
        if (!matcher.find()) return List.of();
        return game.getPlayers().values().stream()
                .filter(player -> startsWithName(matcher.group(1), player) || startsWithName(matcher.group(2), player))
                .toList();
    }

    private static boolean startsWithName(String side, Player player) {
        return (player.getFaction() != null && side.startsWith(player.getFaction()))
                || (player.getColor() != null && side.startsWith(player.getColor()));
    }
}
