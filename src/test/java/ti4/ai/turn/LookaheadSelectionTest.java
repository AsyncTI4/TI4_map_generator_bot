package ti4.ai.turn;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LookaheadSelectionTest {

    private static final double STALL = 1.5;

    // Four moves worth looking at: the top three are played out, and as none of them is the strategy card, the best
    // strategy card is added, even though it is ranked lower.
    @Test
    void looksAheadOnTheTopThreeAndTheStrategyCard() {
        List<TurnOption> ranked = ranked(
                option(TurnKind.TACTICAL, "attack", 9, 2.4),
                option(TurnKind.COMPONENT, "relic", 6, 0),
                option(TurnKind.TACTICAL, "expand", 6, 2.4),
                option(TurnKind.COMPONENT, "card", 4, 1),
                option(TurnKind.STRATEGIC, "Trade", 2.5, 0));

        LookaheadSelection selection = LookaheadSelection.of(ranked, STALL);

        assertThat(selection.verdict()).isEqualTo(LookaheadSelection.Verdict.LOOK_AHEAD);
        assertThat(selection.candidates())
                .extracting(TurnOption::name)
                .containsExactly("attack", "relic", "expand", "Trade");
    }

    // A strategy card already in the top three is not added twice.
    @Test
    void addsNoSecondStrategyCard() {
        List<TurnOption> ranked = ranked(
                option(TurnKind.STRATEGIC, "Leadership", 8, 0),
                option(TurnKind.TACTICAL, "expand", 7, 2.4),
                option(TurnKind.STRATEGIC, "Trade", 5, 0));

        assertThat(LookaheadSelection.of(ranked, STALL).candidates())
                .extracting(TurnOption::name)
                .containsExactly("Leadership", "Trade", "expand");
    }

    // The ranking holds the seat's only strategy card back (Imperial kept for Overrule, say); the lookahead still plays
    // it out next to the top three, to test the hold.
    @Test
    void addsAHeldBackStrategyCardWhenTheRankingHasNone() {
        List<TurnOption> ranked = ranked(
                option(TurnKind.TACTICAL, "attack", 9, 2.4),
                option(TurnKind.COMPONENT, "relic", 6, 0),
                option(TurnKind.TACTICAL, "expand", 6, 2.4));
        TurnOption imperial = option(TurnKind.STRATEGIC, "Imperial", 9, 0);

        assertThat(LookaheadSelection.of(ranked, List.of(imperial), STALL).candidates())
                .extracting(TurnOption::name)
                .containsExactly("attack", "relic", "expand", "Imperial");
    }

    // Only one move is worth more than the minimum: it is taken without a lookahead.
    @Test
    void takesTheOnlyStrongMoveWithoutLookingAhead() {
        List<TurnOption> ranked =
                ranked(option(TurnKind.TACTICAL, "expand", 7, 2.4), option(TurnKind.COMPONENT, "card", 1.5, 1));

        LookaheadSelection selection = LookaheadSelection.of(ranked, STALL);

        assertThat(selection.verdict()).isEqualTo(LookaheadSelection.Verdict.TAKE_ONLY_STRONG);
        assertThat(selection.candidates()).extracting(TurnOption::name).containsExactly("expand");
    }

    // Only weak moves: no lookahead; the ranking's own choice stands (here a weak move that still beats ending the
    // turn while others act), and with nothing clearing the bar the seat ends its turn.
    @Test
    void weakMovesAreNotLookedAt() {
        List<TurnOption> weak = ranked(option(TurnKind.TACTICAL, "position", 3, 2.4));

        assertThat(LookaheadSelection.of(weak, STALL).verdict()).isEqualTo(LookaheadSelection.Verdict.NOTHING_STRONG);
        assertThat(LookaheadSelection.of(weak, STALL).candidates()).hasSize(1);
        assertThat(LookaheadSelection.of(weak, 0).candidates()).hasSize(1);
        assertThat(LookaheadSelection.of(ranked(option(TurnKind.TACTICAL, "position", 1, 2.4)), 0)
                        .candidates())
                .isEmpty();
    }

    // A forced move (one that wins the game) is taken at once.
    @Test
    void takesAForcedMoveAtOnce() {
        TurnOption win = new TurnOption(TurnKind.COMPONENT, "win", 8, 2, true, (context, prompts) -> Optional.empty());
        List<TurnOption> ranked = ranked(option(TurnKind.TACTICAL, "attack", 12, 2.4), win);

        LookaheadSelection selection = LookaheadSelection.of(ranked, STALL);

        assertThat(selection.verdict()).isEqualTo(LookaheadSelection.Verdict.TAKE_FORCED);
        assertThat(selection.candidates()).containsExactly(win);
    }

    private static List<TurnOption> ranked(TurnOption... options) {
        List<TurnOption> list = new ArrayList<>(List.of(options));
        list.sort(TurnOption.BEST_FIRST);
        return list;
    }

    private static TurnOption option(TurnKind kind, String name, double gain, double spend) {
        return new TurnOption(kind, name, gain, spend, false, (context, prompts) -> Optional.empty());
    }
}
