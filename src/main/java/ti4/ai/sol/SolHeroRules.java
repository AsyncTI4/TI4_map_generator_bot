package ti4.ai.sol;

import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.brain.Prompts.Match;
import ti4.ai.perception.AiPrompt;
import ti4.ai.scoring.ObjectiveValue;
import ti4.ai.tactical.FreedPlays;
import ti4.ai.tactical.TacticalRules;
import ti4.ai.turn.ComponentChoice;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
public class SolHeroRules {

    static final String HERO = "solhero";
    static final double MIN_DECISIVE_POINTS = 1.0;
    static final String NAME = "Jace X, 4th Air Legion";
    private static final String HERO_BUTTON = "componentActionRes_leader_" + HERO;
    private static final String COMPONENT_ACTION = "componentAction";
    private static final String TURN_END = "turnEnd";
    private static final String KEY = "solHero|";
    private static final String MENU = "menu";
    private static final String DONE = "done";
    private static final String FIELD = "~";
    private static final long STEP_WAIT_MILLIS = 60_000L;
    private static final long CLOCK_SKEW_MILLIS = 5_000L;

    public static Optional<ComponentChoice> option(AiTurnContext context, List<AiPrompt> thisTurn) {
        if (menu(context, thisTurn).isEmpty()) return Optional.empty();
        return decisivePoints(context)
                .map(points -> new ComponentChoice(
                        NAME,
                        points * ObjectiveValue.VICTORY_POINT_VALUE,
                        ComponentChoice.HERO_KEEP,
                        FreedPlays.gain(context.game(), context.seat()).winsGame(),
                        (turn, prompts) -> open(turn, prompts, "as its best-ranked turn action")));
    }

    public static Optional<AiDecision> insteadOfTacticalAction(AiTurnContext context, List<AiPrompt> thisTurn) {
        if (!worthPlaying(context)) return Optional.empty();
        return open(context, thisTurn, "to reactivate systems its command tokens block");
    }

    public static Optional<AiDecision> beforePassing(AiTurnContext context, List<AiPrompt> thisTurn) {
        if (!worthPlaying(context)) return Optional.empty();
        return open(context, thisTurn, "instead of passing");
    }

    public static Optional<AiDecision> next(AiTurnContext context) {
        Optional<String[]> state = state(context);
        if (state.isEmpty() || !MENU.equals(state.get()[0])) return Optional.empty();
        long since = Long.parseLong(state.get()[1]);
        List<AiPrompt> fresh = Prompts.newestFirst(context.prompts()).stream()
                .filter(prompt -> prompt.createdAtMillis() >= since - CLOCK_SKEW_MILLIS)
                .toList();
        Optional<Match> hero = Prompts.owned(fresh, context.faction(), HERO_BUTTON::equals)
                .filter(match -> !context.alreadyPressed(match.prompt(), match.button()));
        if (hero.isPresent()) {
            remember(context, DONE, context.now());
            return Optional.of(hero.get().press("play Jace X, 4th Air Legion to free its command tokens"));
        }
        if (Prompts.owned(fresh, context.faction(), TURN_END::equals).isPresent()
                || context.now() >= since + STEP_WAIT_MILLIS) {
            remember(context, DONE, context.now());
            return Optional.empty();
        }
        return Optional.of(new AiDecision.Wait(since + STEP_WAIT_MILLIS, "Jace X, 4th Air Legion"));
    }

    static boolean worthPlaying(AiTurnContext context) {
        return decisivePoints(context).isPresent();
    }

    private static Optional<Double> decisivePoints(AiTurnContext context) {
        Game game = context.game();
        Player seat = context.seat();
        if (!seat.hasLeaderUnlocked(HERO) || !canStart(context)) return Optional.empty();
        if (seat.getTacticalCC() < 1) return Optional.empty();
        if (game.getTileMap().values().stream().noneMatch(tile -> tile.hasPlayerCC(seat))) return Optional.empty();
        double points = FreedPlays.gain(game, seat).points();
        return points >= MIN_DECISIVE_POINTS ? Optional.of(points) : Optional.empty();
    }

    private static boolean canStart(AiTurnContext context) {
        return context.isActivePlayer()
                && "action".equalsIgnoreCase(context.game().getPhaseOfGame())
                && !TacticalRules.inProgress(context.game(), context.seat())
                && !TacticalRules.actionTaken(context)
                && state(context).isEmpty();
    }

    private static Optional<Match> menu(AiTurnContext context, List<AiPrompt> thisTurn) {
        return Prompts.owned(thisTurn, context.faction(), COMPONENT_ACTION::equals)
                .filter(match -> !context.alreadyPressed(match.prompt(), match.button()));
    }

    private static Optional<AiDecision> open(AiTurnContext context, List<AiPrompt> thisTurn, String when) {
        Optional<Match> menu = menu(context, thisTurn);
        if (menu.isEmpty()) return Optional.empty();
        remember(context, MENU, context.now());
        return Optional.of(menu.get().press("play its hero " + when));
    }

    private static Optional<String[]> state(AiTurnContext context) {
        return context.memory()
                .get(KEY + context.turnKey())
                .map(value -> StringUtils.splitPreserveAllTokens(value, FIELD))
                .filter(fields -> fields.length == 2 && StringUtils.isNumeric(fields[1]));
    }

    private static void remember(AiTurnContext context, String stage, long since) {
        context.memory().put(KEY + context.turnKey(), stage + FIELD + since);
    }
}
