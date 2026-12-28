package ti4.discord.interactions.listeners;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.interactions.commands.Command;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.helpers.AliasHandler;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.testUtils.BaseTi4Test;

/** Absol's technologies reuse the official Russian names, so the game's own deck decides which card is meant. */
class TechNameInGameDeckTest extends BaseTi4Test {

    private static final String AI_DEVELOPMENT = "Алгоритм Развития ИИ";

    @Test
    void typedRussianNameGivesTheVersionInTheGameDeck() {
        assertThat(AliasHandler.resolveTech(AI_DEVELOPMENT, deck("techs_absol")))
                .isEqualTo("absol_aida");
        assertThat(AliasHandler.resolveTech(AI_DEVELOPMENT, deck("techs_pok"))).isEqualTo("aida");
    }

    @Test
    void officialCardWinsWhenTheDeckHasBothVersionsOrNeither() {
        assertThat(AliasHandler.resolveTech(AI_DEVELOPMENT, List.of("aida", "absol_aida")))
                .isEqualTo("aida");
        assertThat(AliasHandler.resolveTech(AI_DEVELOPMENT, List.of())).isEqualTo("aida");
    }

    @Test
    void idsAndEnglishAliasesIgnoreTheDeck() {
        assertThat(AliasHandler.resolveTech("aida", deck("techs_absol"))).isEqualTo("aida");
        assertThat(AliasHandler.resolveTech("absol_aida", deck("techs_pok"))).isEqualTo("absol_aida");
    }

    @Test
    void autocompleteFindsTheDeckVersionByRussianOrEnglishName() {
        Map<String, TechnologyModel> techs =
                deck("techs_absol").stream().collect(Collectors.toMap(Function.identity(), Mapper::getTech));
        for (String query : List.of("развития ии", "ai dev")) {
            assertThat(AutoCompleteProvider.techChoicesMatchingName(techs, query))
                    .extracting(Command.Choice::getAsString)
                    .containsExactly("absol_aida");
        }
        assertThat(AutoCompleteProvider.techChoicesMatchingName(techs, "")).hasSize(25);
    }

    private static List<String> deck(String deckId) {
        Game game = new Game();
        game.setTechnologyDeckID(deckId);
        return game.getTechnologyDeck();
    }
}
