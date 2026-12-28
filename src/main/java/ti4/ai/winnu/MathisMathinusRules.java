package ti4.ai.winnu;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.AiExperiments;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.brain.Prompts.Match;
import ti4.ai.brain.StrategyCard;
import ti4.ai.eval.GameHorizon;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.PromptButton;
import ti4.ai.scoring.ObjectiveCatalog;
import ti4.ai.scoring.ObjectivePolicy;
import ti4.ai.scoring.ObjectiveValue;
import ti4.ai.scoring.ScoringReserve;
import ti4.ai.scoring.ScoringStakes;
import ti4.ai.secrets.SecretDrawValue;
import ti4.ai.secrets.SecretDraws;
import ti4.ai.strategy.PrimaryValues;
import ti4.ai.strategy.StrategyCardRules;
import ti4.ai.tactical.TacticalRules;
import ti4.ai.turn.ComponentChoice;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Helper;

@UtilityClass
public class MathisMathinusRules {

    public static final String IMPERIAL_POINT = "score_imperial";
    static final String HERO = "winnuhero";
    static final int DECISIVE_POINTS = 2;
    static final int ONE_ROUND_OF_POINTS = 3;
    static final double WORTH_PLAYING_EARLY = ObjectiveValue.VICTORY_POINT_VALUE;
    static final Set<StrategyCard> OPTIONS =
            EnumSet.of(StrategyCard.IMPERIAL, StrategyCard.TECHNOLOGY, StrategyCard.WARFARE);
    static final String HERO_BUTTON = "componentActionRes_leader_" + HERO;
    static final String PICK_PREFIX = "winnuHero_";
    static final String ALLOW_FOLLOW = "winnuHeroAllowFollow_";
    private static final String COMPONENT_ACTION = "componentAction";
    private static final String DONE_CHOOSING = "deleteButtons";
    private static final String KEY = "mathisMathinus|";
    private static final String CARD_KEY = "mathisMathinusCard|";
    private static final String MENU = "menu";
    private static final String LEADER = "leader";
    private static final String PICKED = "picked";
    private static final String DONE = "done";
    private static final String FIELD = "~";
    private static final long STEP_WAIT_MILLIS = 60_000L;
    private static final long CLOCK_SKEW_MILLIS = 5_000L;
    private static final String NAME = "Mathis Mathinus";

    public static Optional<ComponentChoice> option(AiTurnContext context, List<AiPrompt> thisTurn) {
        if (!canStart(context) || menu(context, thisTurn).isEmpty()) return Optional.empty();
        Game game = context.game();
        Player seat = context.seat();
        Optional<Integer> imperial = imperialInitiative(game);
        if (imperial.isEmpty()) return Optional.empty();
        boolean auditFixes = AiExperiments.auditFixes(seat);
        int points = auditFixes ? imperialPoints(game, seat) : imperialPointsBeforeAudit(game, seat);
        boolean wins = auditFixes ? winsNow(game, seat) : winsBeforeAudit(game, seat, points);
        if (points < 1 && !wins) return Optional.empty();
        String why = scoringNow(points);
        int initiative = imperial.get();
        return Optional.of(new ComponentChoice(
                NAME,
                ScoringStakes.scoreValue(game, seat, points),
                ComponentChoice.HERO_KEEP,
                wins,
                (turn, prompts) -> open(turn, prompts, initiative, why)));
    }

    record Choice(int initiative, StrategyCard card, double value) {}

    public static Optional<AiDecision> insteadOfTacticalAction(AiTurnContext context, List<AiPrompt> thisTurn) {
        if (!canStart(context)) return Optional.empty();
        Game game = context.game();
        boolean auditFixes = AiExperiments.auditFixes(context.seat());
        int points =
                auditFixes ? imperialPoints(game, context.seat()) : imperialPointsBeforeAudit(game, context.seat());
        boolean wins = auditFixes ? winsNow(game, context.seat()) : winsBeforeAudit(game, context.seat(), points);
        if (points < DECISIVE_POINTS && !wins) return Optional.empty();
        return imperialInitiative(game).flatMap(imperial -> open(context, thisTurn, imperial, scoringNow(points)));
    }

    private static String scoringNow(int points) {
        return "to score " + points + " points with Imperial now";
    }

