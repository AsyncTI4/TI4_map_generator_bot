package ti4.ai.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.function.Function;
import ti4.ai.agenda.AgendaKnowledge;
import ti4.game.Game;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.service.info.KnownCardsService;
import ti4.service.info.KnownCardsService.KnownCardType;

// One sample of everything a deciding seat cannot see, for a lookahead from its point of view. It is built so that two
// games that differ only in hidden information give the same sample for the same seed:
//
// - Every hidden pool is sorted by id before it is shuffled, so the deal does not depend on the real order.
// - Other seats' action cards and unscored secrets all go back into their decks and are dealt again into the same
//   slots. The cards the deciding seat legally knows are still in a hand (KnownCardsService: shown or passed to it,
//   with no hidden removal from that hand since) are dealt back to that hand first, as the lowest id of that name, so
//   which copy of a duplicated card was really held does not show. Cards leave hands through the maps, not
//   removeActionCard/removeSecret, so the hidden-removal counters behind everyone's known-card records do not move.
// - Promissory notes: public trade summaries show only that a note moved, never whose (TransactionHelper builds them
//   with the card text hidden), so every note in other seats' hands is pooled and dealt again into the same places;
//   each seat keeps how many it holds, which is public. Notes stay put when their place is public or known to the
//   deciding seat: play areas, notes that are always played straight to a play area (Support for the Throne,
//   Alliance), the deciding seat's own hand and the notes it owns.
// - Decks (action cards, secrets, relics, explores) are shuffled; agendas the deciding seat knows stay on top; the
//   unrevealed public objectives the deciding seat did not peek at are dealt again into their places, and another
//   seat's peek follows its place, not its card. Drawn-but-unplaced agenda marks (a Politics peek left open) are
//   cleared: those cards never left the deck and are shuffled with it.
// - What other seats know about third parties' hands (knownCards_* records, AI agenda knowledge) is cleared: it was
//   learned about the real hands. Their records about the deciding seat stay, since the deciding seat knows what it
//   showed them.
//
// Model bias, not a leak: pooled notes put other owners' notes in hands that never traded for them, because which
// trades moved which notes is not reconstructed from the public trade history.
//
// What other seats' AIs remember, and their cards-info threads, live outside the save; StatusHorizonProbe clears and
// reposts them.
final class HiddenWorld {

    static final String AGENDA_KNOWLEDGE_KEY = "aiAgendaKnowledge";
    private static final String KNOWN_CARDS_PREFIX = "knownCards_";

    private HiddenWorld() {}

    // Why this branch point cannot be determinized safely, or empty when it can.
    static Optional<String> ineligible(Game game, Player decider) {
        if (game.isFowMode()) return Optional.of("fog of war");
        if (game.isOmegaPhaseMode()) return Optional.of("omega phase");
        if (game.isRedTapeMode() || game.isSecretsOnlyMode() || game.isCivilizedSocietyMode())
            return Optional.of("variant objective rules");
        if (game.getSecretObjectives().stream().anyMatch(HiddenWorld::multipliedCopy))
            return Optional.of("multiplied secret objective deck");
        for (Player player : others(game, decider)) {
            String faction = player.getFaction();
            if (!player.getPlotCards().isEmpty()) return Optional.of(faction + " holds plot cards");
            if (player.getSecrets().keySet().stream().anyMatch(HiddenWorld::multipliedCopy))
                return Optional.of("multiplied secret objective deck");
            if (!game.getStoredValue(faction + "queuedSOScore").isEmpty())
                return Optional.of(faction + " has a queued secret");
            String round = "Round" + game.getRound();
            if (!game.getStoredValue(faction + round + "PreScoredSO").isEmpty()
                    || !game.getStoredValue(faction + round + "PreScoredPO").isEmpty())
                return Optional.of(faction + " pre-scored an objective");
            if (!game.getStoredValue("queuedWhensFor" + faction).isEmpty()
                    || !game.getStoredValue(faction + "queuedWhensFor").isEmpty())
                return Optional.of(faction + " queued an agenda when");
        }
        return Optional.empty();
    }

