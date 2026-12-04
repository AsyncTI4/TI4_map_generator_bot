package ti4.image.playerarea;

import java.awt.Color;
import ti4.game.Game;
import ti4.game.Player;
import ti4.image.draw.ColorUtil;

enum PlayerStatusStamp {
    ELIMINATED("ELIMINATED", ColorUtil.EliminatedColor),
    DUMMY("DUMMY", ColorUtil.EliminatedColor),
    NPC("NPC", ColorUtil.EliminatedColor),
    PASSED("PASSED", ColorUtil.PassedColor),
    ACTIVE("ACTIVE", ColorUtil.ActiveColor);

    private final String englishLabel;
    private final Color color;

    PlayerStatusStamp(String englishLabel, Color color) {
        this.englishLabel = englishLabel;
        this.color = color;
    }

    String label() {
        return englishLabel;
    }

    Color color() {
        return color;
    }

    static PlayerStatusStamp of(Game game, Player player) {
        if (player.isEliminated()) return ELIMINATED;
        if (player.isDummy()) return DUMMY;
        if (player.isNpc()) return NPC;
        if (player.isPassed()) return PASSED;
        if (player.getUserID().equals(game.getActivePlayerID()) && "action".equals(game.getPhaseOfGame())) {
            return ACTIVE;
        }
        return null;
    }
}
