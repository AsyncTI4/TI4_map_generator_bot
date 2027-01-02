package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.testUtils.BaseTi4Test;

/** Runs only with -Plocalization-tests, so new or changed English cards never fail a developer's build. */
class ActionDeck2RussianTextTest extends BaseTi4Test {

    @Test
    void everyActionDeck2CardIsInRussian() {
        var names = Mapper.getLocalizedText();
        var cards = Mapper.getActionCards().values().stream()
                .filter(card -> card.getSource() == ComponentSource.action_deck_2)
                .toList();
        assertThat(cards).isNotEmpty().allSatisfy(card -> {
            String id = card.getAlias();
            for (String field : List.of("name", "window", "text", "flavorText")) {
                assertThat(names.field(ModelType.ACTION_CARD, id, field, "english", SupportedLanguage.RU))
                        .as(id + " " + field)
                        .containsPattern("[А-Яа-я]");
            }
            if (card.getNotes() != null) {
                assertThat(card.localizedNotes(SupportedLanguage.RU)).as(id).containsPattern("[А-Яа-я]");
            }
        });
    }
}
