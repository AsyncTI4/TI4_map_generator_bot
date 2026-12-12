package ti4.ai.runtime;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.perception.PromptButton;
import ti4.ai.tactical.Stall;
import ti4.ai.turn.LookaheadSelection;
import ti4.ai.turn.TurnActionRanker;
import ti4.ai.turn.TurnKind;
import ti4.ai.turn.TurnOption;
import ti4.discord.interactions.routing.ComponentIdEnvelope;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.PromissoryNoteHelper;
import ti4.helpers.RandomHelper;
import ti4.model.Mapper;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.testUtils.discord.FakeChannel;
import ti4.testUtils.discord.FakeMessage;

// A determinized playout from one decision of one seat to the end of the current round's status-phase scoring. From a
// snapshot taken at the start of the deciding seat's action-phase turn, each sample:
//
// 1. restores the snapshot and draws a hidden world for the deciding seat (HiddenWorld): other seats' hidden cards,
//    notes, decks and unrevealed objectives are dealt again, other seats' AIs forget what they remembered from their
//    real hands, and their cards-info threads are cleared and posted again from the new hands;
// 2. lets the deciding seat's turn run until it picks its turn action (a tactical, component or strategic action, or a
//    pass, pressed on the start-of-turn prompt), and applies the option under test to that choice; follows,
//    announcements and waits before it go through unchanged;
// 3. plays every seat on with the current AI, refusing every objective reveal, until every seat has scored or declined
//    in this round's status phase.
//
// The same world seeds serve every option, so options are compared on the same hidden worlds and dice streams (common
// random numbers). A sample ends OK (horizon reached), TERMINAL (the game ended first), LEAK (the playout went past the
// horizon: the next objective was revealed, or a later step or round began; always a bug), or DROPPED (ineligible
// world, the option could not be applied, a stall, a loop or a limit).
final class StatusHorizonProbe {

    static final long PLAYOUT_SEED_MIX = 0x5DEECE66DL;
    private static final long VIRTUAL_DAY = 24 * 60 * 60 * 1000L;
    private static final String PASS_FOR_ROUND = "passForRound";
    private static final String PASSING_ABILITIES = "passingAbilities";
    private static final String TACTICAL_ACTION = "tacticalAction";
    // Decisions another seat still owes. Every other enabled button in an old cards-info post is a standing menu (the
    // "various things" post sent at each turn start), a reminder, or a leftover the AI never presses (pre-declines,
    // queue
    // offers, rescind-offer posts, info refreshes); deleting it costs the playout nothing, and deleting never reveals a
    // hidden card. Hand-limit discards only count while the seat is actually over its limit.
    private static final List<String> OWED_DECISION_PREFIXES = List.of(
            "acceptOffer_", "rejectOffer_", "increase_", "decrease_", "resetCCs", "spyStep", "autoProveEndurance_");
    // A trade panel only counts while the seat's AI is still building that offer. Its transaction items are no guide:
    // the engine keeps them after the offer is sent, and after it is rejected, until the next panel is opened.
    private static final List<String> TRADE_BUILDER_PREFIXES =
            List.of("newTransact_", "transactWith_", "sendOffer_", "resetOffer_");
    private static final String ACCEPT_OFFER = "acceptOffer_";
    private static final String BLACK_MARKET_OFFER = "_BMD_";
    private static final String ACTION_CARD_DISCARD = "ac_discard_from_hand_";
    private static final String SECRET_DISCARD = "discardSecret_";

    enum Ending {
        OK,
        TERMINAL,
        LEAK,
        DROPPED
    }

    // What the option does with the deciding seat's turn action. It returns the decision to make instead, or empty
    // when it cannot apply here. done says whether the option is complete once that decision is made; a pass through
    // the passing-abilities menu needs a second press. A steering option is applied again to every later decision of
    // the seat in the same turn, and replaces it whenever it has something to do, so a component or strategic action
    // the seat's own rules would not have chosen is carried through.
    interface Option {
        String name();

        Optional<AiDecision> apply(AiTurnContext context, AiDecision.Press turnAction);

        boolean done(AiDecision applied);

        default boolean steers() {
            return false;
        }

