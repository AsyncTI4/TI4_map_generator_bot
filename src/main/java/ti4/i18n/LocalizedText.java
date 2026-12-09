package ti4.i18n;

import javax.annotation.Nullable;

public final class LocalizedText {

    private final DataTranslations translations;

    public LocalizedText(DataTranslations translations) {
        this.translations = translations;
    }

    @Nullable
    public String name(ModelType type, @Nullable String id, SupportedLanguage language) {
        String translated = translatedField(type, id, "name", language);
        return translated == null ? type.englishName(id) : translated;
    }

    @Nullable
    public String shortName(
            ModelType type, @Nullable String id, @Nullable String englishShortName, SupportedLanguage language) {
        return field(type, id, "shortName", englishShortName, language);
    }

    @Nullable
    public String field(
            ModelType type, @Nullable String id, String field, @Nullable String english, SupportedLanguage language) {
        String translated = translatedField(type, id, field, language);
        return translated == null ? english : translated;
    }

    @Nullable
    private String translatedField(ModelType type, @Nullable String id, String field, SupportedLanguage language) {
        if (language.isEnglish() || language == SupportedLanguage.PSEUDO || id == null || id.isBlank()) {
            return null;
        }
        return translations.find(type, type.baseId(id), field, language);
    }
}
