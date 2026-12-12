package ti4.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.SaveText;
import ti4.helpers.RandomHelper;
import ti4.model.Mapper;
import ti4.service.info.KnownCardsService;
import ti4.testUtils.BaseTi4Test;

// The deciding seat is Nekro. Sol and Xxcha are the other seats whose hidden state must not reach Nekro's lookahead.
class HiddenWorldTest extends BaseTi4Test {

    private static final String XXCHA_ID = "200000000000000002";
    private static final String KNOWN_SABOTAGE = "sabo1";

    private Game base;

    @BeforeEach
    void setUp() {
        AiTestGame test = new AiTestGame();
        Game game = test.game;
        Player xxcha = test.addSeat(XXCHA_ID, "xxcha", "green");
        game.setActionCards(new ArrayList<>(Mapper.getDeck("action_cards_pok").getNewDeck()));
        game.setRelics(Mapper.getDeck("relics_pok").getNewDeck());
        game.setAgendas(new ArrayList<>(Mapper.getDeck("agendas_pok").getNewDeck()));
        game.setSecretObjectives(
                new ArrayList<>(Mapper.getDeck("secret_objectives_pok").getNewDeck()));
        game.setPublicObjectives1(
                new ArrayList<>(Mapper.getDeck("public_stage_1_objectives_pok").getNewDeck()));
        game.setPublicObjectives2(
                new ArrayList<>(Mapper.getDeck("public_stage_2_objectives_pok").getNewDeck()));
        game.getActionCards().removeIf(card -> card.startsWith("sabo"));
        for (Player player : List.of(test.nekro, test.sol, xxcha)) {
            for (int i = 0; i < 3; i++) game.drawActionCard(player.getUserID());
            game.drawSecretObjective(player.getUserID());
            int slot = 1;
            for (String note : Mapper.getColorPromissoryNoteIDs(game, player.getColor())) {
                player.getPromissoryNotesOwned().add(note);
                player.setPromissoryNote(note, slot++);
            }
        }
        game.drawSecretObjective(test.sol.getUserID());
        // Sol holds a Sabotage that Nekro was shown. Sabotage has several copies, so which copy is not known. Sol also
        // holds a card Nekro saw before Sol lost a card in secret: that record is stale.
        test.sol.getActionCards().put(KNOWN_SABOTAGE, 90);
        game.getActionCards().addAll(List.of("sabo2", "sabo3", "sabo4"));
        test.sol.setStoredValue("cardsLeftHand_ac", "1");
        test.nekro.addToStoredList("knownCards_ac_sol", "Sabotage:1");
        String stale = test.sol.getActionCards().keySet().stream()
                .filter(card -> !KNOWN_SABOTAGE.equals(card))
                .sorted()
                .findFirst()
                .orElseThrow();
        test.nekro.addToStoredList("knownCards_ac_sol", KnownCardsService.actionCardName(stale) + ":0");
        // Sol gave Xxcha one of its notes in a trade (the public summary never says which); Xxcha's Support for the
        // Throne sits in Sol's play area, which is public.
        String solNote = hiddenNotes(test.sol).getFirst();
        int solSlot = test.sol.getPromissoryNotes().remove(solNote);
        xxcha.setPromissoryNote(solNote, solSlot + 50);
        String xxchaThrone = "green_sftt";
        xxcha.getPromissoryNotes().remove(xxchaThrone);
        test.sol.setPromissoryNote(xxchaThrone, 60);
        test.sol.addPromissoryNoteToPlayArea(xxchaThrone);
        // Two unrevealed stage 1 objectives and one stage 2 objective are peekable.
        game.getPublicObjectives1Peekable().add(game.getPublicObjectives1().removeFirst());
        game.getPublicObjectives1Peekable().add(game.getPublicObjectives1().removeFirst());
        game.getPublicObjectives2Peekable().add(game.getPublicObjectives2().removeFirst());
        // Sol saw one of Xxcha's cards and Xxcha saw one of Nekro's.
        String xxchaCard = xxcha.getActionCards().keySet().iterator().next();
        test.sol.addToStoredList("knownCards_ac_xxcha", KnownCardsService.actionCardName(xxchaCard) + ":0");
        String nekroCard = test.nekro.getActionCards().keySet().iterator().next();
        xxcha.addToStoredList("knownCards_ac_nekro", KnownCardsService.actionCardName(nekroCard) + ":0");
        test.sol.setStoredValue(HiddenWorld.AGENDA_KNOWLEDGE_KEY, "2~30~");
        base = game;
    }

