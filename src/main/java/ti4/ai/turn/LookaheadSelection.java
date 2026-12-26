package ti4.ai.turn;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record LookaheadSelection(Verdict verdict, List<TurnOption> candidates) {

    public static final double MIN_VALUE = 2.0;
    public static final int TOP = 3;

    public enum Verdict {
        LOOK_AHEAD,
        TAKE_FORCED,
        TAKE_ONLY_STRONG,
        NOTHING_STRONG
    }

    public static LookaheadSelection of(List<TurnOption> ranked, double stall) {
        return of(ranked, List.of(), stall);
    }

    public static LookaheadSelection of(List<TurnOption> ranked, List<TurnOption> heldBackStrategic, double stall) {
        if (!ranked.isEmpty() && ranked.getFirst().must()) {
            return new LookaheadSelection(Verdict.TAKE_FORCED, List.of(ranked.getFirst()));
        }
        List<TurnOption> strong =
                ranked.stream().filter(LookaheadSelection::strong).toList();
        if (strong.isEmpty()) {
            Optional<TurnOption> chosen = ranked.stream()
                    .filter(option -> TurnActionChooser.clearsTheBar(option, stall))
                    .findFirst();
            return new LookaheadSelection(
                    Verdict.NOTHING_STRONG, chosen.map(List::of).orElse(List.of()));
        }
        if (strong.size() == 1) return new LookaheadSelection(Verdict.TAKE_ONLY_STRONG, strong);
        List<TurnOption> candidates = new ArrayList<>(strong.subList(0, Math.min(TOP, strong.size())));
        if (candidates.stream().noneMatch(LookaheadSelection::strategic)) {
            ranked.stream()
                    .filter(LookaheadSelection::strategic)
                    .findFirst()
                    .or(() -> heldBackStrategic.stream().findFirst())
                    .ifPresent(candidates::add);
        }
        return new LookaheadSelection(Verdict.LOOK_AHEAD, List.copyOf(candidates));
    }

    static boolean strong(TurnOption option) {
        return option.key() >= MIN_VALUE;
    }

    private static boolean strategic(TurnOption option) {
        return option.kind() == TurnKind.STRATEGIC;
    }

    public String describe() {
        return verdict.name().toLowerCase().replace('_', ' ') + ": "
                + (candidates.isEmpty()
                        ? "end the turn"
                        : String.join(
                                "; ",
                                candidates.stream().map(TurnOption::describe).toList()));
    }
}
