package ti4.ai.promissory;

import java.util.Set;
import java.util.TreeSet;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import ti4.ai.eval.DecidingSeat;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
public class NotesInHand {

    public static Set<String> of(Player holder) {
        return DecidingSeat.hides(holder) ? supposed(holder) : held(holder);
    }

    public static boolean contains(Player holder, String alias) {
        if (DecidingSeat.hides(holder)) {
            return holder.ownsPromissoryNote(alias) && supposed(holder).contains(alias);
        }
        return holder.getPromissoryNotes().containsKey(alias)
                && !holder.getPromissoryNotesInPlayArea().contains(alias);
    }

    private static Set<String> held(Player holder) {
        Set<String> notes = new TreeSet<>(holder.getPromissoryNotes().keySet());
        holder.getPromissoryNotesInPlayArea().forEach(notes::remove);
        return notes;
    }

    private static Set<String> supposed(Player holder) {
        if (publicCount(holder) == 0) return Set.of();
        Game game = holder.getGame();
        Set<String> notes = new TreeSet<>(holder.getPromissoryNotesOwned());
        game.getPlayers()
                .values()
                .forEach(player -> player.getPromissoryNotesInPlayArea().forEach(notes::remove));
        game.getPurgedPN().forEach(notes::remove);
        seenByDecidingSeat(game).forEach(notes::remove);
        return notes;
    }

    private static int publicCount(Player holder) {
        return held(holder).size();
    }

    private static Set<String> seenByDecidingSeat(Game game) {
        @Nullable String userId = DecidingSeat.currentUserId();
        @Nullable Player viewer = userId == null ? null : game.getPlayer(userId);
        return viewer == null || DecidingSeat.hides(viewer) ? Set.of() : held(viewer);
    }
}
