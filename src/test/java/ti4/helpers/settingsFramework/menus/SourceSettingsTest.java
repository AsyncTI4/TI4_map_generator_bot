package ti4.helpers.settingsFramework.menus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.stream.Stream;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ti4.game.Game;
import ti4.helpers.settingsFramework.settings.ChoiceSetting;
import ti4.json.JsonMapperManager;
import ti4.testUtils.BaseTi4Test;
import tools.jackson.databind.JsonNode;

class SourceSettingsTest extends BaseTi4Test {

    private Game game;
    private MiltySettings settings;
    private DeckSettings decks;

    @BeforeEach
    void setUp() {
        game = new Game();
        settings = new MiltySettings(game, null);
        decks = settings.getGameSettings().getDecks();
    }

    // pbd32410: this toggle used to swap a Thunder's Edge game to the PoK relics, so The Silver Flame was missing.
    @Test
    void togglingOnlyChangesTheActionCardDeck() {
        List<String> before = otherDecks();
        assertThat(before).contains("relics_pok_te");

        toggle("ActionCardDeck2");
        assertThat(actionCardDeck()).isEqualTo("action_deck_2_pok_te");
        assertThat(otherDecks()).isEqualTo(before);

        toggle("ActionCardDeck2");
        assertThat(actionCardDeck()).isEqualTo("action_cards_te");
        assertThat(otherDecks()).isEqualTo(before);
    }

    @Test
    void togglingKeepsDecksPickedByHand() {
        decks.getRelics().setChosenKey("relics_absol");
        decks.getExplores().setChosenKey("explores_DS");
        List<String> before = otherDecks();

        toggle("ActionCardDeck2");

        assertThat(otherDecks()).isEqualTo(before);
    }

    @Test
    void theVersionFollowsTheExpansionsWhicheverIsToggledFirst() {
        toggle("ActionCardDeck2");

        toggle("ThundersEdge");
        assertThat(actionCardDeck()).isEqualTo("action_deck_2_pok");

        toggle("ThundersEdge");
        toggle("PoK");
        assertThat(actionCardDeck()).isEqualTo("action_deck_2_te");

        toggle("PoK");
        assertThat(actionCardDeck()).isEqualTo("action_deck_2_pok_te");
    }

    @Test
    void expansionTogglesLeaveOtherActionCardDecksAlone() {
        decks.getActionCards().setChosenKey("action_cards_ds");

        toggle("ThundersEdge");
        toggle("PoK");

        assertThat(actionCardDeck()).isEqualTo("action_cards_ds");
    }

    // The toggle used to set the flag to true on every click, so a game could not leave Thunder's Edge here.
    @Test
    void theThundersEdgeToggleTurnsTheGameModeOffAndOn() {
        assertThat(game.isThundersEdge()).isTrue();

        toggle("ThundersEdge");
        assertThat(game.isThundersEdge()).isFalse();

        toggle("ThundersEdge");
        assertThat(game.isThundersEdge()).isTrue();
    }

    // Drafts saved before the rename stored this setting as "teDemo".
    @ParameterizedTest
    @ValueSource(strings = {"thundersEdge", "teDemo"})
    void savedSettingsKeepThundersEdgeOff(String savedKey) {
        settings.getSourceSettings().getThundersEdge().setVal(false);
        String saved = settings.json();
        assertThat(saved).contains("\"thundersEdge\":");

        JsonNode json = JsonMapperManager.basic().readTree(saved.replace("\"thundersEdge\":", "\"" + savedKey + "\":"));
        MiltySettings loaded = new MiltySettings(new Game(), json);

        assertThat(loaded.getSourceSettings().getThundersEdge().isVal()).isFalse();
    }

    private void toggle(String setting) {
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
        when(event.getMessage().isEphemeral()).thenReturn(true);
        settings.parseInput(
                event,
                SettingsMenu.menuAction + "_" + settings.getSourceSettings().navId() + "_tog" + setting);
    }

    private String actionCardDeck() {
        return decks.getActionCards().getChosenKey();
    }

    private List<String> otherDecks() {
        return Stream.of(
                        decks.getStage1(),
                        decks.getStage2(),
                        decks.getSecrets(),
                        decks.getAgendas(),
                        decks.getTechs(),
                        decks.getRelics(),
                        decks.getExplores(),
                        decks.getStratCards())
                .map(ChoiceSetting::getChosenKey)
                .toList();
    }
}
