package ti4.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiGameWrites;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.tactical.FractureMarch;
import ti4.helpers.RandomHelper;
import ti4.testUtils.BaseTi4Test;

class ShadowReplayTest extends BaseTi4Test {

    private static final String KEY = "shadowReplayTest";

    @AfterEach
    void unseed() {
        RandomHelper.unseedThisThread();
    }

    @Test
    void theReplayLeavesTheGameAndItsAiStateAsThePlayedDecisionLeftThem() {
        AiTestGame table = new AiTestGame();
        table.game.newGameSetup();
        AiTurnContext context = table.context();
        String name = table.game.getName();
        RandomHelper.seedThisThread(7);
        List<String> seen = new ArrayList<>();
        Function<AiTurnContext, AiDecision> brain = turn -> {
            seen.add(turn.game().getStoredValue(KEY) + "|"
                    + FractureMarch.snapshot(name).keySet());
            AiGameWrites.persist(turn.game(), "test", game -> game.setStoredValue(KEY, "written"));
            turn.memory().put(KEY, String.valueOf(RandomHelper.current().nextInt(1000)));
            FractureMarch.restore(name, Map.of(turn.seat().getFaction(), new FractureMarch(2, "000")));
            return new AiDecision.Idle();
        };

        ShadowReplay.Before before = ShadowReplay.before(context);
        brain.apply(context);
        Random played = RandomHelper.current();
        int nextDraw = ShadowReplay.copyOf(played).nextInt();
        ShadowReplay.Outcome other =
                ShadowReplay.replay(context, before, Supplier::get, brain).orElseThrow();

        // The replay starts where the played decision started, not where it ended.
        assertThat(seen).containsExactly("|[]", "|[]");
        assertThat(other.memory()).containsKey(KEY);
        assertThat(other.memory().get(KEY)).isEqualTo(context.memory().get(KEY).orElseThrow());
        // Nothing the replay did reaches the game played on.
        assertThat(table.game.getStoredValue(KEY)).isEqualTo("written");
        assertThat(before.game().getStoredValue(KEY)).isEqualTo("written");
        assertThat(FractureMarch.snapshot(name)).containsOnlyKeys(context.seat().getFaction());
        assertThat(RandomHelper.current()).isSameAs(played);
        assertThat(played.nextInt()).isEqualTo(nextDraw);
        FractureMarch.forget(name);
    }

    @Test
    void aDetachedWriteChangesOnlyTheGameItWasGiven() {
        AiTestGame table = new AiTestGame();
        table.game.newGameSetup();
        AiTurnContext context = table.context();
        ShadowReplay.Before before = ShadowReplay.before(context);
        Function<AiTurnContext, AiDecision> brain = turn -> {
            AiGameWrites.persist(turn.game(), "test", game -> game.setStoredValue(KEY, "shadow"));
            return new AiDecision.Idle();
        };

        ShadowReplay.replay(context, before, Supplier::get, brain);

        assertThat(table.game.getStoredValue(KEY)).isEmpty();
        assertThat(before.game().getStoredValue(KEY)).isEqualTo("shadow");
    }
}
