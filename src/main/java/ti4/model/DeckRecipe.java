package ti4.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

public record DeckRecipe(List<String> deckIDs, List<String> added, List<String> removed) {

    public static final DeckRecipe EMPTY = new DeckRecipe(List.of(), List.of(), List.of());

    public DeckRecipe {
        deckIDs = deckIDs == null ? List.of() : List.copyOf(deckIDs);
        added = added == null ? List.of() : List.copyOf(added);
        removed = removed == null ? List.of() : List.copyOf(removed);
    }

    @JsonIgnore
    public boolean isEmpty() {
        return deckIDs.isEmpty() && added.isEmpty() && removed.isEmpty();
    }

    public List<String> cards(@Nullable DeckModel preset) {
        List<String> cards = new ArrayList<>(baseCards(preset));
        cards.removeAll(removed);
        for (String cardID : added) {
            if (!cards.contains(cardID)) cards.add(cardID);
        }
        return cards;
    }

    private List<String> baseCards(@Nullable DeckModel preset) {
        if (!deckIDs.isEmpty()) return DeckModel.cardsOfDecks(deckIDs);
        return preset == null ? List.of() : preset.getCardIDs();
    }

    public DeckRecipe withDeckIDs(List<String> newDeckIDs) {
        return new DeckRecipe(newDeckIDs, added, removed);
    }

    public DeckRecipe withCardAdded(String cardID) {
        return new DeckRecipe(deckIDs, plus(added, cardID), minus(removed, cardID));
    }

    public DeckRecipe withCardRemoved(String cardID) {
        return new DeckRecipe(deckIDs, minus(added, cardID), plus(removed, cardID));
    }

    private static List<String> plus(List<String> list, String cardID) {
        if (list.contains(cardID)) return list;
        List<String> result = new ArrayList<>(list);
        result.add(cardID);
        return result;
    }

    private static List<String> minus(List<String> list, String cardID) {
        List<String> result = new ArrayList<>(list);
        result.remove(cardID);
        return result;
    }
}
