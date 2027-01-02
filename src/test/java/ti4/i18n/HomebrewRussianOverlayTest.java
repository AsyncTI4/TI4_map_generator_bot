package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.testUtils.BaseTi4Test;

/** Discordant Stars, Uncharted Space and Absol's agendas, transcribed from the published Russian print files. */
class HomebrewRussianOverlayTest extends BaseTi4Test {

    @TempDir
    Path root;

    @Test
    void homebrewCardsShowTheirPrintedText() {
        assertThat(Mapper.getAgenda("absol_equality").getRepresentation(null, SupportedLanguage.RU))
                .contains("Экономическое Равенство", "За: каждый игрок возвращает", "равным 3")
                .containsOnlyOnce("Против:");
        var policy = Mapper.getTech("dsceldsd").localizedText(SupportedLanguage.RU);
        assertThat(policy)
                .startsWith("Производство X\nЗаградительный Огонь 6 (x2)\n")
                .doesNotContain("PRODUCTION");
        assertThat(Mapper.getLocalizedText().name(ModelType.FACTION, "kollecc", SupportedLanguage.RU))
                .isEqualTo("Гильдия Коллекк");
        assertThat(Mapper.getLocalizedText().name(ModelType.SYSTEM, "d17", SupportedLanguage.RU))
                .isEqualTo("Биахео + Эмперо + Туманность");
    }

    /** The printed Russian card has different rules than the bot's component, so only its name is translated. */
    @ParameterizedTest
    @CsvSource({"AGENDA, absol_reduction, text2", "AGENDA, absol_government, text1", "ABILITY, abyssal_embrace, text"})
    void cardsWithDifferentRussianRulesKeepTheEnglishText(ModelType type, String id, String field) {
        var names = Mapper.getLocalizedText();
        assertThat(names.name(type, id, SupportedLanguage.RU)).containsPattern("[А-Яа-я]");
        assertThat(names.field(type, id, field, "english", SupportedLanguage.RU))
                .isEqualTo("english");
    }

    /** The bot uses Blue Reverie's reworked rules for these cards, which the printed Russian cards predate. */
    @ParameterizedTest
    @CsvSource({"freedom_fighters_ds, равном значению влияния", "escape_clause, получает 2 товара"})
    void reworkedCardsShowTheNewRulesInRussian(String id, String rule) {
        assertThat(Mapper.getLocalizedText().field(ModelType.ACTION_CARD, id, "text", "english", SupportedLanguage.RU))
                .contains(rule);
    }

    /** Action Card Deck 2 has no Russian print file, so its text follows the wording of the translated cards. */
    @Test
    void everyActionDeck2CardIsInRussian() {
        var names = Mapper.getLocalizedText();
        var cards = Mapper.getActionCards().values().stream()
                .filter(card -> card.getSource() == ComponentSource.action_deck_2)
                .toList();
        assertThat(cards).isNotEmpty().allSatisfy(card -> {
            String id = card.getAlias();
            for (String field : List.of("name", "window", "text")) {
                assertThat(names.field(ModelType.ACTION_CARD, id, field, "english", SupportedLanguage.RU))
                        .as(id + " " + field)
                        .containsPattern("[А-Яа-я]");
            }
            if (card.getNotes() != null) {
                assertThat(card.localizedNotes(SupportedLanguage.RU)).as(id).containsPattern("[А-Яа-я]");
            }
        });
        assertThat(names.exactRussianId(ModelType.ACTION_CARD, "Враждебный Мир"))
                .isEqualTo("hostile_world_ds");
    }

    @Test
    void sharedRussianNamesResolveToTheOfficialCard() {
        var names = Mapper.getLocalizedText();
        assertThat(names.name(ModelType.AGENDA, "absol_constitution", SupportedLanguage.RU))
                .isEqualTo(names.name(ModelType.AGENDA, "constitution", SupportedLanguage.RU));
        assertThat(names.exactRussianId(ModelType.AGENDA, "Новая Конституция")).isEqualTo("constitution");
        assertThat(names.exactRussianId(ModelType.TECHNOLOGY, "Продвинутая Логистика"))
                .isEqualTo("fl");
        assertThat(names.exactRussianId(ModelType.FACTION, "Гильдия Коллекк")).isEqualTo("kollecc");
    }

    /** Blue Reverie's reworks keep the card's name but change its rules, so only the name is in Russian. */
    @ParameterizedTest
    @CsvSource({
        "ABILITY, desperados_br, desperados, Отчаянные",
        "ABILITY, plausible_deniability_br, plausible_deniability, Правдоподобное Отрицание",
        "TECHNOLOGY, gd_br, gd, Гравитационный Двигатель"
    })
    void reworkedComponentsShareTheOriginalsRussianName(ModelType type, String rework, String original, String name) {
        var names = Mapper.getLocalizedText();
        assertThat(names.name(type, rework, SupportedLanguage.RU)).isEqualTo(name);
        assertThat(names.field(type, rework, "text", "english", SupportedLanguage.RU))
                .isEqualTo("english");
        assertThat(names.exactRussianId(type, name)).isEqualTo(original);
    }

    @Test
    void homebrewFilesNeverMakeAnOfficialNameAmbiguous() throws IOException {
        write("ru/agendas/component-names.json", """
                {"mutiny": {"name": "Бунт"}}
                """);
        write("ru/agendas/homebrew_absol.json", """
                {"absol_mutiny": {"name": "Бунт"}, "absol_leak": {"name": "Утечка"}}
                """);
        var names = new LocalizedText(DataTranslations.load(root));
        assertThat(names.exactRussianId(ModelType.AGENDA, "бунт")).isEqualTo("mutiny");
        assertThat(names.exactRussianId(ModelType.AGENDA, "утечка")).isEqualTo("absol_leak");
    }

    private void write(String path, String json) throws IOException {
        Path file = root.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, json);
    }
}