    @AfterEach
    void unseed() {
        RandomHelper.unseedThisThread();
    }

    @Test
    void gamesThatDifferOnlyInHiddenStateGiveTheSameWorld() {
        for (long seed = 1; seed <= 6; seed++) {
            Game a = copy(base);
            Game b = copy(base);
            reshuffleHiddenState(b);
            assertThat(SaveText.of(a)).isNotEqualTo(SaveText.of(b));

            HiddenWorld.determinize(a, nekro(a), new Random(seed));
            HiddenWorld.determinize(b, nekro(b), new Random(seed));

            assertThat(differingLines(SaveText.of(a), SaveText.of(b)))
                    .as("save lines that differ in the world for seed " + seed)
                    .isEmpty();
        }
    }

    @Test
    void keepsWhatTheDecidingSeatKnowsAndPublicState() {
        Game game = copy(base);
        Player nekro = nekro(game);
        Player sol = game.getPlayerFromColorOrFaction("sol");
        Player xxcha = game.getPlayerFromColorOrFaction("xxcha");
        Map<String, Integer> nekroCards = new HashMap<>(nekro.getActionCards());
        Map<String, Integer> nekroSecrets = new HashMap<>(nekro.getSecrets());
        Map<String, Integer> nekroNotes = new HashMap<>(nekro.getPromissoryNotes());
        int solCards = sol.getActionCards().size();
        List<Integer> solSlots = sorted(sol.getActionCards().values());
        List<String> allCards = allActionCards(game);

        HiddenWorld.determinize(game, nekro, new Random(7));

        assertThat(nekro.getActionCards()).isEqualTo(nekroCards);
        assertThat(nekro.getSecrets()).isEqualTo(nekroSecrets);
        assertThat(nekro.getPromissoryNotes()).isEqualTo(nekroNotes);
        assertThat(sol.getActionCards()).hasSize(solCards);
        assertThat(sorted(sol.getActionCards().values())).isEqualTo(solSlots);
        assertThat(sol.getActionCards())
                .as("the Sabotage Nekro knows about stays, as the lowest Sabotage id")
                .containsKey("sabo1");
        assertThat(allActionCards(game)).as("no card lost or duplicated").isEqualTo(allCards);
        assertThat(sol.getPromissoryNotesInPlayArea()).containsExactly("green_sftt");
        assertThat(sol.getPromissoryNotes()).containsKey("green_sftt");
        assertThat(sol.getStoredValue("cardsLeftHand_ac"))
                .as("hidden-removal counter")
                .isEqualTo("1");
        assertThat(sol.getStoredList("knownCards_ac_xxcha"))
                .as("Sol's knowledge of Xxcha")
                .isEmpty();
        assertThat(xxcha.getStoredList("knownCards_ac_nekro"))
                .as("Xxcha's knowledge of Nekro")
                .hasSize(1);
        assertThat(sol.getStoredValue(HiddenWorld.AGENDA_KNOWLEDGE_KEY)).isEmpty();
    }

    @Test
    void notesInHandsArePooledWhilePublicNotesStay() {
        // Which notes Xxcha holds is hidden, so across worlds they must come from different owners; how many each seat
        // holds is public and stays. Support for the Throne and Alliance are always played face up, so their places
        // are public and they never move.
        Set<String> xxchaOwners = new HashSet<>();
        Game original = copy(base);
        Map<String, Integer> counts = noteCounts(original);
        for (long seed = 1; seed <= 20; seed++) {
            Game game = copy(base);
            HiddenWorld.determinize(game, nekro(game), new Random(seed));
            assertThat(noteCounts(game)).isEqualTo(counts);
            Player sol = game.getPlayerFromColorOrFaction("sol");
            Player xxcha = game.getPlayerFromColorOrFaction("xxcha");
            assertThat(sol.getPromissoryNotes()).containsKeys("blue_sftt", "green_sftt");
            assertThat(xxcha.getPromissoryNotes()).doesNotContainKey("blue_sftt");
            for (Player player : game.getRealPlayers()) {
                for (String note : player.getPromissoryNotes().keySet()) {
                    if (!"nekro".equals(player.getFaction()) && note.startsWith("black_")) {
                        assertThat(original.getPlayerFromColorOrFaction(player.getFaction())
                                        .getPromissoryNotes())
                                .as("a note Nekro owns stays where Nekro gave it")
                                .containsKey(note);
                    }
                }
            }
            xxcha.getPromissoryNotes().keySet().forEach(note -> xxchaOwners.add(note.substring(0, note.indexOf('_'))));
        }
        assertThat(xxchaOwners).contains("blue", "green");
    }

