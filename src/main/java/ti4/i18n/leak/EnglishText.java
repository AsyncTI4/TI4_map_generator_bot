package ti4.i18n.leak;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import ti4.i18n.SearchText;

@UtilityClass
class EnglishText {

    private static final int MIN_PHRASE_WORDS = 3;
    private static final int MIN_PROSE_WORDS = 2;
    private static final int MIN_CAPITALS_WORD_LENGTH = 4;

    private static final Pattern PROTECTED =
            Pattern.compile("```[\\s\\S]*?```|`[^`\\n]*`|<[^<>\\s]*>|https?://[^\\s<>()\\[\\]{}]+|:[A-Za-z0-9_~+-]+:");
    private static final Pattern PHRASE_BREAK = Pattern.compile("[\\n\\p{IsCyrillic}]+");
    private static final Pattern WORD_BREAK = Pattern.compile("[^\\p{L}'’]+");

    private static final Set<String> WORDS_ALSO_IN_NAMES =
            Set.of("a", "an", "and", "at", "by", "for", "from", "in", "of", "on", "or", "the", "to", "with");

    private static final Set<String> LABEL_WORDS = Set.of(
            "abstain",
            "accept",
            "activate",
            "add",
            "assign",
            "ban",
            "build",
            "cancel",
            "change",
            "choose",
            "click",
            "close",
            "confirm",
            "continue",
            "convert",
            "decline",
            "delete",
            "discard",
            "done",
            "draw",
            "edit",
            "end",
            "exhaust",
            "explore",
            "fighter",
            "fighters",
            "finish",
            "flip",
            "follow",
            "gain",
            "get",
            "give",
            "hit",
            "hits",
            "infantry",
            "land",
            "look",
            "move",
            "next",
            "no",
            "none",
            "pass",
            "pay",
            "pick",
            "place",
            "play",
            "previous",
            "produce",
            "purge",
            "queue",
            "ready",
            "refresh",
            "reject",
            "remove",
            "replenish",
            "research",
            "reset",
            "resolve",
            "retreat",
            "return",
            "reveal",
            "roll",
            "score",
            "select",
            "send",
            "set",
            "show",
            "skip",
            "spend",
            "start",
            "steal",
            "take",
            "undo",
            "unlock",
            "use",
            "vote",
            "yes",
            "your");

    static boolean hasEnglishPhrase(@Nullable String text) {
        if (text == null || text.isBlank()) return false;
        return PHRASE_BREAK
                .splitAsStream(PROTECTED.matcher(text).replaceAll(" "))
                .anyMatch(EnglishText::isProse);
    }

    static boolean isEnglishLabel(@Nullable String label) {
        if (label == null || label.isBlank()) return false;
        if (hasEnglishPhrase(label)) return true;
        return !SearchText.hasCyrillic(label)
                && words(label).stream()
                        .map(word -> word.toLowerCase(Locale.ROOT))
                        .anyMatch(LABEL_WORDS::contains);
    }

    private static boolean isProse(String phrase) {
        List<String> words = words(phrase);
        if (words.size() < MIN_PHRASE_WORDS) return false;
        Predicate<String> isProseWord =
                words.stream().allMatch(EnglishText::isInCapitals) ? EnglishText::isLongWord : EnglishText::isProseWord;
        return words.stream().filter(isProseWord).count() >= MIN_PROSE_WORDS;
    }

    private static boolean isInCapitals(String word) {
        return word.equals(word.toUpperCase(Locale.ROOT));
    }

    private static boolean isLongWord(String word) {
        return word.length() >= MIN_CAPITALS_WORD_LENGTH;
    }

    private static boolean isProseWord(String word) {
        return word.length() > 1 && word.equals(word.toLowerCase(Locale.ROOT)) && !WORDS_ALSO_IN_NAMES.contains(word);
    }

    private static List<String> words(String text) {
        return Arrays.stream(WORD_BREAK.split(text))
                .filter(word -> !word.isBlank())
                .toList();
    }
}
