package ti4.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.model.Source.ComponentSource;
import ti4.testUtils.BaseTi4Test;

class DeckModelTest extends BaseTi4Test {
    @Test
    void testDeckModels() {
        for (DeckModel deckModel : Mapper.getDecks().values()) {
            assertTrue(deckModel.isValid(), deckModel.getAlias() + " [" + deckModel.getType() + "]: invalid");
            assertTrue(
                    validateCardIDs(deckModel),
                    deckModel.getAlias() + " [" + deckModel.getType() + "]: Invalid CardIDs");
        }
    }

    // The All Uniques decks promise "minus deprecated", but they are fixed card lists: when a card is retired
    // later (e.g. an ACD2 sync), it has to be taken out of them by hand. This catches the ones that were missed.
    // The 0826 set is an old snapshot that is kept as it was, deprecated cards included.
    @Test
    void testAllUniquesDecksListNoDeprecatedCards() {
        for (DeckModel deckModel : Mapper.getDecks().values()) {
            if (!deckModel.getAlias().contains("all_uniques")) continue;
            if (deckModel.getAlias().startsWith("0826_")) continue;
            List<String> deprecated = deckModel.getNewDeck().stream()
                    .filter(cardID -> isDeprecated(deckModel, cardID))
                    .toList();
            assertTrue(deprecated.isEmpty(), deckModel.getAlias() + " lists deprecated cards: " + deprecated);
        }
    }

    private static boolean isDeprecated(DeckModel deckModel, String cardID) {
        EmbeddableModel card = switch (deckModel.getType()) {
            case ACTION_CARD -> Mapper.getActionCard(cardID);
            case AGENDA -> Mapper.getAgenda(cardID);
            case EVENT -> Mapper.getEvent(cardID);
            case EXPLORE -> Mapper.getExplore(cardID);
            case PUBLIC_STAGE_1_OBJECTIVE, PUBLIC_STAGE_2_OBJECTIVE -> Mapper.getPublicObjective(cardID);
            case RELIC -> Mapper.getRelic(cardID);
            case SECRET_OBJECTIVE -> Mapper.getSecretObjective(cardID);
            case TECHNOLOGY -> Mapper.getTech(cardID);
            case OTHER -> null;
        };
        return card != null && card.getSource() == ComponentSource.deprecated;
    }

    private static boolean validateCardIDs(DeckModel deckModel) {
        return switch (deckModel.getType()) {
            case TECHNOLOGY -> validateTechDeck(deckModel);
            case AGENDA -> validateAgendaDeck(deckModel);
            case EVENT -> validateEventDeck(deckModel);
            case ACTION_CARD -> validateActionCardDeck(deckModel);
            case SECRET_OBJECTIVE -> validateSecretObjectiveDeck(deckModel);
            case PUBLIC_STAGE_1_OBJECTIVE, PUBLIC_STAGE_2_OBJECTIVE -> validatePublicObjectiveDecks(deckModel);
            case RELIC -> validateRelicDeck(deckModel);
            case EXPLORE -> validateExploreDecks(deckModel);
            case OTHER -> true;
        };
    }

    private static boolean validateTechDeck(DeckModel deckModel) {
        if (Mapper.getTechs().keySet().containsAll(deckModel.getNewDeck())) return true;
        List<String> missingCardIDs = new ArrayList<>();
        for (String cardID : deckModel.getNewDeck()) {
            if (!Mapper.getTechs().containsKey(cardID)) missingCardIDs.add(cardID);
        }
        System.out.println("Deck **" + deckModel.getName() + "** failed validation due to invalid card IDs: `"
                + missingCardIDs + "`");
        return false;
    }

    private static boolean validateAgendaDeck(DeckModel deckModel) {
        if (Mapper.getAgendas().keySet().containsAll(deckModel.getNewDeck())) return true;
        List<String> missingCardIDs = new ArrayList<>();
        for (String cardID : deckModel.getNewDeck()) {
            if (!Mapper.getAgendas().containsKey(cardID)) missingCardIDs.add(cardID);
        }
        System.out.println("Deck **" + deckModel.getName() + "** failed validation due to invalid card IDs: `"
                + missingCardIDs + "`");
        return false;
    }

