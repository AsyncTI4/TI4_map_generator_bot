package ti4.ai.argent;

import java.util.List;
import java.util.function.Predicate;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.FactionKit;

public final class ArgentKit implements FactionKit {

    private static final String AGENT_KEY = "argentAgent";
    private static final int AGENT_UNITS = 2;
    private static final long AGENT_WINDOW_MILLIS = 300_000L;

    @Override
    public List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("place ground forces with Trillossa Aun Mirik", "exhaustAgent_argentagent_")
                        .when(Common.agentHolder("argentagent"))
                        .scoredBy((context, argument) -> 1)
                        .then((context, argument) -> context.memory().put(AGENT_KEY, String.valueOf(context.now()))),
                ButtonChoice.of("reinforce the planet that needs it most", "place_infantry_", "place_mech_")
                        .when(placingWithAgent())
                        .scoredBy((context, argument) -> Common.groundDrop(context, argument))
                        .upTo(AGENT_UNITS));
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of();
    }

    private static Predicate<AiTurnContext> placingWithAgent() {
        return context -> context.memory()
                .get(AGENT_KEY)
                .map(Long::parseLong)
                .filter(since -> context.now() - since < AGENT_WINDOW_MILLIS)
                .isPresent();
    }
}
