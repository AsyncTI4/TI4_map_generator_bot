package ti4.ai.crimson;

import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.ai.AiSeats;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.game.Player;

@UtilityClass
class RebellionWash {

    private static final int MOST_LOPSIDED = 2;

    static List<ButtonChoice> choices() {
        return List.of(ButtonChoice.of("wash commodities with a Rebellion commander ally", "redCreussWashFull_")
                .scoredBy(RebellionWash::worth)
                .otherwise(ButtonChoice.DELETE));
    }

    private static double worth(AiTurnContext context, String partnerId) {
        Player partner = context.game().getPlayer(partnerId);
        if (!AiSeats.isAiSeat(partner)) return 0;
        int own = context.seat().getCommodities();
        return partner.getCommodities() <= MOST_LOPSIDED * own ? own : 0;
    }
}