    @Test
    void anotherSeatsPeekFollowsThePlaceItLookedAt() {
        boolean moved = false;
        for (long seed = 1; seed <= 20 && !moved; seed++) {
            Game game = copy(base);
            Player xxcha = game.getPlayerFromColorOrFaction("xxcha");
            Player nekro = nekro(game);
            List<String> peekable = game.getPublicObjectives1Peekable();
            String xxchaPeek = peekable.get(0);
            String nekroPeek = peekable.get(1);
            game.getPublicObjectives1Peeked().put(xxchaPeek, new ArrayList<>(List.of(xxcha.getUserID())));
            game.getPublicObjectives1Peeked().put(nekroPeek, new ArrayList<>(List.of(nekro.getUserID())));

            HiddenWorld.determinize(game, nekro, new Random(seed));

            assertThat(peekable.get(1)).as("Nekro's peek keeps its place").isEqualTo(nekroPeek);
            List<String> peekedByXxcha = game.getPublicObjectives1Peeked().entrySet().stream()
                    .filter(entry -> entry.getValue().contains(xxcha.getUserID()))
                    .map(Map.Entry::getKey)
                    .toList();
            assertThat(peekedByXxcha).as("Xxcha's peek sits on place 0 only").containsExactly(peekable.get(0));
            moved = !peekable.get(0).equals(xxchaPeek);
        }
        assertThat(moved).as("some world dealt another objective into place 0").isTrue();
    }

    // A Politics peek left unplaced marks the top two agendas as drawn while they stay in the deck. That must not stop
    // a
    // branch, and the world must not keep the marks, which would tell the sampled game which cards another seat saw.
    @Test
    void agendasDrawnButNotPlacedAreShuffledBackWithTheDeck() {
        boolean moved = false;
        for (long seed = 1; seed <= 20 && !moved; seed++) {
            Game game = copy(base);
            Player nekro = nekro(game);
            List<String> drawn = new ArrayList<>(
                    List.of(game.drawAgenda().getKey(), game.drawAgenda().getKey()));
            int deckSize = game.getAgendas().size();
            assertThat(HiddenWorld.ineligible(game, nekro)).isEmpty();

            HiddenWorld.determinize(game, nekro, new Random(seed));

            assertThat(game.getSentAgendas()).isEmpty();
            assertThat(game.getAgendas()).hasSize(deckSize).containsAll(drawn);
            moved = !game.getAgendas().subList(0, 2).equals(drawn);
        }
        assertThat(moved).as("some world moved the drawn agendas off the top").isTrue();
    }