    static void determinize(Game game, Player decider, Random random) {
        List<Player> others = others(game, decider);
        Map<Player, List<String>> knownCards = knownNames(decider, others, KnownCardType.ACTION_CARD);
        Map<Player, List<String>> knownSecrets = knownNames(decider, others, KnownCardType.SECRET_OBJECTIVE);
        Map<Player, List<Integer>> actionSlots = returnAll(game.getActionCards(), others, Player::getActionCards);
        Map<Player, List<Integer>> secretSlots = returnAll(game.getSecretObjectives(), others, Player::getSecrets);
        Map<Player, List<String>> keptCards =
                takeKnown(game.getActionCards(), knownCards, KnownCardsService::actionCardName);
        Map<Player, List<String>> keptSecrets =
                takeKnown(game.getSecretObjectives(), knownSecrets, KnownCardsService::secretObjectiveName);
        shuffleSorted(game.getActionCards(), random);
        shuffleSorted(game.getSecretObjectives(), random);
        shuffleSorted(game.getAllRelics(), random);
        shuffleSorted(game.getAllExplores(), random);
        shuffleAgendas(game, decider, random);
        game.resetDrawStateAgendas();
        shuffleUnseen(
                game.getPublicObjectives1Peekable(),
                game.getPublicObjectives1(),
                game.getPublicObjectives1Peeked(),
                decider,
                random);
        shuffleUnseen(
                game.getPublicObjectives2Peekable(),
                game.getPublicObjectives2(),
                game.getPublicObjectives2Peeked(),
                decider,
                random);
        deal(game.getActionCards(), actionSlots, keptCards, Player::getActionCards, "action card");
        deal(game.getSecretObjectives(), secretSlots, keptSecrets, Player::getSecrets, "secret objective");
        redealNotes(game, decider, others, random);
        forgetThirdPartyKnowledge(decider, others);
    }

    static List<Player> others(Game game, Player decider) {
        return game.getRealPlayers().stream()
                .filter(player -> !player.getUserID().equals(decider.getUserID()))
                .toList();
    }

    private static boolean multipliedCopy(String id) {
        return id.contains("extra1") || id.contains("extra2");
    }

    // Takes every card out of the other seats' hands, back into the deck, and remembers the slots, sorted.
    private static Map<Player, List<Integer>> returnAll(
            List<String> deck, List<Player> others, Function<Player, Map<String, Integer>> hand) {
        Map<Player, List<Integer>> slots = new LinkedHashMap<>();
        for (Player player : others) {
            Map<String, Integer> cards = hand.apply(player);
            List<Integer> freed = new ArrayList<>(cards.values());
            Collections.sort(freed);
            deck.addAll(cards.keySet());
            cards.clear();
            slots.put(player, freed);
        }
        return slots;
    }

    // For each seat, takes out of the deck the lowest id of each card name the deciding seat knows that seat holds.
    private static Map<Player, List<String>> takeKnown(
            List<String> deck, Map<Player, List<String>> knownNames, Function<String, String> nameOf) {
        Map<Player, List<String>> kept = new LinkedHashMap<>();
        knownNames.forEach((player, names) -> {
            List<String> ids = new ArrayList<>();
            for (String name : names) {
                deck.stream()
                        .filter(id -> name.equals(nameOf.apply(id)))
                        .sorted()
                        .findFirst()
                        .ifPresent(id -> {
                            deck.remove(id);
                            ids.add(id);
                        });
            }
            kept.put(player, ids);
        });
        return kept;
    }

    private static void deal(
            List<String> deck,
            Map<Player, List<Integer>> slots,
            Map<Player, List<String>> kept,
            Function<Player, Map<String, Integer>> hand,
            String what) {
        slots.forEach((player, freed) -> {
            Iterator<String> known = kept.getOrDefault(player, List.of()).iterator();
            for (int slot : freed) {
                if (known.hasNext()) {
                    hand.apply(player).put(known.next(), slot);
                    continue;
                }
                if (deck.isEmpty()) throw new IllegalStateException("the " + what + " deck ran dry while redealing");
                hand.apply(player).put(deck.removeFirst(), slot);
            }
            known.forEachRemaining(deck::add);
        });
    }

    private static Map<Player, List<String>> knownNames(Player decider, List<Player> others, KnownCardType type) {
        Map<Player, List<String>> names = new LinkedHashMap<>();
        for (Player other : others) names.put(other, known(decider, other, type));
        return names;
    }

    // The deciding seat's known-card records about one other seat that must still be true: cards shown or passed to it
    // with no hidden removal from that hand since. Names, as KnownCardsService stores them, sorted.
    private static List<String> known(Player decider, Player target, KnownCardType type) {
        String key = type == KnownCardType.ACTION_CARD ? "ac" : "so";
        int hiddenRemovals = counter(target, "cardsLeftHand_" + key) - counter(target, "cardsLeftHandPublicly_" + key);
        List<String> names = new ArrayList<>();
        for (String stored : decider.getStoredList(KNOWN_CARDS_PREFIX + key + "_" + seatKey(target))) {
            int separator = stored.lastIndexOf(':');
            if (separator < 0) continue;
            int atReveal = Integer.parseInt(stored.substring(separator + 1));
            if (hiddenRemovals - atReveal == 0) names.add(stored.substring(0, separator));
        }
        Collections.sort(names);
        return names;
    }

