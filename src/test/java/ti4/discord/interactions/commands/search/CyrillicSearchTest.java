package ti4.discord.interactions.commands.search;

import static org.assertj.core.api.Assertions.assertThat;

import net.dv8tion.jda.api.interactions.commands.Command;
import org.junit.jupiter.api.Test;
import ti4.helpers.Constants;
import ti4.i18n.SupportedLanguage;
import ti4.model.Source.ComponentSource;
import ti4.testUtils.BaseTi4Test;

class CyrillicSearchTest extends BaseTi4Test {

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
}
