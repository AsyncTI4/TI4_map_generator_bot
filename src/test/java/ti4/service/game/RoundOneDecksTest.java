package ti4.service.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ti4.game.Game;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class RoundOneDecksTest extends BaseTi4Test {

    @ParameterizedTest
    @CsvSource({
        "action_deck_2_pok, false, action_deck_2_pok",
        "action_deck_2_pok_te, false, action_deck_2_pok",
        "action_cards_te, false, action_cards_pok",
        "action_deck_2_pok_te, true, action_deck_2_pok_te",
        "action_cards_te, true, action_cards_te"
    })
    void aPokOnlyGameKeepsActionDeck2(String chosenDeck, boolean thundersEdge, String expectedDeck) {
        Game game = newGame(thundersEdge);
        game.validateAndSetActionCardDeck(
                mock(GenericInteractionCreateEvent.class, RETURNS_DEEP_STUBS), Mapper.getDeck(chosenDeck));

        startRoundOne(game);

        assertThat(game.getAcDeckID()).isEqualTo(expectedDeck);
        assertThat(game.getActionCards())
                .containsExactlyInAnyOrderElementsOf(
                        Mapper.getDeck(expectedDeck).getNewDeck());
    }

    @ParameterizedTest
    @CsvSource({"false, relics_pok", "true, relics_pok_te"})
    void onlyThundersEdgeGamesKeepTheThundersEdgeRelics(boolean thundersEdge, String expectedDeck) {
        Game game = newGame(thundersEdge);

        startRoundOne(game);

        assertThat(game.getRelicDeckID()).isEqualTo(expectedDeck);
        assertThat(game.getAllRelics())
                .containsExactlyInAnyOrderElementsOf(
                        Mapper.getDeck(expectedDeck).getNewDeck());
    }

    @Test
    void aRelicTakenOutBeforeRoundOneDoesNotComeBack() {
        Game game = newGame(false);
        game.removeRelicFromGame("shard");

        startRoundOne(game);

        assertThat(game.getAllRelics()).hasSize(15).doesNotContain("shard");
    }

    @Test
    void aPokOnlyGameKeepsAHomebrewRelicDeck() {
        Game game = newGame(false);
        game.validateAndSetRelicDeck(Mapper.getDeck("relics_absol"));

        startRoundOne(game);

        assertThat(game.getRelicDeckID()).isEqualTo("relics_absol");
    }

    private static Game newGame(boolean thundersEdge) {
        Game game = new Game();
        game.setName("round-one-decks");
        game.newGameSetup();
        game.setThundersEdge(thundersEdge);
        return game;
    }

    private static void startRoundOne(Game game) {
        GenericInteractionCreateEvent event = mock(GenericInteractionCreateEvent.class, RETURNS_DEEP_STUBS);
        try (var messages = mockStatic(MessageHelper.class);
                var logger = mockStatic(BotLogger.class);
                var references = mockStatic(RoundOneFactionReferences.class)) {
            RoundOneService.roundOne(event, game);
        }
    }
}
