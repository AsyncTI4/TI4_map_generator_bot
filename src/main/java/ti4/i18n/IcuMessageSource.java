package ti4.i18n;

import com.ibm.icu.text.MessageFormat;
import com.ibm.icu.util.ULocale;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import org.springframework.context.support.ResourceBundleMessageSource;
import ti4.logging.BotLogger;

public class IcuMessageSource extends ResourceBundleMessageSource {

    private record Key(String localeTag, String code) {}

    private record Resolved(String pattern, Locale formatLocale, String cacheTag, boolean pseudo) {}

    private final Map<Key, MessageFormat> compiled = new ConcurrentHashMap<>();
    private final Set<String> reportedProblems = ConcurrentHashMap.newKeySet();

    public String format(String code, @Nullable Map<String, ?> args, Locale locale) {
        Resolved resolved = resolve(code, locale);
        if (resolved == null) {
            return missingKey(code);
        }
        Map<String, Object> namedArgs = args == null ? Map.of() : new HashMap<>(args);
        try {
            MessageFormat cached = compiled.computeIfAbsent(
                    new Key(resolved.cacheTag(), code),
                    key -> new MessageFormat(compilablePattern(resolved), ULocale.forLocale(resolved.formatLocale())));
            return ((MessageFormat) cached.clone()).format(namedArgs);
        } catch (IllegalArgumentException e) {
            reportOnce("format:" + code, "Could not format i18n key `" + code + "`", e);
            return resolved.pattern();
        }
    }

    public boolean hasKey(String code) {
        return resolveCodeWithoutArguments(code, Locale.ROOT) != null;
    }

    @Nullable
    String patternFor(String code, Locale locale) {
        Resolved resolved = resolve(code, locale);
        return resolved == null ? null : compilablePattern(resolved);
    }

    private static String compilablePattern(Resolved resolved) {
        return resolved.pseudo() ? PseudoLocalizer.transformPattern(resolved.pattern()) : resolved.pattern();
    }

    @Nullable
    private Resolved resolve(String code, Locale locale) {
        String base = resolveCodeWithoutArguments(code, Locale.ROOT);
        if (base == null) {
            return null;
        }
        if (isPseudo(locale)) {
            return new Resolved(base, Locale.ENGLISH, SupportedLanguage.PSEUDO.tag(), true);
        }
        if (isEnglish(locale)) {
            return english(base);
        }
        String localized = resolveCodeWithoutArguments(code, locale);
        boolean translated = localized != null && !localized.equals(base);
        return translated ? new Resolved(localized, locale, locale.toLanguageTag(), false) : english(base);
    }

    private static Resolved english(String base) {
        return new Resolved(base, Locale.ENGLISH, Locale.ENGLISH.toLanguageTag(), false);
    }

    private static boolean isPseudo(Locale locale) {
        return SupportedLanguage.PSEUDO.locale().equals(locale);
    }

    private static boolean isEnglish(Locale locale) {
        return Locale.ENGLISH.getLanguage().equals(locale.getLanguage());
    }

    private String missingKey(String code) {
        reportOnce("missing:" + code, "Missing i18n key `" + code + "`", null);
        return code;
    }

    private void reportOnce(String problem, String message, @Nullable Throwable error) {
        if (reportedProblems.add(problem)) {
            BotLogger.warning(message, error);
        }
    }
}
