package ti4.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.testUtils.BaseTi4Test;

class DeckRecipeTest extends BaseTi4Test {

    private static final String TE_ACS = "action_cards_te";
    private static final String POK_ACS = "action_cards_pok";

    @Test
    void emptyRecipeBuildsThePresetUnchanged() {
        DeckModel preset = Mapper.getDeck(TE_ACS);

        assertThat(DeckRecipe.EMPTY.cards(preset)).containsExactlyElementsOf(preset.getCardIDs());
    }

    @Test
    void swapsOverruleForOneOverthrow() {
        DeckModel preset = Mapper.getDeck(TE_ACS);
        DeckRecipe recipe = DeckRecipe.EMPTY.withCardRemoved("overrule").withCardAdded("overthrow1");

        List<String> cards = recipe.cards(preset);

        assertThat(cards).hasSize(preset.getCardCount()).contains("overthrow1").doesNotContain("overrule");
    }

    @Test
    void deckIDsReplaceThePresetAndOverlapIsCountedOnce() {
        // PoK action cards are a subset of the TE deck, so PoK + TE is exactly the TE deck.
        DeckRecipe recipe = DeckRecipe.EMPTY.withDeckIDs(List.of(POK_ACS, TE_ACS));

        List<String> cards = recipe.cards(Mapper.getDeck("action_cards_basegame"));

        assertThat(cards)
                .containsExactlyInAnyOrderElementsOf(Mapper.getDeck(TE_ACS).getCardIDs());
    }

    @Test
    void addingACardAlreadyInTheDeckDoesNotDuplicateIt() {
        DeckModel preset = Mapper.getDeck(TE_ACS);
        DeckRecipe recipe = DeckRecipe.EMPTY.withCardAdded("overrule");

        assertThat(recipe.cards(preset)).hasSize(preset.getCardCount());
    }

    @Test
    void addingACardCancelsAnEarlierRemovalOfIt() {
        DeckRecipe recipe = DeckRecipe.EMPTY.withCardRemoved("overrule").withCardAdded("overrule");

        assertThat(recipe.removed()).isEmpty();
        assertThat(recipe.cards(Mapper.getDeck(TE_ACS))).contains("overrule");
    }

    @Test
    void unknownPresetAndNoDeckIDsBuildsOnlyTheAddedCards() {
        DeckRecipe recipe = DeckRecipe.EMPTY.withCardAdded("overthrow1");

        assertThat(recipe.cards(null)).containsExactly("overthrow1");
    }

    @Test
    void presetMadeOfDecksBuildsTheUnionOfThoseDecks() {
        DeckModel preset = new DeckModel();
        preset.setAlias("test_modular_preset");
        preset.setDeckIDs(List.of(POK_ACS, TE_ACS));

        assertThat(preset.getCardIDs())
                .containsExactlyInAnyOrderElementsOf(Mapper.getDeck(TE_ACS).getCardIDs());
        assertThat(preset.getCardCount()).isEqualTo(Mapper.getDeck(TE_ACS).getCardCount());
    }
}