    // Moves every piece of hidden state the way a different real game could have it, leaving all public state alone.
    private static void reshuffleHiddenState(Game game) {
        Player sol = game.getPlayerFromColorOrFaction("sol");
        Player xxcha = game.getPlayerFromColorOrFaction("xxcha");
        // The Sabotage Nekro knows about is another copy, and the card behind the stale record has moved on.
        int saboSlot = sol.getActionCards().remove(KNOWN_SABOTAGE);
        game.getActionCards().remove("sabo3");
        sol.getActionCards().put("sabo3", saboSlot);
        game.getActionCards().add(KNOWN_SABOTAGE);
        String solCard = sol.getActionCards().keySet().stream()
                .filter(card -> !card.startsWith("sabo"))
                .sorted()
                .findFirst()
                .orElseThrow();
        String xxchaCard = xxcha.getActionCards().keySet().iterator().next();
        swap(sol.getActionCards(), solCard, xxcha.getActionCards(), xxchaCard);
        String solSecret = sol.getSecrets().keySet().iterator().next();
        String xxchaSecret = xxcha.getSecrets().keySet().iterator().next();
        swap(sol.getSecrets(), solSecret, xxcha.getSecrets(), xxchaSecret);
        // A different trade history: Sol holds one of Xxcha's notes and Xxcha one more of Sol's. The per-owner counts
        // differ; only the per-seat counts are the same.
        String solOwn = hiddenNotes(sol).stream()
                .filter(note -> note.startsWith("blue_"))
                .findFirst()
                .orElseThrow();
        String xxchaOwn = hiddenNotes(xxcha).stream()
                .filter(note -> note.startsWith("green_"))
                .findFirst()
                .orElseThrow();
        swap(sol.getPromissoryNotes(), solOwn, xxcha.getPromissoryNotes(), xxchaOwn);
        Collections.reverse(game.getActionCards());
        Collections.reverse(game.getSecretObjectives());
        Collections.reverse(game.getAllRelics());
        Collections.reverse(game.getAllExplores());
        Collections.reverse(game.getAgendas());
        Collections.reverse(game.getPublicObjectives2());
        List<String> peekable = game.getPublicObjectives1Peekable();
        String top = peekable.getFirst();
        peekable.set(0, game.getPublicObjectives1().getFirst());
        game.getPublicObjectives1().set(0, top);
        List<String> peekable2 = game.getPublicObjectives2Peekable();
        String top2 = peekable2.getFirst();
        peekable2.set(0, game.getPublicObjectives2().getFirst());
        game.getPublicObjectives2().set(0, top2);
        sol.removeStoredValue("knownCards_ac_xxcha");
        sol.addToStoredList("knownCards_ac_xxcha", "Something Else:0");
        sol.setStoredValue(HiddenWorld.AGENDA_KNOWLEDGE_KEY, "2~30~other");
    }

    // Swaps two cards between hands (or within one), each keeping the slot of the card it replaces.
    private static void swap(Map<String, Integer> first, String a, Map<String, Integer> second, String b) {
        int slotA = first.remove(a);
        int slotB = second.remove(b);
        first.put(b, slotA);
        second.put(a, slotB);
    }

    // A seat's notes whose place is hidden: in its hand, not in its play area, not played face up by rule.
    private static List<String> hiddenNotes(Player player) {
        return player.getPromissoryNotes().keySet().stream()
                .filter(note -> !player.getPromissoryNotesInPlayArea().contains(note))
                .filter(note -> !Mapper.getPromissoryNote(note).isPlayedDirectlyToPlayArea())
                .sorted()
                .toList();
    }

    private static Map<String, Integer> noteCounts(Game game) {
        Map<String, Integer> counts = new HashMap<>();
        game.getRealPlayers()
                .forEach(player -> counts.put(
                        player.getFaction(), player.getPromissoryNotes().size()));
        return counts;
    }

    private static List<String> differingLines(String a, String b) {
        List<String> linesA = a.lines().toList();
        List<String> linesB = b.lines().toList();
        List<String> differing = new ArrayList<>();
        for (int i = 0; i < Math.max(linesA.size(), linesB.size()); i++) {
            String lineA = i < linesA.size() ? linesA.get(i) : "(none)";
            String lineB = i < linesB.size() ? linesB.get(i) : "(none)";
            if (!lineA.equals(lineB)) differing.add("A: " + lineA + "\nB: " + lineB);
        }
        return differing;
    }

    private static Game copy(Game game) {
        return SaveText.read(SaveText.of(game));
    }

    private static Player nekro(Game game) {
        return game.getPlayer(AiTestGame.AI_ID);
    }

    private static List<Integer> sorted(java.util.Collection<Integer> values) {
        List<Integer> list = new ArrayList<>(values);
        Collections.sort(list);
        return list;
    }

    private static List<String> allActionCards(Game game) {
        List<String> cards = new ArrayList<>(game.getActionCards());
        game.getRealPlayers()
                .forEach(player -> cards.addAll(player.getActionCards().keySet()));
        Collections.sort(cards);
        return cards;
    }
}
