package ti4.ai.promissory;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.eval.DecidingSeat;
import ti4.ai.eval.ImaginedTurn;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

// A deciding seat sees its own notes, every play area and how many notes each player holds, never which ones.
class NotesInHandTest extends BaseTi4Test {

    private static final Path AI_SOURCES = Path.of("src", "main", "java", "ti4", "ai");

    // Reads of a hand that is not named "seat" (the deciding seat's own). Each one was checked by hand:
    // - NotesInHand is the rule itself; ImaginedTurn callers go through it.
    // - PlayerAssets counts notes, and the count is public.
    // - HumanAiDealRunner and PromisePayment check or carry out a deal both sides already agreed on.
    // - CombatNoteSale checks a note its seller openly offered.
    // - NoteGiving, Extortion (its own received tribute) and MilitarySupport read the acting seat's own hand.
    // - OracleRules only asks whether a hand is empty, which the public count tells.
    // - NotesForTrade looks up the name of a note the sender put into an offer, which the offer shows.
    private static final Set<String> CHECKED = Set.of(
            "HumanAiDealRunner:sender",
            "OracleRules:player",
            "PlayerAssets:player",
            "PromisePayment:payer",
            "CombatNoteSale:seller",
            "NoteGiving:giver",
            "NotesInHand:holder",
            "NotesForTrade:sender",
            "Extortion:extorter",
            "MilitarySupport:player");

    private AiTestGame test;
    private Player nekro;
    private Player sol;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        nekro = test.nekro;
        sol = test.sol;
        for (String note : List.of("blue_ta", "blue_cf", "blue_sftt")) sol.addOwnedPromissoryNoteByID(note);
        sol.setPromissoryNote("blue_ta", 11);
        sol.setPromissoryNote("blue_cf", 12);
        sol.setPromissoryNote("blue_sftt", 13);
    }

    private Set<String> solSeenByNekro() {
        return DecidingSeat.of(nekro, () -> NotesInHand.of(sol));
    }

    @Test
    void aSeatSeesItsOwnHandAsItIs() {
        sol.removePromissoryNote("blue_ta");
        sol.setPromissoryNote("red_ta", 21);

        assertThat(DecidingSeat.of(sol, () -> NotesInHand.of(sol)))
                .containsExactlyInAnyOrder("blue_cf", "blue_sftt", "red_ta");
    }

    // Two hands of the same size look the same from across the table, whatever is in them.
    @Test
    void anotherHandLooksTheSameWhateverItHolds() {
        Set<String> before = solSeenByNekro();
        sol.removePromissoryNote("blue_ta");
        sol.setPromissoryNote("red_ta", 21);

        assertThat(solSeenByNekro()).isEqualTo(before).containsExactlyInAnyOrder("blue_cf", "blue_sftt", "blue_ta");
        assertThat(DecidingSeat.of(nekro, () -> NotesInHand.contains(sol, "blue_ta")))
                .isTrue();
        assertThat(DecidingSeat.of(nekro, () -> NotesInHand.contains(sol, "red_ta")))
                .isFalse();
    }

    @Test
    void aNoteInAnyPlayAreaIsKnownToHaveLeft() {
        sol.removePromissoryNote("blue_sftt");
        nekro.setPromissoryNote("blue_sftt", 13);
        nekro.addPromissoryNoteToPlayArea("blue_sftt");

        assertThat(solSeenByNekro()).containsExactlyInAnyOrder("blue_cf", "blue_ta");
    }

    @Test
    void aNoteInTheDecidingSeatsHandIsKnownToHaveLeft() {
        sol.removePromissoryNote("blue_ta");
        nekro.setPromissoryNote("blue_ta", 11);

        assertThat(solSeenByNekro()).containsExactlyInAnyOrder("blue_cf", "blue_sftt");
    }

    @Test
    void anEmptyHandIsPublic() {
        sol.clearPromissoryNotes();

        assertThat(solSeenByNekro()).isEmpty();
    }

    // While Nekro imagines Sol's turn Sol is the deciding seat, but its real hand must stay hidden.
    @Test
    void anImaginedTurnDoesNotOpenTheHand() {
        sol.removePromissoryNote("blue_ta");
        sol.setPromissoryNote("red_ta", 21);

        Set<String> imagined = ImaginedTurn.of(sol, () -> DecidingSeat.of(sol, () -> NotesInHand.of(sol)));

        assertThat(imagined).contains("blue_ta").doesNotContain("red_ta");
    }

    // A new read of somebody else's hand must go through NotesInHand, or be checked and added to CHECKED.
    @Test
    void noOtherCodeReadsAnotherPlayersHand() throws IOException {
        Pattern read = Pattern.compile("(\\w+(?:\\(\\))?)\\s*\\.getPromissoryNotes\\(\\)");
        Set<String> found = new TreeSet<>();
        try (Stream<Path> files = Files.walk(AI_SOURCES)) {
            for (Path file :
                    files.filter(path -> path.toString().endsWith(".java")).toList()) {
                Matcher matcher = read.matcher(Files.readString(file));
                String name = file.getFileName().toString().replace(".java", "");
                while (matcher.find()) {
                    String holder = matcher.group(1);
                    if (!"seat".equals(holder) && !"seat()".equals(holder)) found.add(name + ":" + holder);
                }
            }
        }

        assertThat(found).isEqualTo(new TreeSet<>(CHECKED));
    }
}
