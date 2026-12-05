package ti4.i18n;

import com.ibm.icu.text.Collator;
import com.ibm.icu.util.ULocale;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Map;
import lombok.experimental.UtilityClass;

@UtilityClass
public class Collation {

    private static final Map<SupportedLanguage, Comparator<String>> IGNORING_CASE =
            byLanguage(Collator.SECONDARY, String.CASE_INSENSITIVE_ORDER);
    private static final Map<SupportedLanguage, Comparator<String>> NATURAL =
            byLanguage(Collator.TERTIARY, Comparator.naturalOrder());

    public static Comparator<String> ignoringCase(SupportedLanguage lang) {
        return IGNORING_CASE.get(lang);
    }

    public static Comparator<String> natural(SupportedLanguage lang) {
        return NATURAL.get(lang);
    }

    private static Map<SupportedLanguage, Comparator<String>> byLanguage(
            int strength, Comparator<String> englishOrder) {
        Map<SupportedLanguage, Comparator<String>> comparators = new EnumMap<>(SupportedLanguage.class);
        for (SupportedLanguage language : SupportedLanguage.values()) {
            comparators.put(
                    language, sortsAsEnglish(language) ? englishOrder : collated(language, strength, englishOrder));
        }
        return Map.copyOf(comparators);
    }

    private static boolean sortsAsEnglish(SupportedLanguage language) {
        return language == SupportedLanguage.EN || language == SupportedLanguage.PSEUDO;
    }

    private static Comparator<String> collated(SupportedLanguage language, int strength, Comparator<String> tieBreak) {
        Collator collator = Collator.getInstance(ULocale.forLocale(language.locale()));
        collator.setStrength(strength);
        Collator frozen = collator.freeze();
        Comparator<String> byCollator = frozen::compare;
        return byCollator.thenComparing(tieBreak);
    }
}
