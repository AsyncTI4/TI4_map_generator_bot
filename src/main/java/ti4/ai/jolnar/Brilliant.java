package ti4.ai.jolnar;

import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.game.Player;

@UtilityClass
public class Brilliant {

    static final String ABILITY = "brilliant";

    public static boolean resolvesPrimary(Player seat) {
        return seat.hasAbility(ABILITY) && AiExperiments.auditFixes(seat);
    }
}
