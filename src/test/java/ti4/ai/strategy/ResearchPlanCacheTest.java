package ti4.ai.strategy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class ResearchPlanCacheTest {

    @AfterEach
    void forget() {
        ResearchPlan.forgetAll();
    }

    private static ResearchPlan plan(String faction) {
        return new ResearchPlan("cachetest", faction, 1, "none", List.of(), List.of(), Map.of());
    }

    // Seed 20261212 replay (2026-12-07): two self-play threads each built a plan whose build asked for
    // further plans, all inside the cache's compute lock, and they deadlocked on each other's map nodes.
    // A build in progress must hold no lock another thread's lookup waits on.
    @Test
    void aBuildInProgressDoesNotBlockAnotherThreadsLookup() throws Exception {
        CountDownLatch otherThreadDone = new CountDownLatch(1);
        CompletableFuture<ResearchPlan> outer = CompletableFuture.supplyAsync(() -> ResearchPlan.remembered("a", () -> {
            CompletableFuture.runAsync(() -> {
                ResearchPlan.remembered("a", () -> plan("other"));
                otherThreadDone.countDown();
            });
            try {
                assertThat(otherThreadDone.await(5, TimeUnit.SECONDS)).isTrue();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
            return plan("outer");
        }));

        ResearchPlan result = outer.get(10, TimeUnit.SECONDS);

        assertThat(result.faction()).isEqualTo("other");
    }

    @Test
    void aPlanIsBuiltOnceAndThenRemembered() {
        ResearchPlan first = ResearchPlan.remembered("b", () -> plan("first"));
        ResearchPlan second = ResearchPlan.remembered("b", () -> plan("second"));

        assertThat(second).isSameAs(first);
    }

    @Test
    void aBuildMayAskForAnotherPlan() {
        ResearchPlan outer = ResearchPlan.remembered("c", () -> {
            ResearchPlan.remembered("d", () -> plan("inner"));
            return plan("outer");
        });

        assertThat(outer.faction()).isEqualTo("outer");
        assertThat(ResearchPlan.remembered("d", () -> plan("rebuilt")).faction())
                .isEqualTo("inner");
    }
}
