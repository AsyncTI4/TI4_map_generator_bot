package ti4.ai.runtime;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.function.Supplier;
import ti4.ai.AiGameWrites;
import ti4.ai.Hostility;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiMemory;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.DecisionMemo;
import ti4.ai.strategy.SecondaryQueue;
import ti4.ai.tactical.AttackLedger;
import ti4.ai.tactical.FractureMarch;
import ti4.ai.tactical.SlayIntent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameSnapshots;
import ti4.helpers.RandomHelper;

// Decides a seat's turn a second time, as it stood before the played decision, without touching the game played on.
//
// The flip logs (EndgameLog, ScoringWindowsLog) re-decide under the other rule. That second decision must leave no
// trace, or the logged game drifts away from the same slot in the A/B run. So it runs on a copy of the game taken
// before the played decision, with its own AI memory, the seeded random as it stood before, an isolated decision memo,
// AI game
// writes kept off the managed game, and the per-game AI state (strategy follows, slay intents, fracture marches,
// attack pictures, hostility observations) put back to how it was before, then to how the played decision left it. It
// skips
// AiGameState.restore, which also drops the shared SaveMemo answers the played game would reuse.
final class ShadowReplay {

    record Before(
            Game game,
            Map<String, String> memory,
            AiGameState.Snapshot aiState,
            Hostility.Observed observed,
            Random random) {}

    record Outcome(AiDecision decision, Map<String, String> memory) {}

    private ShadowReplay() {}

    static Before before(AiTurnContext context) {
        String name = context.game().getName();
        return new Before(
                GameSnapshots.copy(context.game()),
                context.memory().snapshot(),
                AiGameState.snapshot(name),
                Hostility.observed(name),
                copyOf(RandomHelper.current()));
    }

    static Optional<Outcome> replay(
            AiTurnContext context,
            Before before,
            Function<Supplier<AiDecision>, AiDecision> underTheOtherRule,
            Function<AiTurnContext, AiDecision> brain) {
        String name = context.game().getName();
        Player seat = before.game().getPlayer(context.seat().getUserID());
        if (seat == null) return Optional.empty();
        AiMemory memory = new AiMemory();
        memory.restore(before.memory());
        AiTurnContext copy = new AiTurnContext(
                before.game(),
                seat,
                context.profile(),
                context.prompts(),
                context.pressedKeys(),
                memory,
                context.now());
        AiGameState.Snapshot aiStateAfter = AiGameState.snapshot(name);
        Hostility.Observed observedAfter = Hostility.observed(name);
        Random random = RandomHelper.current();
        boolean seeded = !(random instanceof ThreadLocalRandom);
        restore(name, before.aiState());
        Hostility.restore(name, before.observed());
        if (seeded) RandomHelper.useForThisThread(copyOf(before.random()));
        try (DecisionMemo.Open ignored = DecisionMemo.openIsolated()) {
            AiDecision decision = AiGameWrites.detached(() -> underTheOtherRule.apply(() -> brain.apply(copy)));
            return Optional.of(new Outcome(decision, memory.snapshot()));
        } finally {
            if (seeded) RandomHelper.useForThisThread(random);
            restore(name, aiStateAfter);
            Hostility.restore(name, observedAfter);
        }
    }

    private static void restore(String name, AiGameState.Snapshot state) {
        SecondaryQueue.restore(name, state.openFollows());
        SlayIntent.restore(name, state.slayIntents());
        FractureMarch.restore(name, state.marches());
        AttackLedger.restore(name, state.attackPictures());
    }

    static Random copyOf(Random random) {
        if (random instanceof ThreadLocalRandom) return random;
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
                out.writeObject(random);
            }
            try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
                return (Random) in.readObject();
            }
        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalStateException("cannot copy the seeded random", e);
        }
    }
}