        default String kind() {
            return "policy";
        }
    }

    // An option that runs one of the AI's own turn rules (a component-action rule, an action card play, a strategy
    // card play) as the seat's turn action, and keeps running it for the rest of the turn.
    static Option steered(String kind, String name, Function<AiTurnContext, Optional<AiDecision>> rule) {
        return new Option() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public Optional<AiDecision> apply(AiTurnContext context, AiDecision.Press turnAction) {
                return rule.apply(context);
            }

            @Override
            public boolean done(AiDecision applied) {
                return true;
            }

            @Override
            public boolean steers() {
                return true;
            }

            @Override
            public String kind() {
                return kind;
            }
        };
    }

    static final Option POLICY = keep("policy");
    static final Option POLICY_AGAIN = keep("policy again");

    private static Option keep(String name) {
        return new Option() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public Optional<AiDecision> apply(AiTurnContext context, AiDecision.Press turnAction) {
                return Optional.of(turnAction);
            }

            @Override
            public boolean done(AiDecision applied) {
                return true;
            }
        };
    }

    record Sample(
            String option,
            long worldSeed,
            Ending ending,
            String detail,
            List<String> rootLine,
            Map<String, Integer> gains,
            BoardScore board,
            long cpuMillis,
            int ticks) {

        int gainOf(String faction) {
            return gains.getOrDefault(faction, 0);
        }

        // The deciding seat's gain minus the best gain among the other seats.
        int marginOf(String faction) {
            int best = gains.entrySet().stream()
                    .filter(entry -> !entry.getKey().equals(faction))
                    .mapToInt(Map.Entry::getValue)
                    .max()
                    .orElse(0);
            return gainOf(faction) - best;
        }

        boolean scored() {
            return ending == Ending.OK || ending == Ending.TERMINAL;
        }

        // Two plays of the same option in the same world must agree on all of this.
        String fingerprint() {
            return ending + "|" + detail + "|" + rootLine + "|" + gains + "|" + board + "|" + ticks;
        }
    }

    private static final int ROOT_LINE_PRESSES = 2;

    private final SelfPlayEnvironment env;
    private final SelfPlayGame selfPlay;
    private final SelfPlayGame.Snapshot root;
    final String decider;
    final int round;
    private final Map<String, Integer> pointsAtRoot;
    private final long objectivesAtRoot;
    // The AI's ranked turn options and which of them the lookahead plays out, read at its own turn action in the
    // first POLICY sample on the memory from before that decision.
    List<TurnOption> ranked = List.of();
    List<TurnOption> heldBack = List.of();
    LookaheadSelection selection;

    StatusHorizonProbe(SelfPlayEnvironment env, SelfPlayGame selfPlay, String decider) {
        this.env = env;
        this.selfPlay = selfPlay;
        this.decider = decider;
        Game game = game();
        this.round = game.getRound();
        this.pointsAtRoot = points(game);
        this.objectivesAtRoot = stageObjectivesRevealed(game);
        this.root = selfPlay.snapshot();
    }

    // The start of a seat's action-phase turn in the given round, with at most maxUnpassed seats still in the round,
    // on a board HiddenWorld can determinize. Holds state: true only on the first check of a new active seat's turn.
    static Predicate<Game> turnStart(int round, int maxUnpassed) {
        String[] lastTurn = {""};
        String[] lastPhase = {""};
        return game -> {
            if (game.getRound() != round) return false;
            String phase = game.getPhaseOfGame() + " active=" + game.getActivePlayerID();
            if (!phase.equals(lastPhase[0])) {
                lastPhase[0] = phase;
                System.out.println("HORIZON round " + round + " phase " + phase);
            }
            if (!"action".equalsIgnoreCase(game.getPhaseOfGame())) return false;
            Player active = game.getActivePlayer();
            if (active == null || active.isPassed()) return false;
            String turn = active.getUserID() + "@" + game.getLastActivePlayerChange();
            if (turn.equals(lastTurn[0])) return false;
            lastTurn[0] = turn;
            long unpassed = game.getRealPlayers().stream()
                    .filter(player -> !player.isPassed())
                    .count();
            // Every turn start the probe looks at and turns down is printed, so a run that never branches says why.
            if (unpassed > maxUnpassed) {
                System.out.println("HORIZON skip " + active.getFaction() + "'s turn: " + unpassed + " seats still in");
                return false;
            }
            Optional<String> refused = HiddenWorld.ineligible(game, active);
            refused.ifPresent(
                    reason -> System.out.println("HORIZON skip " + active.getFaction() + "'s turn: " + reason));
            return refused.isEmpty();
        };
    }

    // Why no world can be drawn at this branch (a pending prompt in another seat's cards-info thread, say), or empty.
    // The check depends only on the branch, so the caller moves on to another branch point when it fails.
    Optional<String> branchRefusal() {
        selfPlay.restore(root);
        Optional<String> refused = drawWorld(0L);
        selfPlay.restore(root);
        return refused;
    }

    private enum Stage {
        WAITING,
        FOLLOW_UP,
        DONE
    }

    Sample sample(Option option, long worldSeed) {
        selfPlay.restore(root);
        env.decisionOverride = null;
        long cpuStart = cpuNanos();
        Optional<String> refused = drawWorld(worldSeed);
        if (refused.isPresent()) return dropped(option, worldSeed, refused.get(), List.of(), cpuStart);
        List<String> rootLine = new ArrayList<>();
        Stage[] stage = {Stage.WAITING};
        boolean[] missed = {false};
        String[] appliedTurn = {""};
        env.decisionOverride = (context, decision) -> {
            if (stage[0] == Stage.DONE && !context.turnKey().equals(appliedTurn[0])) {
                env.decisionOverride = null;
                return decision;
            }
            if (!isDecidersTurn(context)) return decision;
            Stage before = stage[0];
            AiDecision made = decide(option, context, decision, stage, missed);
            if (before == Stage.WAITING && stage[0] != Stage.WAITING) {
                appliedTurn[0] = context.turnKey();
            } else if (before == Stage.DONE
                    && option.steers()
                    && context.turnKey().equals(appliedTurn[0])) {
                made = steer(option, context, decision);
            }
            if (made instanceof AiDecision.Press press
                    && stage[0] != Stage.WAITING
                    && rootLine.size() < ROOT_LINE_PRESSES) {
                rootLine.add(press.button().handlerId());
            }
            if (stage[0] == Stage.DONE && rootLine.size() >= ROOT_LINE_PRESSES && !option.steers()) {
                env.decisionOverride = null;
            }
            return made;
        };
        int vetoesBefore = env.vetoedPresses.get();
        env.keepOverride = true;
        Predicate<String> previousVeto = env.pressVeto;
        env.pressVeto = StatusHorizon::revealsObjective;
        SelfPlayGame.Outcome outcome;
        try {
            outcome = selfPlay.run(
                    game -> missed[0]
                            || turnEndedUnapplied(game, stage[0])
                            || passedHorizon(game)
                            || reachedHorizon(game, vetoesBefore),
                    14 * VIRTUAL_DAY,
                    100_000);
        } finally {
            env.pressVeto = previousVeto;
            env.keepOverride = false;
            env.decisionOverride = null;
        }
        if (missed[0]) return dropped(option, worldSeed, "option could not be applied", rootLine, cpuStart);
        if (stage[0] != Stage.DONE) {
            String why = "option never completed (" + outcome.ending() + " in round " + outcome.round() + " "
                    + outcome.phase() + " after " + outcome.ticks() + " ticks)";
            return dropped(option, worldSeed, why, rootLine, cpuStart);
        }
        Game end = game();
        Ending ending = classify(outcome, end);
        String detail = outcome.ending() + " in round " + outcome.round() + " (" + outcome.phase() + ")";
        Map<String, Integer> gains = ending == Ending.DROPPED ? Map.of() : gains(end);
        return new Sample(
                option.name(),
                worldSeed,
                ending,
                detail,
                List.copyOf(rootLine),
                gains,
                ending == Ending.OK || ending == Ending.TERMINAL ? BoardScore.of(end, decider, gains) : null,
                (cpuNanos() - cpuStart) / 1_000_000L,
                outcome.ticks());
    }

    // The options the lookahead plays out (LookaheadSelection): the top ranked actions of any kind that are not weak,
    // plus the best strategy card when it is not among them. Empty when no lookahead is needed. Call it after the
    // POLICY samples.
    List<Option> options() {
        if (selection == null || selection.verdict() != LookaheadSelection.Verdict.LOOK_AHEAD) return List.of();
        return selection.candidates().stream().map(StatusHorizonProbe::ranked).toList();
    }

    // Every ranked option, weak ones too, and the strategy cards the ranking holds back, best first and at most limit:
    // what the lookahead would compare if it had no trigger value. The live selection is unchanged.
    List<Option> everyOption(int limit) {
        if (selection == null) return List.of();
        Map<String, TurnOption> byName = new LinkedHashMap<>();
        java.util.stream.Stream.concat(ranked.stream(), heldBack.stream())
                .sorted(TurnOption.BEST_FIRST)
                .forEach(option -> byName.putIfAbsent(option.kind() + "|" + option.name(), option));
        return byName.values().stream()
                .limit(limit)
                .map(StatusHorizonProbe::ranked)
                .toList();
    }

    // A ranked option played as the seat's turn action through its own take; strategic and component options steer
    // the rest of the turn, a tactical one is carried by the plan TacticalRules remembers.
    static Option ranked(TurnOption option) {
        String kind = option.kind().name().toLowerCase(java.util.Locale.ROOT);
        String name = option.name();
        Function<AiTurnContext, Optional<AiDecision>> take =
                turn -> option.take().apply(turn, Prompts.thisTurn(turn));
        if (option.kind() != TurnKind.TACTICAL) return steered(kind, name, take);
        return new Option() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public Optional<AiDecision> apply(AiTurnContext context, AiDecision.Press turnAction) {
                return take.apply(context);
            }

            @Override
            public boolean done(AiDecision applied) {
                return true;
            }

            @Override
            public String kind() {
                return kind;
            }
        };
    }

    // The override for the deciding seat's turn. Until the turn action, everything goes through; the turn action is
    // replaced by the option's choice; while the option needs a follow-up (a pass through the passing-abilities menu)
    // the option is applied to every decision until it completes. After that the seat plays its own policy, and the
    // root line keeps recording its first presses.
    private AiDecision decide(
            Option option, AiTurnContext context, AiDecision decision, Stage[] stage, boolean[] missed) {
        if (stage[0] == Stage.DONE) return decision;
        if (stage[0] == Stage.WAITING) {
            if (!(decision instanceof AiDecision.Press press) || !isTurnAction(press.button())) return decision;
            if (option == POLICY) notePolicyChoice(context);
            if (!keepsPolicy(option)) env.undoDecide.run();
            Optional<AiDecision> replaced = option.apply(context, press);
            if (replaced.isEmpty()) {
                missed[0] = true;
                stage[0] = Stage.DONE;
                return decision;
            }
            stage[0] = option.done(replaced.get()) ? Stage.DONE : Stage.FOLLOW_UP;
            return replaced.get();
        }
        Optional<AiDecision> followUp =
                decision instanceof AiDecision.Press press ? option.apply(context, press) : option.apply(context, null);
        if (followUp.isEmpty() || !option.done(followUp.get())) return decision;
        env.undoDecide.run();
        stage[0] = Stage.DONE;
        return followUp.get();
    }

    private static boolean keepsPolicy(Option option) {
        return option == POLICY || option == POLICY_AGAIN;
    }
    // At the AI's own turn action, the first time: its ranked turn options and the lookahead selection, on the board
    // and hidden world it is deciding in, with memory as it was before the decision. A strategy card the ranking holds
    // back (Technology held, Imperial kept for Overrule, Construction before a move out) can still be the selection's
    // strategic option, so the lookahead can test the hold.
    private void notePolicyChoice(AiTurnContext context) {
        if (selection != null) return;
        Map<String, String> afterPolicy = context.memory().snapshot();
        String gameName = context.game().getName();
        AiGameState.Snapshot stateAfterPolicy = AiGameState.snapshot(gameName);
        env.undoDecide.run();
        try {
            ranked = TurnActionRanker.rank(context, Prompts.thisTurn(context));
            heldBack = TurnActionRanker.heldBackStrategic(context);
            selection = LookaheadSelection.of(ranked, heldBack, Stall.actionValue(context.game(), context.seat()));
        } finally {
            context.memory().restore(afterPolicy);
            AiGameState.restore(gameName, stateAfterPolicy);
        }
    }

    // A steering option's later decisions in the turn. The seat's own decision already wrote its memory and AI state;
    // that is undone before the option's rule runs, and put back if the rule has nothing to do.
    private AiDecision steer(Option option, AiTurnContext context, AiDecision decision) {
        Map<String, String> afterPolicy = context.memory().snapshot();
        String gameName = context.game().getName();
        AiGameState.Snapshot stateAfterPolicy = AiGameState.snapshot(gameName);
        env.undoDecide.run();
        Optional<AiDecision> steered = option.apply(context, null);
        if (steered.isPresent()) return steered.get();
        context.memory().restore(afterPolicy);
        AiGameState.restore(gameName, stateAfterPolicy);
        return decision;
    }

    private static boolean isTurnAction(PromptButton button) {
        String handler = button.handlerId();
        return TACTICAL_ACTION.equals(handler)
                || handler.startsWith("componentAction")
                || handler.startsWith("strategicAction_")
                || PASS_FOR_ROUND.equals(handler)
                || PASSING_ABILITIES.equals(handler)
                || handler.startsWith(Constants.AC_PLAY_FROM_HAND);
    }

    private boolean turnEndedUnapplied(Game game, Stage stage) {
        if (stage == Stage.DONE) return false;
        Player active = game.getActivePlayer();
        return active == null || !active.getFaction().equals(decider);
    }

    // Draws one hidden world on the restored game, then seeds the playout. Returns why the world was refused, if it
    // was.
    Optional<String> drawWorld(long worldSeed) {
        Game game = game();
        Player seat = game.getPlayerFromColorOrFaction(decider);
        Optional<String> ineligible = HiddenWorld.ineligible(game, seat);
        if (ineligible.isPresent()) return ineligible;
        // Read before the other seats' AI memories are wiped below: afterwards no seat remembers a draft.
        Set<String> drafting = HiddenWorld.others(game, seat).stream()
                .filter(selfPlay::isDraftingATrade)
                .map(Player::getUserID)
                .collect(java.util.stream.Collectors.toSet());
        HiddenWorld.determinize(game, seat, new Random(worldSeed));
        GameManager.save(game, "AI status-horizon determinization");
        selfPlay.forgetObservedGame();
        List<Player> others = HiddenWorld.others(game, seat);
        for (Player other : others) selfPlay.forgetPrivateHistory(other.getUserID());
        for (Player other : others) {
            Optional<String> stuck = repostCardsInfo(game, other, drafting.contains(other.getUserID()));
            if (stuck.isPresent()) return stuck;
        }
        RandomHelper.useForThisThread(new Random(worldSeed ^ PLAYOUT_SEED_MIX));
        return Optional.empty();
    }

    // Clears a seat's cards-info thread and posts its hand again: the old posts name its real cards and carry buttons
    // for them. A pending prompt that the repost would not rebuild (a hand-limit discard, a secret to keep) makes the
    // world unusable rather than being deleted.
    private Optional<String> repostCardsInfo(Game game, Player player, boolean drafting) {
        FakeChannel thread = env.discord.channel(player.getCardsInfoThread().getIdLong());
        if (thread == null) return Optional.empty();
        List<FakeMessage> old = new ArrayList<>(thread.liveMessages());
        // Every pending button in the thread is named, so one refused run lists all of them at once.
        Set<String> pending = new LinkedHashSet<>();
        for (FakeMessage message : old) pending.addAll(owedDecisions(game, player, drafting, message));
        if (!pending.isEmpty())
            return Optional.of(player.getFaction() + (drafting ? " is building a trade offer and" : "")
                    + " has a pending prompt " + String.join(", ", pending));
        for (FakeMessage message : old) message.proxy().delete().complete();
        ActionCardHelper.sendActionCardInfo(game, player);
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
        PromissoryNoteHelper.sendPromissoryNoteInfo(game, player, false);
        return Optional.empty();
    }

    private static List<String> owedDecisions(Game game, Player player, boolean drafting, FakeMessage message) {
        List<String> handlers = new ArrayList<>();
        for (Button button : message.buttons()) {
            if (button.isDisabled() || button.getCustomId() == null) continue;
            String handler = ComponentIdEnvelope.decode(button.getCustomId()).handlerId();
            handlers.add(handler == null ? button.getCustomId() : handler);
        }
        // A superseded or rescinded offer keeps its Accept and Reject buttons, but nobody can take it any more.
        if (handlers.stream().anyMatch(handler -> isDeadOffer(game, player, handler))) return List.of();
        return handlers.stream()
                .filter(handler -> isOwed(game, player, drafting, handler))
                .toList();
    }

    static boolean isDeadOffer(Game game, Player receiver, String handler) {
        if (!handler.startsWith(ACCEPT_OFFER)) return false;
        String[] fields = org.apache.commons.lang3.StringUtils.substringBefore(handler, BLACK_MARKET_OFFER)
                .substring(ACCEPT_OFFER.length())
                .split("_");
        if (fields.length != 2) return false;
        Player offerer = game.getPlayerFromColorOrFaction(fields[0]);
        return offerer == null || !ti4.ai.trade.TradeDrafts.offerIsCurrent(game, offerer, receiver, fields[1]);
    }

    static boolean isOwed(Game game, Player player, boolean drafting, String handler) {
        if (handler.startsWith(ACTION_CARD_DISCARD)) return ButtonHelper.isPlayerOverLimit(game, player);
        if (handler.startsWith(SECRET_DISCARD)) return player.getSo() + player.getSoScored() > player.getMaxSOCount();
        if (TRADE_BUILDER_PREFIXES.stream().anyMatch(handler::startsWith)) return drafting;
        return OWED_DECISION_PREFIXES.stream().anyMatch(handler::startsWith);
    }

    private boolean isDecidersTurn(AiTurnContext context) {
        return context.faction().equals(decider)
                && context.isActivePlayer()
                && "action".equalsIgnoreCase(context.game().getPhaseOfGame());
    }

    private boolean reachedHorizon(Game game, int vetoesBefore) {
        return env.vetoedPresses.get() > vetoesBefore && StatusHorizon.settled(game, round);
    }

    private boolean passedHorizon(Game game) {
        return StatusHorizon.overshot(game, round) || stageObjectivesRevealed(game) > objectivesAtRoot;
    }

    // Stage I and II objectives only: relics such as Shard of the Throne add custom points to the same list.
    private static long stageObjectivesRevealed(Game game) {
        return game.getRevealedPublicObjectives().keySet().stream()
                .filter(id -> Mapper.getPublicObjective(id) != null)
                .count();
    }

    private Ending classify(SelfPlayGame.Outcome outcome, Game end) {
        if (end != null && passedHorizon(end)) return Ending.LEAK;
        return switch (outcome.ending()) {
            case STOP_CONDITION -> Ending.OK;
            case VICTORY_POINTS, OBJECTIVES_EXHAUSTED -> Ending.TERMINAL;
            default -> Ending.DROPPED;
        };
    }

    private Sample dropped(Option option, long worldSeed, String why, List<String> rootLine, long cpuStart) {
        return new Sample(
                option.name(),
                worldSeed,
                Ending.DROPPED,
                why,
                List.copyOf(rootLine),
                Map.of(),
                null,
                (cpuNanos() - cpuStart) / 1_000_000L,
                0);
    }

    private Map<String, Integer> gains(Game end) {
        Map<String, Integer> gains = new LinkedHashMap<>();
        points(end).forEach((faction, points) -> gains.put(faction, points - pointsAtRoot.getOrDefault(faction, 0)));
        return gains;
    }

    private static Map<String, Integer> points(Game game) {
        Map<String, Integer> points = new LinkedHashMap<>();
        for (Player player : game.getRealPlayers()) points.put(player.getFaction(), player.getTotalVictoryPoints());
        return points;
    }

    private Game game() {
        return GameManager.getManagedGame(selfPlay.name).getGame();
    }

    private static long cpuNanos() {
        return java.lang.management.ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime();
    }
}
