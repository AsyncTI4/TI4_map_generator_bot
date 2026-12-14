package ti4.i18n;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.interactions.DiscordLocale;

public enum SupportedLanguage {
    EN("en", "English"),
    RU("ru", "Russian"),
    PSEUDO("en-XA", "Pseudo (test)");

    private final String tag;
    private final String englishName;
    private final Locale locale;

    SupportedLanguage(String tag, String englishName) {
        this.tag = tag;
        this.englishName = englishName;
        locale = Locale.forLanguageTag(tag);
    }

    public String tag() {
        return tag;
    }

    public Locale locale() {
        return locale;
    }

    public String englishName() {
        return englishName;
    }

    public boolean isEnglish() {
        return this == EN;
    }

    public static SupportedLanguage fromTag(@Nullable String tag) {
        return parse(tag).orElse(EN);
    }

    public static Optional<SupportedLanguage> parse(@Nullable String tag) {
        if (tag == null || tag.isBlank()) {
            return Optional.empty();
        }
        String trimmed = tag.trim();
        for (SupportedLanguage language : values()) {
            if (language.tag.equalsIgnoreCase(trimmed)) {
                return Optional.of(language);
            }
        }
        return Optional.empty();
    }

    public static Optional<SupportedLanguage> fromDiscordLocale(@Nullable DiscordLocale discordLocale) {
        if (discordLocale == null) {
            return Optional.empty();
        }
        return switch (discordLocale) {
            case ENGLISH_US, ENGLISH_UK -> Optional.of(EN);
            case RUSSIAN -> Optional.of(RU);
            default -> Optional.empty();
        };
    }

    public static List<SupportedLanguage> playerSelectable() {
        return List.of(EN, RU);
    }
}
