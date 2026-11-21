package ti4.ai.runtime;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.function.Function;
import java.util.function.Predicate;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.ai.actioncards.ActionCardRules;
import ti4.ai.actioncards.ActionCardValue;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.PromptButton;
import ti4.ai.strategy.StrategyCardRanking;
import ti4.ai.strategy.StrategyCardRules;
import ti4.ai.tactical.SetupHint;
import ti4.ai.tactical.TacticalPlan;
import ti4.ai.tactical.TacticalPlanner;
import ti4.ai.tactical.TacticalRules;
import ti4.discord.interactions.routing.ComponentIdEnvelope;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.helpers.ActionCardHelper;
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
    // Buttons the cards-info repost rebuilds (ActionCardHelper.sendActionCardInfo, SecretObjectiveInfoService,
    // PromissoryNoteHelper.sendPromissoryNoteInfo). An old post with any other enabled button is a pending prompt.
    private static final List<String> INFO_HANDLER_PREFIXES = List.of(
            Constants.AC_PLAY_FROM_HAND,
            "getDiscardButtonsACs",
            "checkForAllACAssignments",
            "get_so_score_buttons",
            "get_so_discard_buttons",
            "resolvePNPlay_");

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
    static final Option PASS = new Option() {
        @Override
        public String name() {
            return "pass";
        }

        @Override
        public Optional<AiDecision> apply(AiTurnContext context, AiDecision.Press turnAction) {
            return passPress(context, PASS_FOR_ROUND).or(() -> passPress(context, PASSING_ABILITIES));
        }

        @Override
        public boolean done(AiDecision applied) {
            return applied instanceof AiDecision.Press press
                    && PASS_FOR_ROUND.equals(press.button().handlerId());
        }
    };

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
    // The targets of the tactical plans the AI chose itself in POLICY samples.
    final List<String> policyPlans = new ArrayList<>();
    // The AI's ranking of affordable tactical plans, read at its own turn action in the first POLICY sample.
    final List<TacticalPlan> ranking = new ArrayList<>();
    // The component actions (rules that would act, and action cards with a play) and the strategy card the seat could
    // play, read with the ranking.
    final List<Option> components = new ArrayList<>();
    Option strategic;
    private boolean candidatesRead;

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
        return game -> {
            if (game.getRound() != round || !"action".equalsIgnoreCase(game.getPhaseOfGame())) return false;
            Player active = game.getActivePlayer();
            if (active == null || active.isPassed()) return false;
            String turn = active.getUserID() + "@" + game.getLastActivePlayerChange();
            if (turn.equals(lastTurn[0])) return false;
            lastTurn[0] = turn;
            long unpassed = game.getRealPlayers().stream()
                    .filter(player -> !player.isPassed())
                    .count();
            return unpassed <= maxUnpassed
                    && HiddenWorld.ineligible(game, active).isEmpty();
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
        if (stage[0] != Stage.DONE) return dropped(option, worldSeed, "option never completed", rootLine, cpuStart);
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

    // The options to compare, read at the AI's own turn action in the first POLICY sample: the top tactical plans of
    // its affordable ranking (one per target, best first, its own plan included), its unplayed strategy card, and the
    // top component actions (component rules that would act and action cards with a play, in its own rule order).
    // Call it after the POLICY samples.
    List<Option> options(int tacticalCount, int componentCount) {
        java.util.Set<String> targets = new java.util.HashSet<>();
        List<Option> options = new ArrayList<>();
        for (TacticalPlan plan : ranking) {
            if (options.size() >= tacticalCount) break;
            if (plan.score() < TacticalPlanner.MIN_SCORE || !targets.add(plan.target())) continue;
            options.add(tactical(plan));
        }
        if (strategic != null) options.add(strategic);
        components.stream().limit(componentCount).forEach(options::add);
        return options;
    }

    // The deciding seat starts a tactical action and carries out this plan: the plan is put where TacticalRules keeps
    // the plan of the current action, so the seat's own follow-up decisions execute it.
    static Option tactical(TacticalPlan plan) {
        String name = "plan " + plan.kind().name().toLowerCase(java.util.Locale.ROOT) + " " + plan.target();
        return new Option() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public Optional<AiDecision> apply(AiTurnContext context, AiDecision.Press turnAction) {
                for (AiPrompt prompt : context.prompts()) {
                    Optional<PromptButton> button = prompt.firstEnabled(candidate ->
                            TACTICAL_ACTION.equals(candidate.handlerId()) && candidate.isOwnedBy(context.faction()));
                    if (button.isPresent()) {
                        TacticalRules.remember(context, plan);
                        return Optional.of(new AiDecision.Press(prompt, button.get(), "lookahead tries " + name));
                    }
                }
                return Optional.empty();
            }

            @Override
            public boolean done(AiDecision applied) {
                return true;
            }

            @Override
            public String kind() {
                return "tactical";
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
            if (option == POLICY) notePolicyChoice(context, press);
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

    // At the AI's own turn action: the target of its tactical plan if it chose one, and the first time, its ranking of
    // affordable tactical plans as its planner reads it on this turn (TacticalPlanner.affordable with the seat's setup
    // hints), on the board and hidden world it is deciding in.
    private void notePolicyChoice(AiTurnContext context, AiDecision.Press press) {
        if (TACTICAL_ACTION.equals(press.button().handlerId())) {
            policyPlans.add(TacticalRules.rememberedPlan(context)
                    .map(TacticalPlan::target)
                    .orElse(""));
        }
        if (candidatesRead) return;
        candidatesRead = true;
        Map<String, String> afterPolicy = context.memory().snapshot();
        String gameName = context.game().getName();
        AiGameState.Snapshot stateAfterPolicy = AiGameState.snapshot(gameName);
        env.undoDecide.run();
        try {
            String hints = context.memory().get(SetupHint.key(context.game())).orElse("");
            ranking.addAll(TacticalPlanner.affordable(context.game(), context.seat(), SetupHint.decodeAll(hints)));
            components.addAll(componentCandidates(context));
            strategic = strategicCandidate(context);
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

    // The component actions the seat could take now: each component rule that would act here, asked through its
    // ungated entry (the one the AI uses before passing, which does not first compare against the best tactical plan)
    // in a sandbox with its writes undone, and every component or economy card the AI may play now that has a play,
    // best first by the AI's own card values.
    private List<Option> componentCandidates(AiTurnContext context) {
        List<Option> rules = new ArrayList<>();
        for (ComponentRule rule : COMPONENT_RULES) {
            if (wouldAct(context, rule)) {
                rules.add(steered("component", rule.name(), turn -> rule.rule().apply(turn, Prompts.thisTurn(turn))));
            }
        }
        List<Option> cards = new ArrayList<>();
        for (String alias : ActionCardValue.componentPlaysBestFirst(context.game(), context.seat())) {
            cards.add(steered("component", "card " + alias, turn -> ActionCardRules.playAsTurnAction(turn, alias)));
        }
        return interleaved(rules, cards);
    }

    // Component rules carry no value that compares with a card's, so the two lists are taken in turn (rules in the
    // AI's own order, cards best first), and neither can crowd the other out of the top few.
    static <T> List<T> interleaved(List<T> first, List<T> second) {
        List<T> merged = new ArrayList<>();
        for (int i = 0; i < Math.max(first.size(), second.size()); i++) {
            if (i < first.size()) merged.add(first.get(i));
            if (i < second.size()) merged.add(second.get(i));
        }
        return merged;
    }

    private static boolean wouldAct(AiTurnContext context, ComponentRule rule) {
        Map<String, String> memory = context.memory().snapshot();
        String gameName = context.game().getName();
        AiGameState.Snapshot state = AiGameState.snapshot(gameName);
        try {
            return rule.rule().apply(context, Prompts.thisTurn(context)).isPresent();
        } catch (RuntimeException e) {
            return false;
        } finally {
            context.memory().restore(memory);
            AiGameState.restore(gameName, state);
        }
    }

    // The seat's unplayed strategy card with the lowest initiative, played as its turn action.
    private static Option strategicCandidate(AiTurnContext context) {
        Game game = context.game();
        int initiative = context.seat().getSCs().stream()
                .filter(card -> card > 0 && !game.getPlayedSCs().contains(card))
                .mapToInt(Integer::intValue)
                .min()
                .orElse(0);
        if (initiative == 0) return null;
        String name = "strategy card "
                + game.getStrategyCardModelByInitiative(initiative)
                        .map(model -> model.getName())
                        .orElse(String.valueOf(initiative));
        return steered("strategic", name, turn -> strategicPress(turn, initiative));
    }

    private static Optional<AiDecision> strategicPress(AiTurnContext context, int initiative) {
        if (context.game().getPlayedSCs().contains(initiative)) return Optional.empty();
        for (AiPrompt prompt : Prompts.thisTurn(context)) {
            Optional<PromptButton> button = prompt.firstEnabled(candidate -> candidate.isOwnedBy(context.faction())
                    && candidate.handlerId().startsWith("strategicAction_")
                    && StrategyCardRanking.initiative(candidate) == initiative);
            if (button.isPresent()) {
                return Optional.of(StrategyCardRules.play(context, prompt, button.get(), initiative));
            }
        }
        return Optional.empty();
    }

    private record ComponentRule(
            String name, java.util.function.BiFunction<AiTurnContext, List<AiPrompt>, Optional<AiDecision>> rule) {}

    // The component-action rules of StandardBrain.takeTurn, in its order, each through the entry that does not first
    // compare against the best tactical plan: beforePassing where the rule has one, start otherwise.
    private static final List<ComponentRule> COMPONENT_RULES = List.of(
            new ComponentRule("Transit Diodes", ti4.ai.tactical.TransitDiodesRules::start),
            new ComponentRule("Darktalon Treilla", ti4.ai.letnev.DarktalonTreillaRules::beforePassing),
            new ComponentRule("Sling Relay", ti4.ai.tactical.SlingRelayRules::start),
            new ComponentRule("relic action", ti4.ai.explore.RelicActionRules::beforePassing),
            new ComponentRule("Trade Convoys", ti4.ai.promissory.ConvoysRules::beforePassing),
            new ComponentRule("technology action", ti4.ai.tech.TechRules::beforePassing),
            new ComponentRule("Mathis Mathinus", ti4.ai.winnu.MathisMathinusRules::beforePassing),
            new ComponentRule("Lazax Gate Folding", ti4.ai.winnu.LazaxGateFolding::beforePassing),
            new ComponentRule("Xxekir Grom", ti4.ai.xxcha.XxekirGromRules::beforePassing),
            new ComponentRule("Xxcha agent", ti4.ai.xxcha.XxchaAgentRules::beforePassing),
            new ComponentRule("Sol hero", ti4.ai.sol.SolHeroRules::beforePassing),
            new ComponentRule("Dannel", ti4.ai.yin.DannelRules::beforePassing),
            new ComponentRule("Orbital Drop", ti4.ai.sol.OrbitalDropRules::beforePassing),
            new ComponentRule("legendary planet", ti4.ai.legendary.LegendaryRules::beforePassing),
            new ComponentRule("Avernus", ti4.ai.legendary.AvernusRules::beforePassing));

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
        HiddenWorld.determinize(game, seat, new Random(worldSeed));
        GameManager.save(game, "AI status-horizon determinization");
        selfPlay.forgetObservedGame();
        List<Player> others = HiddenWorld.others(game, seat);
        for (Player other : others) selfPlay.forgetPrivateHistory(other.getUserID());
        for (Player other : others) {
            Optional<String> stuck = repostCardsInfo(game, other);
            if (stuck.isPresent()) return stuck;
        }
        RandomHelper.useForThisThread(new Random(worldSeed ^ PLAYOUT_SEED_MIX));
        return Optional.empty();
    }

    // Clears a seat's cards-info thread and posts its hand again: the old posts name its real cards and carry buttons
    // for them. A pending prompt that the repost would not rebuild (a hand-limit discard, a secret to keep) makes the
    // world unusable rather than being deleted.
    private Optional<String> repostCardsInfo(Game game, Player player) {
        FakeChannel thread = env.discord.channel(player.getCardsInfoThread().getIdLong());
        if (thread == null) return Optional.empty();
        List<FakeMessage> old = new ArrayList<>(thread.liveMessages());
        for (FakeMessage message : old) {
            Optional<String> pending = pendingHandler(message);
            if (pending.isPresent()) return Optional.of(player.getFaction() + " has a pending prompt " + pending.get());
        }
        for (FakeMessage message : old) message.proxy().delete().complete();
        ActionCardHelper.sendActionCardInfo(game, player);
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
        PromissoryNoteHelper.sendPromissoryNoteInfo(game, player, false);
        return Optional.empty();
    }

    private static Optional<String> pendingHandler(FakeMessage message) {
        for (Button button : message.buttons()) {
            if (button.isDisabled() || button.getCustomId() == null) continue;
            String handler = ComponentIdEnvelope.decode(button.getCustomId()).handlerId();
            if (handler == null) handler = button.getCustomId();
            String id = handler;
            if (INFO_HANDLER_PREFIXES.stream().noneMatch(id::startsWith)) return Optional.of(id);
        }
        return Optional.empty();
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

    private static Optional<AiDecision> passPress(AiTurnContext context, String handler) {
        for (AiPrompt prompt : context.prompts()) {
            Optional<PromptButton> button = prompt.firstEnabled(
                    candidate -> candidate.handlerId().equals(handler) && candidate.isOwnedBy(context.faction()));
            if (button.isPresent()) {
                return Optional.of(new AiDecision.Press(prompt, button.get(), "lookahead forces a pass"));
            }
        }
        return Optional.empty();
    }

    private static long cpuNanos() {
        return java.lang.management.ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime();
    }
}
