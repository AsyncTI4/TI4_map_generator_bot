package ti4.i18n;

import java.util.Collection;
import java.util.List;
import javax.annotation.Nullable;
import ti4.model.LeaderModel;
import ti4.model.ModelInterface;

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
    public String exactRussianId(ModelType type, @Nullable String name) {
        return name != null && SearchText.hasCyrillic(name)
                ? translations.exactId(type, name, SupportedLanguage.RU)
                : null;
    }

    @Nullable
    public String exactRussianId(ModelType type, String name, Collection<String> preferredIds) {
        if (!SearchText.hasCyrillic(name)) return null;
        String normalized = SearchText.normalize(name);
        List<String> matches = preferredIds.stream()
                .distinct()
                .filter(id -> normalized.equals(
                        SearchText.normalize(translatedField(type, id, "name", SupportedLanguage.RU))))
                .toList();
        return matches.size() == 1 ? matches.getFirst() : exactRussianId(type, name);
    }

    @Nullable
    public String translatedName(ModelInterface model, SupportedLanguage language, boolean twilightsFall) {
        ModelType type = ModelType.of(model);
        if (type == null) return null;
        String field = twilightsFall
                        && model instanceof LeaderModel leader
                        && leader.getTFName().isPresent()
                ? "tfName"
                : "name";
        return translatedField(type, model.getAlias(), field, language);
    }

    public boolean matchesRussianName(ModelInterface model, String query) {
        ModelType type = ModelType.of(model);
        if (type == null) return false;
        String normalized = SearchText.normalize(query);
        return matches(type, model.getAlias(), normalized, "name")
                || matches(type, model.getAlias(), normalized, "shortName")
                || (type == ModelType.PLANET && matches(type, model.getAlias(), normalized, "artworkName"))
                || (type == ModelType.LEADER
                        && (matches(type, model.getAlias(), normalized, "tfName")
                                || matches(type, model.getAlias(), normalized, "tfShortName")));
    }

    private boolean matches(ModelType type, String id, String query, String field) {
        return !query.isEmpty()
                && SearchText.normalize(translatedField(type, id, field, SupportedLanguage.RU))
                        .contains(query);
    }

    @Nullable
    public String flavorText(
            ModelType type, @Nullable String id, @Nullable String english, SupportedLanguage language) {
        return flavorText(type, id, "flavorText", "text", english, language);
    }

    @Nullable
    public String flavorText(
            ModelType type,
            @Nullable String id,
            String field,
            String fieldOfTranslatedCard,
            @Nullable String english,
            SupportedLanguage language) {
        String translated = translatedField(type, id, field, language);
        if (english == null || translated != null) return translated;
        boolean cardIsTranslated = translatedField(type, id, fieldOfTranslatedCard, language) != null;
        return cardIsTranslated ? null : english;
    }

    @Nullable
    private String translatedField(ModelType type, @Nullable String id, String field, SupportedLanguage language) {
        if (language.isEnglish() || language == SupportedLanguage.PSEUDO || id == null || id.isBlank()) {
            return null;
        }
        return translations.find(type, type.baseId(id), field, language);
    }
}
