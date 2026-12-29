package ti4.discord.interactions.commands.search;

import static org.assertj.core.api.Assertions.assertThat;

import net.dv8tion.jda.api.interactions.commands.Command;
import org.junit.jupiter.api.Test;
import ti4.helpers.AliasHandler;
import ti4.helpers.Constants;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.testUtils.BaseTi4Test;

class CyrillicSearchTest extends BaseTi4Test {

    @Test
    void breakthroughSearchUsesThePrintedNameAndPreservesTheAlias() {
        var choices = FindService.queryChoices(
                Constants.SEARCH_BREAKTHROUGHS, "икона", ComponentSource.thunders_edge, SupportedLanguage.RU);
        assertThat(choices).extracting(Command.Choice::getAsString).containsExactly("bastionbt");
        assertThat(choices.getFirst().getName()).contains("Икона");

        var breakthrough = Mapper.getBreakthrough("bastionbt");
        var english = breakthrough.getRepresentationEmbed(true);
        var russian = breakthrough.getRepresentationEmbed(true, SupportedLanguage.RU);
        assertThat(english.getTitle()).contains("The Icon");
        assertThat(russian.getTitle()).contains("Икона");
        assertThat(english.getDescription()).startsWith("SYNERGY: ");
        assertThat(russian.getDescription())
                .isEqualTo(english.getDescription()
                        .replaceFirst("^SYNERGY:", "СИНЕРГИЯ:")
                        .replace(breakthrough.getText(), breakthrough.localizedText(SupportedLanguage.RU))
                        .replace(breakthrough.getNotes(), breakthrough.localizedNotes(SupportedLanguage.RU)));
        assertThat(russian.getFooter().getText()).isEqualTo("Источник: «Грозовой Рубеж»");
    }

    @Test
    void twilightFallChoicesUseTheVariantNameIncludingEnglishFallback() {
        var genome = FindService.queryChoices("Геномы", "спокойный", ComponentSource.pok, SupportedLanguage.RU);
        assertThat(genome).extracting(Command.Choice::getAsString).containsExactly("arborecagent");
        assertThat(genome.getFirst().getName()).contains("Спокойный геном");

        var otherGenome = FindService.queryChoices(
                Constants.SEARCH_GENOMES, "titansagent", ComponentSource.pok, SupportedLanguage.RU);
        assertThat(otherGenome).extracting(Command.Choice::getAsString).containsExactly("titansagent");
        assertThat(otherGenome.getFirst().getName())
                .contains(Mapper.getLeader("titansagent").getTFNameIfAble());

        var paradigm = FindService.queryChoices(
                Constants.SEARCH_PARADIGMS, "сотворение", ComponentSource.twilights_fall, SupportedLanguage.RU);
        assertThat(paradigm).extracting(Command.Choice::getAsString).containsExactly("forgehero");
        assertThat(paradigm.getFirst().getName()).contains("Сотворение легенды");
    }

    @Test
    void queryFindsTranslatedNamesAndDisplaysTheRequestedLanguage() {
        var planets = FindService.filteredItems(
                Constants.SEARCH_PLANETS, "молл—прайм", ComponentSource.base, SupportedLanguage.RU);
        assertThat(planets).isNotEmpty();
        var planet = planets.getFirst();
        assertThat(planet.alias()).isEqualTo("mollprimus");
        assertThat(planet.listEmbed().apply(SupportedLanguage.RU).getTitle()).contains("Молл-Прайм");
        assertThat(planet.listEmbed().apply(SupportedLanguage.EN).getTitle()).contains("Moll Primus");
        assertThat(FindService.filteredItems(Constants.SEARCH_PLANETS, "Jord", null, SupportedLanguage.EN))
                .extracting(FindRegistry.FindItem::alias)
                .contains("jord");
    }

