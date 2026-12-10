package ti4.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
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

    // A preset built from other decks must only name plain card-list decks that exist and hold the same kind
    // of card. A listed deck that is itself built from decks is not supported: it would contribute no cards.
    @Test
    void testListedDecksExistAndMatchTheirPresetType() {
        for (DeckModel deckModel : Mapper.getDecks().values()) {
            if (!deckModel.isBuiltFromDecks()) continue;
            for (String deckID : deckModel.getDeckIDs()) {
                DeckModel listed = Mapper.getDeck(deckID);
                assertTrue(listed != null, deckModel.getAlias() + ": unknown deck " + deckID);
                assertTrue(
                        listed.getType() == deckModel.getType(),
                        deckModel.getAlias() + ": listed deck " + deckID + " is a " + listed.getType() + " deck");
                assertTrue(
                        !listed.isBuiltFromDecks() && listed.getCardIDs() != null,
                        deckModel.getAlias() + ": listed deck " + deckID + " must be a plain card list");
            }
        }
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