    private static int counter(Player player, String key) {
        String value = player.getStoredValue(key);
        return value.isEmpty() ? 0 : Integer.parseInt(value);
    }

    private static String seatKey(Player target) {
        String faction = target.getFaction();
        return "obsidian".equals(faction) ? "firmament" : faction;
    }

    private static void shuffleSorted(List<String> deck, Random random) {
        if (deck == null) return;
        Collections.sort(deck);
        Collections.shuffle(deck, random);
    }

    private static void shuffleAgendas(Game game, Player decider, Random random) {
        List<String> agendas = game.getAgendas();
        if (agendas == null) return;
        List<String> knownTop = AgendaKnowledge.knownTop(game, decider);
        agendas.removeAll(knownTop);
        shuffleSorted(agendas, random);
        agendas.addAll(0, knownTop);
    }

    // Reveals take the peekable list first and then the deck, so the two are one hidden order. An objective the
    // deciding seat peeked at keeps its place; the rest are dealt again into the remaining places, and other seats'
    // peeks stay with the place they looked at.
    private static void shuffleUnseen(
            List<String> peekable, List<String> deck, Map<String, List<String>> peeked, Player decider, Random random) {
        List<String> stack = deck == null ? new ArrayList<>() : deck;
        String me = decider.getUserID();
        Map<Integer, List<String>> peeksByPlace = new HashMap<>();
        for (int place = 0; place < peekable.size(); place++) {
            String objective = peekable.get(place);
            List<String> peekers = peeked.getOrDefault(objective, List.of());
            if (!peekers.isEmpty() && !peekers.contains(me)) peeksByPlace.put(place, peeked.remove(objective));
        }
        List<String> order = new ArrayList<>();
        for (String objective : peekable) if (unseen(peeked, objective, me)) order.add(objective);
        for (String objective : stack) if (unseen(peeked, objective, me)) order.add(objective);
        shuffleSorted(order, random);
        Iterator<String> next = order.iterator();
        peekable.replaceAll(objective -> unseen(peeked, objective, me) ? next.next() : objective);
        stack.replaceAll(objective -> unseen(peeked, objective, me) ? next.next() : objective);
        peeksByPlace.forEach((place, peekers) -> peeked.put(peekable.get(place), peekers));
    }

    // Other seats' peeks are moved out of the map before the deal, so only the deciding seat's peeks count here.
    private static boolean unseen(Map<String, List<String>> peeked, String objective, String me) {
        return !peeked.getOrDefault(objective, List.of()).contains(me);
    }

    private static void redealNotes(Game game, Player decider, List<Player> others, Random random) {
        List<Place> places = new ArrayList<>();
        for (Player holder : others) {
            List<String> inPlayArea = holder.getPromissoryNotesInPlayArea();
            List<Map.Entry<String, Integer>> bySlot =
                    new ArrayList<>(holder.getPromissoryNotes().entrySet());
            bySlot.sort(Map.Entry.comparingByValue());
            for (Map.Entry<String, Integer> note : bySlot) {
                if (inPlayArea.contains(note.getKey()) || placeIsPublic(note.getKey())) continue;
                if (decider.ownsPromissoryNote(note.getKey())) continue;
                places.add(new Place(holder, note.getKey(), note.getValue()));
            }
        }
        List<String> identities =
                new ArrayList<>(places.stream().map(Place::note).toList());
        shuffleSorted(identities, random);
        places.forEach(place -> place.holder().getPromissoryNotes().remove(place.note()));
        for (int i = 0; i < places.size(); i++) {
            places.get(i)
                    .holder()
                    .getPromissoryNotes()
                    .put(identities.get(i), places.get(i).slot());
        }
    }

    private static boolean placeIsPublic(String note) {
        PromissoryNoteModel model = Mapper.getPromissoryNote(note);
        return model == null || model.isPlayedDirectlyToPlayArea();
    }

    private record Place(Player holder, String note, int slot) {}

    private static void forgetThirdPartyKnowledge(Player decider, List<Player> others) {
        String aboutDecider = "_" + seatKey(decider);
        for (Player viewer : others) {
            viewer.removeStoredValue(AGENDA_KNOWLEDGE_KEY);
            for (String stored : new ArrayList<>(viewer.getStoredValueMap().keySet())) {
                String key = ti4.helpers.StringHelper.unescape(stored);
                if (key.startsWith(KNOWN_CARDS_PREFIX) && !key.endsWith(aboutDecider)) {
                    viewer.removeStoredValue(key);
                }
            }
        }
    }
}
