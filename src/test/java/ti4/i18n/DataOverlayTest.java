package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ti4.ResourceHelper;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class DataOverlayTest extends BaseTi4Test {

    @TempDir
    Path root;

    @Test
    void partialOverlayFallsBackPerFieldAndLocale() throws IOException {
        write("ru/promissory_notes/color.json", """
                {"<color>_sftt": {"name": "Проверка имени"}}
                """);
        var display = new LocalizedText(DataTranslations.load(root));
        var model = Mapper.getPromissoryNote("red_sftt");

        assertThat(display.name(ModelType.PROMISSORY_NOTE, model.getAlias(), SupportedLanguage.RU))
                .isEqualTo("Проверка имени");
        assertThat(display.shortName(
                        ModelType.PROMISSORY_NOTE, model.getAlias(), model.getShortName(), SupportedLanguage.RU))
                .isEqualTo(model.getShortName());
        assertThat(display.name(ModelType.PROMISSORY_NOTE, model.getAlias(), SupportedLanguage.EN))
                .isEqualTo(model.getName());
        assertThat(display.name(ModelType.PROMISSORY_NOTE, model.getAlias(), SupportedLanguage.PSEUDO))
                .isEqualTo(model.getName());
        assertThat(model.getName())
                .isEqualTo(Mapper.getPromissoryNote("<color>_sftt").getName());
    }

    @Test
    void generatedSecretObjectivesAndExtraCardsUseTheBaseId() throws IOException {
        write("ru/secret_objectives/sigma.json", """
                {"sigma_code_<color>": {"name": "Проверка цели"}}
                """);
        write("ru/action_cards/action_cards.json", """
                {"sabo1": {"name": "Проверка карты"}}
                """);
        var display = new LocalizedText(DataTranslations.load(root));
        assertThat(display.name(ModelType.SECRET_OBJECTIVE, "sigma_code_red", SupportedLanguage.RU))
                .isEqualTo("Проверка цели");
        assertThat(display.name(ModelType.ACTION_CARD, "sabo1extra1", SupportedLanguage.RU))
                .isEqualTo("Проверка карты");
        assertThat(display.name(ModelType.ACTION_CARD, "sabo2", SupportedLanguage.RU))
                .isEqualTo(Mapper.getActionCard("sabo2").getName());
    }

    @Test
    void cardNotesCanBeTranslatedIndependentlyOfRulesText() throws IOException {
        write("ru/action_cards/cards.json", """
                {"abs": {"notes": "AC note"}}
                """);
        write("ru/secret_objectives/cards.json", """
                {"btgk": {"notes": "SO note"}}
                """);
        var display = new LocalizedText(DataTranslations.load(root));
        assertThat(display.field(ModelType.ACTION_CARD, "abs", "notes", "original", SupportedLanguage.RU))
                .isEqualTo("AC note");
        assertThat(display.field(ModelType.SECRET_OBJECTIVE, "btgk", "notes", "original", SupportedLanguage.RU))
                .isEqualTo("SO note");
        assertThat(display.field(ModelType.ACTION_CARD, "abs", "notes", "original", SupportedLanguage.EN))
                .isEqualTo("original");
    }

    @Test
    void shortNameCanBeOverriddenIndependently() throws IOException {
        write("ru/promissory_notes/color.json", """
                {"<color>_cf": {"shortName": "Краткое имя"}}
                """);
        var display = new LocalizedText(DataTranslations.load(root));
        var model = Mapper.getPromissoryNote("red_cf");

        assertThat(display.shortName(
                        ModelType.PROMISSORY_NOTE, model.getAlias(), model.getShortName(), SupportedLanguage.RU))
                .isEqualTo("Краткое имя");
        assertThat(display.name(ModelType.PROMISSORY_NOTE, model.getAlias(), SupportedLanguage.RU))
                .isEqualTo(model.getName());
    }

    @Test
    void shippedOverlaysMatchTheLoadedData() throws IOException {
        DataTranslations.load(Path.of(ResourceHelper.getDataFolder("i18n")));
    }

    @Test
    void absentOverlayAndUnknownDisplayIdFallBack() throws IOException {
        var display = new LocalizedText(DataTranslations.load(root.resolve("missing")));
        assertThat(display.name(ModelType.ACTION_CARD, "sabo1", SupportedLanguage.RU))
                .isEqualTo(Mapper.getActionCard("sabo1").getName());
        assertThat(display.name(ModelType.AGENDA, "unknown", SupportedLanguage.RU))
                .isEqualTo("unknown");
    }

    @ParameterizedTest
    @CsvSource(
            value = {
                "ru/action_cards/a.json|{\"missing\": {\"name\": \"name\"}}|unknown or generated model ID missing",
                "ru/promissory_notes/a.json|{\"red_sftt\": {\"name\": \"name\"}}|unknown or generated model ID red_sftt",
                "ru/action_cards/a.json|{\"sabo1\": {\"shortName\": \"name\"}}|unknown display field sabo1/shortName",
                "ru/action_cards/a.json|{\"sabo1\": {\"name\": 1}}|expected nonblank text for sabo1/name",
                "ru/action_cards/a.json|{\"sabo1\": {\"name\": \" \"}}|expected nonblank text for sabo1/name",
                "ru/action_cards/a.json|{\"sabo1\": {\"name\": \"one\", \"name\": \"two\"}}|invalid JSON",
                "ru/action_cards/a.json|{} {}|invalid JSON",
                "xx/action_cards/a.json|{}|unknown overlay locale",
                "ru/no_folder/a.json|{}|unknown model folder"
            },
            delimiter = '|')
    void rejectsInvalidOverlays(String path, String json, String problem) throws IOException {
        write(path, json);
        assertThatThrownBy(() -> DataTranslations.load(root))
                .isInstanceOf(IOException.class)
                .hasMessageContaining(problem);
    }

    @Test
    void rejectsDuplicateIdsAcrossFiles() throws IOException {
        String json = """
                {"sabo1": {"name": "Проверка карты"}}
                """;
        write("ru/action_cards/a.json", json);
        write("ru/action_cards/b.json", json);
        assertThatThrownBy(() -> DataTranslations.load(root))
                .isInstanceOf(IOException.class)
                .hasMessageContaining("duplicate model ID sabo1");
    }

    private void write(String path, String json) throws IOException {
        Path file = root.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, json);
    }
}
