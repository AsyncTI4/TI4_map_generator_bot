package ti4.ai.bastion;

import java.util.ArrayList;
import java.util.List;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.FactionKit;
import ti4.ai.component.KitLeaders;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;

public final class BastionKit implements FactionKit {

    @Override
    public List<ButtonChoice> choices() {
        List<ButtonChoice> choices = new ArrayList<>(KitLeaders.whenOn(LyraKeen.choices()));
        choices.addAll(KitLeaders.whenOn(DameBriar.choices()));
        choices.addAll(PhoenixStandard.choices());
        choices.addAll(List.of(
                ButtonChoice.of("resolve Liberate", "liberate_").when(Common.ability("liberate")),
                ButtonChoice.of("galvanize the strongest unit", "galvanize_").scoredBy(BastionKit::galvanizeValue)));
        return choices;
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of();
    }

    private static double galvanizeValue(AiTurnContext context, String argument) {
        return Worth.unitType(argument)
                .map(type -> 0.1 + hits(context.seat(), type))
                .orElse(0.05);
    }

    private static double hits(Player seat, UnitType type) {
        return BoardView.model(seat, type)
                .map(model -> (11.0 - model.getCombatHitsOn()) / 10 + 0.1 * model.getCost())
                .orElse(0.0);
    }
}
