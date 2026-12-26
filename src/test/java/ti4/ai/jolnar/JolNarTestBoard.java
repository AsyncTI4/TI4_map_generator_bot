package ti4.ai.jolnar;

import java.util.Set;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.perception.AiPrompt;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;

// A Jol-Nar AI seat (purple) at the test game's home position with its home system (tile 12: Jol 1/2, Nar 2/3) and
// a space dock on Jol. The Nekro and Sol seats have no units, so no system is in reach of an enemy fleet unless a
// test places one.
final class JolNarTestBoard {

    static final String JOL = "jol";
    static final String NAR = "nar";

    final AiTestGame test = new AiTestGame();
    final Player jolnar;
    final Tile home;

    JolNarTestBoard() {
        test.game.setVp(10);
        jolnar = test.addSeat(AiTestGame.SECOND_AI_ID, "jolnar", "purple");
        home = test.place("12", AiTestGame.HOME);
        jolnar.addPlanet(JOL);
        jolnar.addPlanet(NAR);
        test.units(home, JOL, jolnar, UnitType.Spacedock, 1);
        test.isActive(jolnar, "action");
    }

    void infantry(Tile tile, String planet, int count) {
        test.units(tile, planet, jolnar, UnitType.Infantry, count);
    }

    void unlockHero() {
        jolnar.unsafeGetLeader(RinRules.HERO).setLocked(false);
    }

    AiTurnContext context(long now, AiPrompt... prompts) {
        return test.contextFor(jolnar, Set.of(), now, prompts);
    }
}
