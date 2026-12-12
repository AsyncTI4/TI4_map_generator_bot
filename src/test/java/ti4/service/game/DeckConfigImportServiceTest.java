package ti4.service.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.json.JsonMapperManager;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

/**
 * Drives the Deck-editor config importer against real deck data. Each named slot (and each
 * exclusion list for a deck the game uses) is rebuilt to full deck − exclusions − cards already
 * elsewhere in the game, so importing twice is idempotent and a corrected config repairs the game.
 */
class DeckConfigImportServiceTest extends BaseTi4Test {

    private static final String USER_ID = "test-user-id";

    private Game game;
    private SlashCommandInteractionEvent event;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("deck-import-test");
        game.addPlayer(USER_ID, "winnu");
        // Only used for messaging (null-safe in testing mode) and SetDeckService's optional reset_deck lookup,
        // which a Mockito mock would answer with null instead of the real default.
        event = mock(SlashCommandInteractionEvent.class);
        when(event.getOption(eq("reset_deck"), eq(Boolean.FALSE), any())).thenReturn(false);
    }

    private String importJson(String json) throws Exception {
        return DeckConfigImportService.applyConfig(
                event, game, JsonMapperManager.basic().readValue(json, DeckConfigImportService.DeckConfigIO.class));
    }

    private static String config(String slots, String exclusions) {
        return "{ \"schema\": \"ti4-deck-editor-config\", \"slots\": { " + slots + " }, \"exclusions\": { " + exclusions
                + " } }";
    }

    private static int fullSize(String alias) {
        return Mapper.getDeck(alias).getCardCount();
    }

    @Test
    void slotChangeRepointsDeckIdAndMaterializesLiveDeck() throws Exception {
        importJson(config("\"relic_deck\": \"relics_pok\"", ""));

        assertEquals("relics_pok", game.getRelicDeckID());
        assertEquals(fullSize("relics_pok"), game.getAllRelics().size());
    }

    @Test
    void exclusionRemovesNamedCardFromLiveDeck() throws Exception {
        importJson(config("\"relic_deck\": \"relics_pok\"", "\"relics_pok\": [\"codex\"]"));

        assertFalse(game.getAllRelics().contains("codex"));
        assertEquals(fullSize("relics_pok") - 1, game.getAllRelics().size());
    }

    @Test
    void unknownSlotDeckAndTechExclusionDoNotAbortTheImport() throws Exception {
        String summary = importJson(config(
                "\"relic_deck\": \"relics_pok\", \"ac_deck\": \"not_a_real_deck\"",
                "\"relics_pok\": [\"codex\"], \"techs_pok_c4\": [\"gravitydrive\"]"));

        assertEquals("relics_pok", game.getRelicDeckID());
        assertFalse(game.getAllRelics().contains("codex"));
        assertEquals("action_cards_te", game.getAcDeckID());
        assertTrue(summary.contains("Exclusions for 'techs_pok_c4' skipped (1 cards)"), summary);
    }

    @Test
    void exclusionsForDeckNotInUseAreSkippedWithOneLine() throws Exception {
        // The real bug: a leftover action_cards_br list stripped shared cards from the 0826 deck. Here PoK's
        // cards all exist in the TE deck the game uses.
        String summary = importJson(
                config("\"ac_deck\": \"action_cards_te\"", "\"action_cards_pok\": [\"abs\", \"assassin\", \"blitz\"]"));

        assertEquals(fullSize("action_cards_te"), game.getActionCards().size());
        assertTrue(game.getActionCards().containsAll(List.of("abs", "assassin", "blitz")));
        assertTrue(
                summary.contains("- Exclusions for 'action_cards_pok' skipped (3 cards): not the game's current"
                        + " action card deck (current: action_cards_te)"),
                summary);
        assertEquals(
                1, summary.lines().filter(l -> l.contains("action_cards_pok")).count(), summary);
    }

    @Test
    void importingTheSameConfigTwiceGivesTheSameDeckAndOutput() throws Exception {
        String json = config("\"ac_deck\": \"action_cards_te\"", "\"action_cards_te\": [\"abs\", \"not_a_card\"]");

        String first = importJson(json);
        List<String> firstPile = new ArrayList<>(game.getActionCards());
        String second = importJson(json);

        assertEquals(first, second);
        assertEquals(new HashSet<>(firstPile), new HashSet<>(game.getActionCards()));
        assertEquals(firstPile.size(), game.getActionCards().size());
        assertFalse(second.contains("not present"), second);
    }

    @Test
    void correctedConfigRestoresCardsAnEarlierImportRemoved() throws Exception {
        importJson(config("\"ac_deck\": \"action_cards_te\"", "\"action_cards_te\": [\"abs\", \"assassin\"]"));
        // What the old importer did with a stale list for another deck: a silent per-card removal.
        game.removeACFromGame("blitz");

        importJson(config("\"ac_deck\": \"action_cards_te\"", "\"action_cards_te\": [\"abs\"]"));

        assertFalse(game.getActionCards().contains("abs"));
        assertTrue(game.getActionCards().contains("assassin"));
        assertTrue(game.getActionCards().contains("blitz"));
        assertEquals(fullSize("action_cards_te") - 1, game.getActionCards().size());
    }

    @Test
    void exclusionListForTheCurrentDeckRebuildsItWithoutANamedSlot() throws Exception {
        String summary = importJson(config("", "\"action_cards_te\": [\"abs\"]"));

        assertFalse(game.getActionCards().contains("abs"));
        assertTrue(summary.contains("- ac_deck: rebuilt action_cards_te"), summary);
    }

    @Test
    void midGameImportLeavesHandsDiscardsAndPlayUntouched() throws Exception {
        importJson(config("\"ac_deck\": \"action_cards_te\"", ""));
        Player player = game.getPlayer(USER_ID);
        player.setActionCard("assassin");
        game.getDiscardActionCards().put("blitz", 5);
        game.getPlayedActionCards().add("bribery");
        game.setPhaseOfGame("action");

        String summary = importJson(config("\"ac_deck\": \"action_cards_te\"", "\"action_cards_te\": [\"abs\"]"));

        assertTrue(player.getActionCards().containsKey("assassin"));
        assertTrue(game.getDiscardActionCards().containsKey("blitz"));
        assertTrue(game.getPlayedActionCards().contains("bribery"));
        List<String> pile = game.getActionCards();
        assertFalse(pile.contains("assassin")
                || pile.contains("blitz")
                || pile.contains("bribery")
                || pile.contains("abs"));
        assertEquals(fullSize("action_cards_te") - 4, pile.size());
        assertTrue(summary.contains("(1 excluded, 3 in hands/discard/play)"), summary);
    }

    @Test
    void relicPurgedWithoutRecordIsNotRebuiltOnceTheGameHasStarted() throws Exception {
        importJson(config("\"relic_deck\": \"relics_pok\"", ""));
        game.getPlayer(USER_ID).addRelic("shard");
        game.removeRelicFromGame("shard");
        // Purged in play: gone from the deck with no trace anywhere else.
        game.removeRelicFromGame("stellarconverter");
        game.setPhaseOfGame("action");

        String skipped = importJson(config("\"relic_deck\": \"relics_pok\"", ""));

        assertFalse(game.getAllRelics().contains("stellarconverter"));
        assertTrue(skipped.contains("- relic_deck: not rebuilt — 1 card(s) of relics_pok"), skipped);

        String rebuilt = importJson(
                config("\"relic_deck\": \"relics_pok\"", "\"relics_pok\": [\"stellarconverter\", \"codex\"]"));

        assertTrue(rebuilt.contains("- relic_deck: rebuilt relics_pok"), rebuilt);
        assertFalse(game.getAllRelics().contains("codex"));
        assertFalse(game.getAllRelics().contains("shard"));
        assertEquals(fullSize("relics_pok") - 3, game.getAllRelics().size());
    }

    @Test
    void unknownExclusionIdsAreReportedOnceAndCapped() throws Exception {
        List<String> bogus = new ArrayList<>();
        for (int i = 0; i < 12; i++) bogus.add("\"bogus" + i + "\"");
        String summary = importJson(
                config("\"relic_deck\": \"relics_pok\"", "\"relics_pok\": [" + String.join(",", bogus) + "]"));

        assertTrue(summary.contains("12 id(s) are not in that deck"), summary);
        assertTrue(summary.contains("…and 2 more"), summary);
        assertFalse(summary.contains("bogus10"), summary);
    }

    @Test
    void purgeExploreReportsWhetherTheCardWasPresent() throws Exception {
        importJson(config("\"exploration_decks\": \"explores_pok\"", ""));
        game.discardExplore("aw2");

        assertTrue(game.purgeExplore("aw1"));
        assertTrue(game.purgeExplore("aw2"));
        assertFalse(game.purgeExplore("aw1"));
    }
}