    public static Optional<AiDecision> beforePassing(AiTurnContext context, List<AiPrompt> thisTurn) {
        if (!canStart(context)) return Optional.empty();
        Game game = context.game();
        Player seat = context.seat();
        if (!AiExperiments.auditFixes(seat)) {
            if (imperialPointsBeforeAudit(game, seat) < 1) return Optional.empty();
            return imperialInitiative(game)
                    .flatMap(
                            imperial -> open(context, thisTurn, imperial, "to score with Imperial instead of passing"));
        }
        if (imperialPoints(game, seat) >= 1 || winsNow(game, seat)) {
            return imperialInitiative(game)
                    .flatMap(
                            imperial -> open(context, thisTurn, imperial, "to score with Imperial instead of passing"));
        }
        boolean lastChance = lastChance(game, seat);
        Optional<Choice> best = best(game, seat);
        if (best.isEmpty() || (!lastChance && best.get().value() < WORTH_PLAYING_EARLY)) return Optional.empty();
        String why = "for " + Helper.getSCName(best.get().initiative(), game)
                + (lastChance ? " before the game can end" : " instead of passing");
        return open(context, thisTurn, best.get().initiative(), why);
    }

    public static Optional<AiDecision> next(AiTurnContext context) {
        Optional<String[]> state = state(context);
        if (state.isEmpty()) return Optional.empty();
        long since = Long.parseLong(state.get()[1]);
        List<AiPrompt> fresh = Prompts.newestFirst(context.prompts()).stream()
                .filter(prompt -> prompt.createdAtMillis() >= since - CLOCK_SKEW_MILLIS)
                .toList();
        return switch (state.get()[0]) {
            case MENU -> playHero(context, fresh, since);
            case LEADER -> pickCard(context, fresh, since);
            case PICKED -> chooseNoFollowers(context, fresh);
            default -> Optional.empty();
        };
    }

    static boolean lastChance(Game game, Player seat) {
        return GameHorizon.goal(game) - GameHorizon.leaderPoints(game) <= ONE_ROUND_OF_POINTS
                || game.getRound() >= GameHorizon.lateRound(game)
                || ScoringStakes.contender(game, seat, seat);
    }

    static Optional<Choice> best(Game game, Player seat) {
        return choose(game, values(game, seat));
    }

    static Map<Integer, Double> values(Game game, Player seat) {
        List<Integer> options = game.getSCList().stream()
                .filter(initiative -> initiative > 0 && OPTIONS.contains(StrategyCard.of(game, initiative)))
                .toList();
        List<Integer> others = options.stream()
                .filter(initiative -> StrategyCard.of(game, initiative) != StrategyCard.IMPERIAL)
                .toList();
        Map<Integer, Double> values = new LinkedHashMap<>(PrimaryValues.now(game, seat, others));
        options.stream()
                .filter(initiative -> StrategyCard.of(game, initiative) == StrategyCard.IMPERIAL)
                .forEach(initiative -> values.put(initiative, imperialNow(game, seat)));
        return values;
    }

    static double imperialNow(Game game, Player seat) {
        double points = imperialPoints(game, seat) * ObjectiveValue.VICTORY_POINT_VALUE;
        boolean drawsSecret = !seat.controlsMecatol(true) && SecretDraws.worthDrawing(game, seat);
        return drawsSecret ? points + SecretDrawValue.of(game, seat) : points;
    }

    static Optional<Choice> choose(Game game, Map<Integer, Double> values) {
        return values.entrySet().stream()
                .map(entry -> new Choice(entry.getKey(), StrategyCard.of(game, entry.getKey()), entry.getValue()))
                .max(Comparator.comparingDouble(Choice::value)
                        .thenComparing(choice -> choice.card() == StrategyCard.IMPERIAL));
    }

    private static Optional<AiDecision> playHero(AiTurnContext context, List<AiPrompt> fresh, long since) {
        Optional<Match> hero = Prompts.owned(fresh, context.faction(), HERO_BUTTON::equals)
                .filter(match -> !context.alreadyPressed(match.prompt(), match.button()));
        if (hero.isPresent()) {
            remember(context, LEADER, context.now());
            String card = chosenCard(context)
                    .map(initiative -> Helper.getSCName(initiative, context.game()))
                    .orElse("Imperial");
            return Optional.of(hero.get().press("play Mathis Mathinus for the primary of " + card));
        }
        return waitOrGiveUp(context, since);
    }

    private static Optional<AiDecision> pickCard(AiTurnContext context, List<AiPrompt> fresh, long since) {
        Optional<Integer> chosen = chosenCard(context).or(() -> imperialInitiative(context.game()));
        Optional<Match> pick = chosen.flatMap(initiative -> Prompts.unowned(fresh, (PICK_PREFIX + initiative)::equals)
                .filter(match -> !context.alreadyPressed(match.prompt(), match.button())));
        if (pick.isPresent()) {
            remember(context, PICKED, context.now());
            StrategyCardRules.beginOverruledPrimary(context, chosen.get());
            String card = Helper.getSCName(chosen.get(), context.game());
            return Optional.of(pick.get().press("perform the primary of " + card + " with Mathis Mathinus"));
        }
        return waitOrGiveUp(context, since);
    }

