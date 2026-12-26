package ti4.ai.component;

import java.util.function.Function;
import java.util.function.Predicate;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.strategy.CardValueScale;
import ti4.ai.turn.ComponentChoice;

public record ComponentAbility(
        String name, String menuButton, Predicate<AiTurnContext> ready, Function<AiTurnContext, Net> value) {

    private static final String LEADER = "componentActionRes_leader_";
    private static final String ABILITY = "componentActionRes_ability_";
    private static final String BREAKTHROUGH = "componentActionRes_exhaustBT_";
    private static final String TECHNOLOGY = "exhaustTech_";

    public record Net(double gain, double spend) {

        public static final Net NONE = new Net(0, 0);

        public static Net free(double gain) {
            return new Net(gain, 0);
        }

        boolean worthwhile() {
            return gain > 0;
        }
    }

    public static ComponentAbility agent(String name, String id, Function<AiTurnContext, Net> value) {
        return new ComponentAbility(name, LEADER + id, context -> context.seat().hasUnexhaustedLeader(id), value);
    }

    public static ComponentAbility hero(String name, String id, Function<AiTurnContext, Double> gain) {
        return new ComponentAbility(
                name,
                LEADER + id,
                context -> context.seat().hasLeaderUnlocked(id),
                context -> new Net(gain.apply(context), ComponentChoice.HERO_KEEP));
    }

    public static ComponentAbility breakthrough(String name, String id, Function<AiTurnContext, Net> value) {
        return new ComponentAbility(
                name, BREAKTHROUGH + id, context -> context.seat().hasReadyBreakthrough(id), value);
    }

    public static ComponentAbility technology(String name, String id, Function<AiTurnContext, Net> value) {
        return new ComponentAbility(
                name, TECHNOLOGY + id, context -> context.seat().hasTechReady(id), value);
    }

    public static ComponentAbility ability(
            String name, String button, Predicate<AiTurnContext> ready, Function<AiTurnContext, Net> value) {
        return new ComponentAbility(name, ABILITY + button, ready, value);
    }

    public static Net forStrategyToken(double gain, double tokenCost) {
        return new Net(gain, Math.max(CardValueScale.HELD_TOKEN, tokenCost));
    }
}
