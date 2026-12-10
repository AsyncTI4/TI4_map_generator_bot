package ti4.game.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.model.DeckModel.DeckType;
import ti4.model.DeckRecipe;
import ti4.testUtils.BaseTi4Test;

class DeckRecipeSaveLoadTest extends BaseTi4Test {

    @Test
    void recipesSurviveSaveAndLoad() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            DeckRecipe acSwap = DeckRecipe.EMPTY.withCardRemoved("overrule").withCardAdded("overthrow1");
            DeckRecipe relicSources = DeckRecipe.EMPTY.withDeckIDs(List.of("relics_pok", "relics_absol"));
            game.setDeckRecipe(DeckType.ACTION_CARD, acSwap);
            game.setDeckRecipe(DeckType.RELIC, relicSources);
            GameSaveService.save(game, "test");

            Game reloaded = harness.load();

            assertThat(reloaded.getDeckRecipe(DeckType.ACTION_CARD)).isEqualTo(acSwap);
            assertThat(reloaded.getDeckRecipe(DeckType.RELIC)).isEqualTo(relicSources);
            assertThat(reloaded.getDeckRecipe(DeckType.AGENDA)).isEqualTo(DeckRecipe.EMPTY);
        }
    }

    // Games that never customise a deck must save exactly as before, so old and new saves stay alike.
    @Test
    void gameWithoutRecipesWritesNoRecipeLine() throws Exception {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            GameSaveService.save(game, "test");

            String saved = Files.readString(harness.getGameFilePath());

            assertThat(saved).doesNotContain(Constants.DECK_RECIPES);
            assertThat(harness.load().getDeckRecipes()).isEmpty();
        }
    }

    // A broken recipe line must not stop the whole game loading: the decks just fall back to their presets.
    @Test
    void brokenRecipeLineStillLoadsTheGame() throws Exception {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            GameSaveService.save(game, "test");
            String saved = Files.readString(harness.getGameFilePath());
            String acDeckLine = Constants.AC_DECK_ID + " " + game.getAcDeckID();
            Files.writeString(
                    harness.getGameFilePath(),
                    saved.replace(
                            acDeckLine,
                            acDeckLine + System.lineSeparator() + Constants.DECK_RECIPES + " {\"not_a_deck\": broken"));

            assertThat(Files.readString(harness.getGameFilePath())).contains(Constants.DECK_RECIPES + " {");

            Game reloaded = harness.load();

            assertThat(reloaded).isNotNull();
            assertThat(reloaded.getDeckRecipes()).isEmpty();
        }
    }

    @Test
    void settingAnEmptyRecipeClearsTheSlot() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setDeckRecipe(DeckType.ACTION_CARD, DeckRecipe.EMPTY.withCardRemoved("overrule"));

            game.setDeckRecipe(DeckType.ACTION_CARD, DeckRecipe.EMPTY);

            assertThat(game.getDeckRecipes()).isEmpty();
        }
    }
}