    private static Optional<AiDecision> chooseNoFollowers(AiTurnContext context, List<AiPrompt> fresh) {
        for (AiPrompt prompt : fresh) {
            boolean permissions = prompt.enabledButtons().stream()
                    .anyMatch(button -> button.isOwnedBy(context.faction())
                            && button.handlerId().startsWith(ALLOW_FOLLOW));
            if (!permissions) continue;
            Optional<PromptButton> done =
                    prompt.enabledHandler(DONE_CHOOSING).filter(button -> !context.alreadyPressed(prompt, button));
            if (done.isEmpty()) continue;
            remember(context, DONE, context.now());
            return Optional.of(AiDecision.press(
                    prompt, done.get(), "let no other player perform the secondary of the hero's card"));
        }
        return Optional.empty();
    }

    private static Optional<AiDecision> waitOrGiveUp(AiTurnContext context, long since) {
        if (context.now() >= since + STEP_WAIT_MILLIS) {
            remember(context, DONE, context.now());
            return Optional.empty();
        }
        return Optional.of(new AiDecision.Wait(since + STEP_WAIT_MILLIS, "Mathis Mathinus"));
    }

    static int imperialPoints(Game game, Player seat) {
        List<Integer> publics = scorablePoints(game, seat);
        int chances = ScoringReserve.scoringChances(game, seat);
        return mecatolPoints(seat) + sum(publics, chances + 1) - sum(publics, chances);
    }

    static int imperialPointsBeforeAudit(Game game, Player seat) {
        int scorable = ObjectivePolicy.scorablePublics(game, seat).size();
        int extraPublic = scorable > ScoringReserve.scoringChances(game, seat) ? 1 : 0;
        return mecatolPoints(seat) + extraPublic;
    }

    private static boolean winsBeforeAudit(Game game, Player seat, int points) {
        return points > 0 && game.getVp() > 0 && seat.getTotalVictoryPoints() + points >= game.getVp();
    }

    private static boolean winsNow(Game game, Player seat) {
        int immediate = mecatolPoints(seat) + sum(scorablePoints(game, seat), 1);
        return immediate > 0 && game.getVp() > 0 && seat.getTotalVictoryPoints() + immediate >= game.getVp();
    }

    private static int mecatolPoints(Player seat) {
        return seat.controlsMecatol(true) ? 1 : 0;
    }

    private static List<Integer> scorablePoints(Game game, Player seat) {
        List<String> scorable = ObjectivePolicy.scorablePublics(game, seat);
        List<Integer> points = new ArrayList<>(scorable.stream()
                .filter(id -> !ObjectiveCatalog.isSpend(id))
                .map(ObjectivePolicy::victoryPoints)
                .toList());
        scorable.stream()
                .filter(ObjectiveCatalog::isSpend)
                .map(ObjectivePolicy::victoryPoints)
                .max(Comparator.naturalOrder())
                .ifPresent(points::add);
        points.sort(Comparator.reverseOrder());
        return points;
    }

    private static int sum(List<Integer> descending, int count) {
        return descending.stream().limit(count).mapToInt(Integer::intValue).sum();
    }

    static Optional<Integer> imperialInitiative(Game game) {
        return game.getSCList().stream()
                .filter(initiative -> initiative > 0 && StrategyCard.of(game, initiative) == StrategyCard.IMPERIAL)
                .findFirst();
    }

    private static boolean canStart(AiTurnContext context) {
        Game game = context.game();
        return context.seat().hasLeaderUnlocked(HERO)
                && context.isActivePlayer()
                && "action".equalsIgnoreCase(game.getPhaseOfGame())
                && !TacticalRules.inProgress(game, context.seat())
                && !TacticalRules.actionTaken(context)
                && state(context).isEmpty();
    }

    private static Optional<Match> menu(AiTurnContext context, List<AiPrompt> thisTurn) {
        return Prompts.owned(thisTurn, context.faction(), COMPONENT_ACTION::equals)
                .filter(match -> !context.alreadyPressed(match.prompt(), match.button()));
    }

    private static Optional<AiDecision> open(
            AiTurnContext context, List<AiPrompt> thisTurn, int initiative, String why) {
        Optional<Match> menu = menu(context, thisTurn);
        if (menu.isEmpty()) return Optional.empty();
        remember(context, MENU, context.now());
        context.memory().put(CARD_KEY + context.turnKey(), String.valueOf(initiative));
        return Optional.of(menu.get().press("play Mathis Mathinus " + why));
    }

    private static Optional<Integer> chosenCard(AiTurnContext context) {
        return context.memory()
                .get(CARD_KEY + context.turnKey())
                .filter(StringUtils::isNumeric)
                .map(Integer::parseInt);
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
