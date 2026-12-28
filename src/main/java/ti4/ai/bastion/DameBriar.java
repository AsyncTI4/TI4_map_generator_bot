package ti4.ai.bastion;

import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.CombatLosses;
import ti4.ai.component.Common;
import ti4.game.Player;
import ti4.game.Tile;

@UtilityClass
class DameBriar {

    private static final String AGENT = "bastionagent";

    static List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("answer a lost unit with Dame Briar", "getAgentSelection_bastionagent")
                        .when(Common.leader(AGENT))
                        .scoredBy((context, argument) -> hasUnitToGalvanize(context) ? 1 : 0),
                ButtonChoice.of("galvanize one of its own units", "exhaustAgent_bastionagent_")
                        .when(Common.leader(AGENT))
                        .scoredBy(Common::onSelf));
    }

    static boolean hasUnitToGalvanize(AiTurnContext context) {
        boolean lostOne = !CombatLosses.units(context).isEmpty();
        return lostOne
                && CombatLosses.activeSystem(context)
                        .filter(tile -> ungalvanizedUnitIn(context.seat(), tile))
                        .isPresent();
    }

    private static boolean ungalvanizedUnitIn(Player seat, Tile tile) {
        return tile.getUnitHolders().values().stream()
                .anyMatch(holder -> PhoenixStandard.ungalvanizedUnitOn(seat, holder));
    }
}
