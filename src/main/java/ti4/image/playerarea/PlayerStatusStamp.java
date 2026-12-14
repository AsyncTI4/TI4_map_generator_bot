package ti4.image.playerarea;

import java.awt.Color;
import java.util.function.Function;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.ColorUtil;
import ti4.image.draw.ImageLabels;

enum PlayerStatusStamp {
    ELIMINATED(ImageLabels::eliminated, ColorUtil.EliminatedColor),
    DUMMY(ImageLabels::dummy, ColorUtil.EliminatedColor),
    NPC(ImageLabels::npc, ColorUtil.EliminatedColor),
    PASSED(ImageLabels::passed, ColorUtil.PassedColor),
    ACTIVE(ImageLabels::active, ColorUtil.ActiveColor);

    private final Function<SupportedLanguage, String> label;
    private final Color color;

    PlayerStatusStamp(Function<SupportedLanguage, String> label, Color color) {
        this.label = label;
        this.color = color;
    }

    String label(SupportedLanguage language) {
        return label.apply(language);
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
