package ti4.i18n;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.annotation.Nullable;

public final class SearchText {

    private static final Pattern SEPARATORS = Pattern.compile("[^\\p{L}\\p{N}]+");

    private SearchText() {}

    public static String normalize(@Nullable String text) {
        return text == null ? "" : SEPARATORS.matcher(fold(text)).replaceAll("");
    }

    public static List<String> words(@Nullable String text) {
        if (text == null) return List.of();
        return Stream.of(SEPARATORS.split(fold(text)))
                .filter(word -> !word.isBlank())
                .toList();
    }

    public static boolean hasCyrillic(String text) {
        return text.codePoints().anyMatch(cp -> Character.UnicodeScript.of(cp) == Character.UnicodeScript.CYRILLIC);
    }

    private static String fold(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT)
                .replace('ё', 'е');
    }
}