    @Test
    void autocompleteFoldsYoAndPreservesTheOptionId() {
        var plain = FindService.queryChoices(Constants.SEARCH_TECHS, "пролетные диоды", null, SupportedLanguage.RU);
        var withYo = FindService.queryChoices(Constants.SEARCH_TECHS, "пролётные диоды", null, SupportedLanguage.RU);
        assertThat(plain).extracting(Command.Choice::getAsString).containsExactly("td");
        assertThat(withYo).extracting(Command.Choice::getAsString).containsExactly("td");
        assertThat(plain.getFirst().getName()).contains("Пролётные Диоды");

        var factions = FindService.queryChoices(Constants.SEARCH_FACTIONS, "креусс", null, SupportedLanguage.RU);
        assertThat(factions).extracting(Command.Choice::getAsString).contains("ghost");
        assertThat(factions.stream()
                        .filter(c -> "ghost".equals(c.getAsString()))
                        .findFirst()
                        .orElseThrow()
                        .getName())
                .contains("Призраки Креусса");

        var allUnits = FindService.queryChoices(Constants.SEARCH_UNITS, "", null, SupportedLanguage.RU);
        assertThat(allUnits).hasSize(25).allSatisfy(choice -> {
            assertThat(choice.getName()).hasSizeLessThanOrEqualTo(100);
            assertThat(choice.getAsString()).hasSizeLessThanOrEqualTo(100);
        });
    }

    @Test
    void menuCategoriesAndSourcesTranslateLabelsAndKeepTheirValues() {
        var types = FindService.typeChoices("технолог", SupportedLanguage.RU);
        assertThat(types).extracting(Command.Choice::getAsString).containsExactly(Constants.SEARCH_TECHS);
        assertThat(types.getFirst().getName()).isEqualTo("Технологии");
        assertThat(FindService.queryChoices(
                        "Технологии", "пролётные диоды", ComponentSource.base, SupportedLanguage.RU))
                .extracting(Command.Choice::getAsString)
                .containsExactly("td");
        assertThat(FindService.typeChoices("технолог", SupportedLanguage.EN))
                .extracting(Command.Choice::getName)
                .containsExactly("Techs");
        var sources = FindService.sourceChoices(Constants.SEARCH_TECHS, "базовая", SupportedLanguage.RU);
        assertThat(sources).extracting(Command.Choice::getAsString).containsExactly("base");
        assertThat(sources.getFirst().getName()).isEqualTo("Базовая игра");
    }

    @Test
    void legacyModelSearchMatchesRussianAndEnglishWithSourceFilter() {
        var tech = Mapper.getTech("td");
        assertThat(tech.search("ПРОЛЕТНЫЕ  диоды", ComponentSource.base)).isTrue();
        assertThat(tech.search("transit diodes", ComponentSource.base)).isTrue();
        assertThat(tech.search("пролётные", ComponentSource.pok)).isFalse();
        assertThat(tech.search("ди—оды", null)).isTrue();
        assertThat(tech.search("молл", null)).isFalse();
    }

    @Test
    void planetArtworkSpellingFindsTheSameIdAsTheSheetName() {
        assertThat(Mapper.getPlanet("jord").search("Жорд", ComponentSource.base))
                .isTrue();
        assertThat(AliasHandler.resolvePlanet("Жорд")).isEqualTo("jord");
        assertThat(AliasHandler.resolvePlanet("Земра")).isEqualTo("jord");
        var choices =
                FindService.queryChoices(Constants.SEARCH_PLANETS, "Жорд", ComponentSource.base, SupportedLanguage.RU);
        assertThat(choices).extracting(Command.Choice::getAsString).containsExactly("jord");
        assertThat(choices.getFirst().getName()).contains("Земра");
    }

    @Test
    void exactAliasesResolveFullNamesAndLeaveAmbiguousNamesAlone() {
        assertThat(AliasHandler.resolvePlanet("Станция Олуз")).isEqualTo("oluzstation");
        assertThat(AliasHandler.resolveTech("ПРОЛЕТНЫЕ ДИОДЫ")).isEqualTo("td");
        assertThat(AliasHandler.resolveTech("пролётные")).isEqualTo("пролётные");
        // Twilight's Fall reprints share the base card's name; the base card keeps it.
        assertThat(AliasHandler.resolveTech("Квантовый Информационный Центр")).isEqualTo("qdn");
        assertThat(AliasHandler.resolveTech("Длина волны")).isEqualTo("wavelength");
        assertThat(AliasHandler.resolveActionCard("Саботаж")).isEqualTo("Саботаж");
    }
}
