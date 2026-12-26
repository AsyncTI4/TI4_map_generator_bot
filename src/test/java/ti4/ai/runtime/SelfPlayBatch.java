package ti4.ai.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

// Plays the games of a batch on a few threads. The two games of an A/B pair share their name, and with it their seat
// ids and every draw seeded from the name, so they can't be up at the same time: one thread plays them one after the
// other.
final class SelfPlayBatch {

    interface SlotGame<T> {
        T play(int slot) throws Exception;
    }

    private SelfPlayBatch() {}

    // Results come back in slot order.
    static <T> List<T> play(int firstSlot, int games, int threads, String threadName, SlotGame<T> game)
            throws Exception {
        return play(slotsFrom(firstSlot, games), threads, threadName, game);
    }

    // The slots have to be ascending, so that the two games of a pair are neighbours.
    static <T> List<T> play(List<Integer> slots, int threads, String threadName, SlotGame<T> game) throws Exception {
        List<List<Integer>> turns = turns(slots, SelfPlayGame.AB.isPresent());
        List<T> results = new ArrayList<>();
        if (threads == 1) {
            for (List<Integer> turn : turns) results.addAll(playInOrder(turn, game));
            return results;
        }
        AtomicInteger names = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(
                threads, task -> new Thread(task, threadName + "-" + names.incrementAndGet()));
        try {
            List<Future<List<T>>> futures = new ArrayList<>();
            for (List<Integer> turn : turns) futures.add(pool.submit(() -> playInOrder(turn, game)));
            for (Future<List<T>> future : futures) results.addAll(future.get());
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    // The slots each thread takes in one go: a pair (2k and 2k+1) together, any other game alone.
    static List<List<Integer>> turns(List<Integer> slots, boolean paired) {
        List<List<Integer>> turns = new ArrayList<>();
        int next = 0;
        while (next < slots.size()) {
            int slot = slots.get(next);
            boolean pair = paired && slot % 2 == 0 && next + 1 < slots.size() && slots.get(next + 1) == slot + 1;
            turns.add(pair ? List.of(slot, slot + 1) : List.of(slot));
            next += pair ? 2 : 1;
        }
        return turns;
    }

    static List<Integer> slotsFrom(int firstSlot, int games) {
        return IntStream.range(firstSlot, firstSlot + games).boxed().toList();
    }

    private static <T> List<T> playInOrder(List<Integer> slots, SlotGame<T> game) throws Exception {
        List<T> results = new ArrayList<>();
        for (int slot : slots) results.add(game.play(slot));
        return results;
    }
}
