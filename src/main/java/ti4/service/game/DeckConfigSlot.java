package ti4.service.game;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.model.DeckModel;
import ti4.model.DeckModel.DeckType;

@RequiredArgsConstructor
enum DeckConfigSlot {
    ACTION_CARDS(Constants.AC_DECK, DeckType.ACTION_CARD, Game::getAcDeckID, true),
    SECRET_OBJECTIVES(Constants.SO_DECK, DeckType.SECRET_OBJECTIVE, Game::getSoDeckID, true),
    RELICS(Constants.RELIC_DECK, DeckType.RELIC, Game::getRelicDeckID, false),
    AGENDAS(Constants.AGENDA_DECK, DeckType.AGENDA, Game::getAgendaDeckID, true),
    EVENTS(Constants.EVENT_DECK, DeckType.EVENT, Game::getEventDeckID, true),
    STAGE_1_OBJECTIVES(
            Constants.STAGE_1_PUBLIC_DECK, DeckType.PUBLIC_STAGE_1_OBJECTIVE, Game::getStage1PublicDeckID, true),
    STAGE_2_OBJECTIVES(
            Constants.STAGE_2_PUBLIC_DECK, DeckType.PUBLIC_STAGE_2_OBJECTIVE, Game::getStage2PublicDeckID, true),
    EXPLORES(Constants.EXPLORATION_DECKS, DeckType.EXPLORE, Game::getExplorationDeckID, false),
    TECHNOLOGY(Constants.TECHNOLOGY_DECK, DeckType.TECHNOLOGY, Game::getTechnologyDeckID, true);

    @Getter
    private final String key;

    @Getter
    private final DeckType deckType;

    private final Function<Game, String> currentDeckId;

    @Getter
    private final boolean everyCardLocationTracked;

    static DeckConfigSlot ofKey(String key) {
        for (DeckConfigSlot slot : values()) {
            if (slot.key.equals(key)) return slot;
        }
        return null;
    }

    static DeckConfigSlot ofDeckType(DeckType type) {
        for (DeckConfigSlot slot : values()) {
            if (slot.deckType == type) return slot;
        }
        return null;
    }

    String currentDeckId(Game game) {
        return currentDeckId.apply(game);
    }

    boolean hasDrawPile() {
        return this != TECHNOLOGY;
    }

    List<String> drawPile(Game game) {
        List<String> pile = switch (this) {
            case ACTION_CARDS -> game.getActionCards();
            case SECRET_OBJECTIVES -> game.getSecretObjectives();
            case RELICS -> game.getAllRelics();
            case AGENDAS -> game.getAgendas();
            case EVENTS -> game.getEvents();
            case STAGE_1_OBJECTIVES -> game.getPublicObjectives1();
            case STAGE_2_OBJECTIVES -> game.getPublicObjectives2();
            case EXPLORES -> game.getAllExplores();
            case TECHNOLOGY -> null;
        };
        return pile == null ? List.of() : pile;
    }

    List<String> cardsOutsideDrawPile(Game game) {
        List<String> cards = new ArrayList<>();
        Collection<Player> players = game.getPlayers().values();
        switch (this) {
            case ACTION_CARDS -> {
                players.forEach(player -> cards.addAll(player.getActionCards().keySet()));
                cards.addAll(game.getDiscardActionCards().keySet());
                cards.addAll(game.getPlayedActionCards());
            }
            case SECRET_OBJECTIVES -> {
                for (Player player : players) {
                    cards.addAll(player.getSecrets().keySet());
                    cards.addAll(player.getSecretsScored().keySet());
                }
                cards.addAll(game.getSoToPoList());
            }
            case RELICS -> {
                for (Player player : players) {
                    Set<String> held = new LinkedHashSet<>(player.getRelics());
                    held.addAll(player.getExhaustedRelics());
                    cards.addAll(held);
                }
            }
            case AGENDAS -> {
                cards.addAll(game.getDiscardAgendas().keySet());
                cards.addAll(game.getLaws().keySet());
            }
            case EVENTS -> {
                players.forEach(player -> cards.addAll(player.getEvents().keySet()));
                cards.addAll(game.getDiscardedEvents().keySet());
                cards.addAll(game.getEventsInEffect().keySet());
            }
            case STAGE_1_OBJECTIVES -> {
                cards.addAll(game.getRevealedPublicObjectives().keySet());
                cards.addAll(game.getPublicObjectives1Peekable());
            }
            case STAGE_2_OBJECTIVES -> {
                cards.addAll(game.getRevealedPublicObjectives().keySet());
                cards.addAll(game.getPublicObjectives2Peekable());
            }
            case EXPLORES -> {
                cards.addAll(game.getAllExploreDiscard());
                players.forEach(player -> cards.addAll(player.getFragments()));
            }
            case TECHNOLOGY -> {}
        }
        return cards;
    }

    void install(Game game, DeckModel deck, List<String> drawPile, Set<String> excluded) {
        Set<String> keptCards = new LinkedHashSet<>(drawPile);
        switch (this) {
            case ACTION_CARDS -> {
                game.setAcDeckID(deck.getAlias());
                game.setActionCards(drawPile);
                game.removeOverruleIfPurged();
            }
            case SECRET_OBJECTIVES -> {
                game.setSoDeckID(deck.getAlias());
                game.setSecretObjectives(drawPile);
            }
            case RELICS -> {
                game.setRelicDeckID(deck.getAlias());
                game.setRelics(drawPile);
            }
            case AGENDAS -> {
                boolean deckChanged = !deck.getAlias().equals(game.getAgendaDeckID());
                game.setAgendaDeckID(deck.getAlias());
                game.setAgendas(drawPile);
                game.getSentAgendas().keySet().retainAll(keptCards);
                if (deckChanged) game.setUpMandatesFor(deck);
            }
            case EVENTS -> {
                game.setEventDeckID(deck.getAlias());
                game.setEvents(drawPile);
            }
            case STAGE_1_OBJECTIVES -> {
                int peekableCount = game.getPublicObjectives1Peekable().size();
                game.setStage1PublicDeckID(deck.getAlias());
                game.setPublicObjectives1(drawPile);
                dropPeekableNotInDeck(
                        game.getPublicObjectives1Peekable(), game.getPublicObjectives1Peeked(), deck, excluded);
                game.setUpPeekableObjectives(peekableCount, 1);
            }
            case STAGE_2_OBJECTIVES -> {
                int peekableCount = game.getPublicObjectives2Peekable().size();
                game.setStage2PublicDeckID(deck.getAlias());
                game.setPublicObjectives2(drawPile);
                dropPeekableNotInDeck(
                        game.getPublicObjectives2Peekable(), game.getPublicObjectives2Peeked(), deck, excluded);
                game.setUpPeekableObjectives(peekableCount, 2);
            }
            case EXPLORES -> {
                game.setExplorationDeckID(deck.getAlias());
                game.setExploreDeck(drawPile);
            }
            case TECHNOLOGY -> {}
        }
    }

    private static void dropPeekableNotInDeck(
            List<String> peekable, Map<String, List<String>> peeked, DeckModel deck, Set<String> excluded) {
        Set<String> deckCards = Set.copyOf(deck.getNewDeck());
        List<String> dropped = peekable.stream()
                .filter(id -> !deckCards.contains(id) || excluded.contains(id))
                .toList();
        peekable.removeAll(dropped);
        dropped.forEach(peeked::remove);
    }
}
