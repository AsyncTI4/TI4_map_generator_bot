package ti4.ai.component;

import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.game.Player;

@UtilityClass
public class KitLeaders {

    public static boolean on(Player seat) {
        return AiExperiments.enabled(seat, Experiment.KIT_LEADERS);
    }

    public static List<ButtonChoice> whenOn(List<ButtonChoice> choices) {
        return choices.stream().map(KitLeaders::whenOn).toList();
    }

    public static ButtonChoice whenOn(ButtonChoice choice) {
        return choice.when(context -> on(context.seat()));
    }

    public static ComponentAbility whenOn(ComponentAbility ability) {
        return new ComponentAbility(
                ability.name(),
                ability.menuButton(),
                ability.ready().and(context -> on(context.seat())),
                ability.value());
    }
}
