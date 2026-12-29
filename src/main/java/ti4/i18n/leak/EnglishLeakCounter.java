package ti4.i18n.leak;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.Channel;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.commands.GameStateContainer;
import ti4.discord.interactions.commands.Subcommand;
import ti4.game.persistence.GameManager;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.service.game.GameNameService;
import ti4.service.statistics.SREStats;

@UtilityClass
public class EnglishLeakCounter {

    private static final int MAX_REPORTED_ORIGINS = 25;

    private static final Pattern LAMBDA_NAME = Pattern.compile("lambda\\$(.+)\\$\\d+");
    private static final Pattern GENERAL_REPLY_CLASSES =
            Pattern.compile("ti4\\.(?:service\\.statistics\\.(?!StatisticsOptInOut)|helpers\\.SearchGameHelper\\b"
                    + "|discord\\.interactions\\.buttons\\.handlers\\.options\\.PingIntervalButtonHandler\\b)");
    private static final Set<String> SENDING_CLASSES = Set.of("MessageHelper", "EmbedMessages", "EnglishLeakCounter");
    private static final Set<String> CLASSES_SENDING_PLAYER_TEXT = Set.of(
            "AnonymousCommsService",
            "LoreEffects",
            "LoreReportBatch",
            "LoreService",
            "MessageListener",
            "NotepadButtonHandler",
            "RoundSummaryHelper",
            "WhisperService");

    private static final Map<String, Long> LEAKS_BY_ORIGIN = new ConcurrentHashMap<>();
    private static final AtomicLong CHECKED_MESSAGES = new AtomicLong();

    public static void check(@Nullable Channel channel, @Nullable String text, @Nullable Collection<Button> buttons) {
        check(channel, text, buttons, null);
    }

    public static void checkEmbeds(@Nullable Channel channel, @Nullable Collection<MessageEmbed> embeds) {
        check(channel, null, null, embeds);
    }

    public static void check(
            @Nullable Channel channel,
            @Nullable String text,
            @Nullable Collection<Button> buttons,
            @Nullable Collection<MessageEmbed> embeds) {
        try {
            if (isInRussianGame(channel) && !answersInClientLanguage()) {
                origin().ifPresent(origin -> count(origin, text, buttons, embeds));
            }
        } catch (RuntimeException e) {
            BotLogger.error("Could not check a message for English text: " + e);
        }
    }

    private static boolean answersInClientLanguage() {
        List<Class<?>> callers = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE)
                .walk(frames -> frames.<Class<?>>map(StackWalker.StackFrame::getDeclaringClass)
                        .toList());
        if (callers.stream().anyMatch(GameStateContainer.class::isAssignableFrom)) return false;
        return callers.stream().anyMatch(EnglishLeakCounter::isGeneralReplyClass);
    }

    private static boolean isGeneralReplyClass(Class<?> caller) {
        return Subcommand.class.isAssignableFrom(caller)
                || GENERAL_REPLY_CLASSES.matcher(caller.getName()).lookingAt();
    }

    private static boolean isInRussianGame(@Nullable Channel channel) {
        if (channel == null || channel.getName() == null || !GameManager.isGameListLoaded()) return false;
        String gameName = GameNameService.getGameNameFromChannel(channel);
        return gameName != null && Lang.of(GameManager.getManagedGame(gameName)) == SupportedLanguage.RU;
    }

    private static void count(
            String origin,
            @Nullable String text,
            @Nullable Collection<Button> buttons,
            @Nullable Collection<MessageEmbed> embeds) {
        boolean containsEnglish =
                EnglishText.hasEnglishPhrase(text) || hasEnglishLabel(buttons) || hasEnglishEmbed(embeds);
        CHECKED_MESSAGES.incrementAndGet();
        SREStats.incrementLocalizedMessageCount(containsEnglish);
        if (containsEnglish) {
            LEAKS_BY_ORIGIN.merge(origin, 1L, Long::sum);
        }
    }

    private static boolean hasEnglishLabel(@Nullable Collection<Button> buttons) {
        return buttons != null
                && buttons.stream()
                        .filter(Objects::nonNull)
                        .map(Button::getLabel)
                        .anyMatch(EnglishText::isEnglishLabel);
    }

    private static boolean hasEnglishEmbed(@Nullable Collection<MessageEmbed> embeds) {
        return embeds != null
                && embeds.stream()
                        .filter(Objects::nonNull)
                        .flatMap(EnglishLeakCounter::textsOf)
                        .anyMatch(EnglishText::hasEnglishPhrase);
    }

    static Stream<String> textsOf(MessageEmbed embed) {
        Stream<String> main = Stream.of(
                embed.getTitle(),
                embed.getDescription(),
                embed.getAuthor() == null ? null : embed.getAuthor().getName(),
                embed.getFooter() == null ? null : embed.getFooter().getText());
        Stream<String> fields =
                embed.getFields().stream().flatMap(field -> Stream.of(field.getName(), field.getValue()));
        return Stream.concat(main, fields).filter(Objects::nonNull);
    }

    private static Optional<String> origin() {
        return StackWalker.getInstance()
                .walk(frames -> frames.filter(EnglishLeakCounter::isCaller).findFirst())
                .filter(frame -> !CLASSES_SENDING_PLAYER_TEXT.contains(className(frame)))
                .map(frame -> className(frame) + "." + methodName(frame) + ":" + frame.getLineNumber());
    }

    private static boolean isCaller(StackWalker.StackFrame frame) {
        return frame.getClassName().startsWith("ti4.") && !SENDING_CLASSES.contains(className(frame));
    }

    private static String className(StackWalker.StackFrame frame) {
        return StringUtils.substringAfterLast(StringUtils.substringBefore(frame.getClassName(), "$"), ".");
    }

    private static String methodName(StackWalker.StackFrame frame) {
        Matcher lambda = LAMBDA_NAME.matcher(frame.getMethodName());
        return lambda.matches() ? lambda.group(1) : frame.getMethodName();
    }

    public static Optional<String> drainReport() {
        long checked = CHECKED_MESSAGES.getAndSet(0);
        List<Map.Entry<String, Long>> leaks = drainLeaks();
        if (checked == 0 || leaks.isEmpty()) return Optional.empty();

        long leaked = leaks.stream().mapToLong(Map.Entry::getValue).sum();
        String summary = "**English text in Russian games:** " + leaked + " of " + checked + " messages ("
                + Math.round(100.0 * leaked / checked) + "%). Places in the code that sent it: " + leaks.size() + ".";
        Stream<String> lines = leaks.stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(MAX_REPORTED_ORIGINS)
                .map(leak -> "- " + leak.getValue() + "× `" + leak.getKey() + "`");
        return Optional.of(
                String.join("\n", Stream.concat(Stream.of(summary), lines).toList()));
    }

    private static List<Map.Entry<String, Long>> drainLeaks() {
        return List.copyOf(LEAKS_BY_ORIGIN.keySet()).stream()
                .map(origin -> Map.entry(origin, LEAKS_BY_ORIGIN.remove(origin)))
                .toList();
    }
}