    private static boolean validateEventDeck(DeckModel deckModel) {
        if (Mapper.getEvents().keySet().containsAll(deckModel.getNewDeck())) return true;
        List<String> missingCardIDs = new ArrayList<>();
        for (String cardID : deckModel.getNewDeck()) {
            if (!Mapper.getEvents().containsKey(cardID)) missingCardIDs.add(cardID);
        }
        System.out.println("Deck **" + deckModel.getName() + "** failed validation due to invalid card IDs: `"
                + missingCardIDs + "`");
        return false;
    }

    // Like explores, action card decks may list extra copies as <id>extra1 / <id>extra2 (Mapper strips it).
    private static boolean validateActionCardDeck(DeckModel deckModel) {
        if (deckModel.getNewDeck().stream().allMatch(cardID -> Mapper.getActionCard(cardID) != null)) return true;
        List<String> missingCardIDs = new ArrayList<>();
        for (String cardID : deckModel.getNewDeck()) {
            if (Mapper.getActionCard(cardID) == null) missingCardIDs.add(cardID);
        }
        System.out.println("Deck **" + deckModel.getName() + "** failed validation due to invalid card IDs: `"
                + missingCardIDs + "`");
        return false;
    }

    private static boolean validateSecretObjectiveDeck(DeckModel deckModel) {
        if (Mapper.getSecretObjectives().keySet().containsAll(deckModel.getNewDeck())) return true;
        List<String> missingCardIDs = new ArrayList<>();
        for (String cardID : deckModel.getNewDeck()) {
            if (!Mapper.getSecretObjectives().containsKey(cardID)) missingCardIDs.add(cardID);
        }
        System.out.println("Deck **" + deckModel.getName() + "** failed validation due to invalid card IDs: `"
                + missingCardIDs + "`");
        return false;
    }

    private static boolean validatePublicObjectiveDecks(DeckModel deckModel) {
        if (Mapper.getPublicObjectives().keySet().containsAll(deckModel.getNewDeck())) return true;
        List<String> missingCardIDs = new ArrayList<>();
        for (String cardID : deckModel.getNewDeck()) {
            if (!Mapper.getPublicObjectives().containsKey(cardID)) missingCardIDs.add(cardID);
        }
        System.out.println("Deck **" + deckModel.getName() + "** failed validation due to invalid card IDs: `"
                + missingCardIDs + "`");
        return false;
    }

    private static boolean validateRelicDeck(DeckModel deckModel) {
        if (Mapper.getRelics().keySet().containsAll(deckModel.getNewDeck())) return true;
        List<String> missingCardIDs = new ArrayList<>();
        for (String cardID : deckModel.getNewDeck()) {
            if (!Mapper.getRelics().containsKey(cardID)) missingCardIDs.add(cardID);
        }
        System.out.println("Deck **" + deckModel.getName() + "** failed validation due to invalid card IDs: `"
                + missingCardIDs + "`");
        return false;
    }

    // Explore decks may list extra copies as <id>extra1 / <id>extra2, the same suffix the bot uses when it
    // triplicates explores at runtime; Mapper.getExplore strips it.
    private static boolean validateExploreDecks(DeckModel deckModel) {
        if (deckModel.getNewDeck().stream().allMatch(cardID -> Mapper.getExplore(cardID) != null)) return true;
        List<String> missingCardIDs = new ArrayList<>();
        for (String cardID : deckModel.getNewDeck()) {
            if (Mapper.getExplore(cardID) == null) missingCardIDs.add(cardID);
        }
        System.out.println("Deck **" + deckModel.getName() + "** failed validation due to invalid card IDs: `"
                + missingCardIDs + "`");
        return false;
    }
}
