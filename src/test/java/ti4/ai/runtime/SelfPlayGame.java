package ti4.ai.runtime;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.ai.AiSettings;
import ti4.ai.brain.AiMemory;
import ti4.ai.brain.DecisionMemo;
import ti4.ai.secrets.SecretPhase;
import ti4.ai.selfplay.SelfPlaySetup;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.helpers.Helper;
import ti4.helpers.RandomHelper;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;
import ti4.testUtils.discord.FakeChannel;
import ti4.testUtils.discord.FakeMessage;

/**
 * Sets up a game whose seats are all AI players and runs it on the virtual clock, ticking the AI runtime the way
 * its poll would, until a stop condition, the end of the game, or a stall.
 */
final class SelfPlayGame {

    static final long STEP_MILLIS = 10_000L;
    static final long STALL_MILLIS = 2 * 60 * 60 * 1000L;
    private static final List<String> TRADE_TURN_KEYS =
            List.of("tradeTurnDrafts|", "tradeWindow|", "tradeNoteDeals|", "tradeNoteDealWith|");
    // -Dai.selfplay.relics=2 draws that many relics for every seat when the first action phase begins, through the
    // bot's own relic draw, so a batch can study how the seats use each relic.
    private static final int RELICS_PER_SEAT = Integer.getInteger("ai.selfplay.relics", 0);
    private static final long FRACTURE_SEED = Long.getLong("ai.selfplay.fractureseed", 7L);
    private static final String OWNER_ID = "300000000000000001";

    enum Ending {
        STOP_CONDITION,
        VICTORY_POINTS,
        OBJECTIVES_EXHAUSTED,
        STALLED,
        LOOPED,
        LIMIT,
        LOST_GAME;

        boolean finished() {
            return this == VICTORY_POINTS || this == OBJECTIVES_EXHAUSTED;
        }
    }

    record Outcome(
            Ending ending,
            int round,
            String phase,
            int ticks,
            long virtualMillis,
            Map<String, Integer> victoryPoints,
            List<Map<String, Integer>> pointsAfterRound,
            Map<Integer, Map<String, Integer>> actionsByRound,
            List<Map<String, Double>> stateAtRoundStart,
            int seats,
            TradeSummary trade,
            ActionCardSummary actionCards,
            SecretSummary secrets,
            MecatolTracker.Summary mecatol,
            ExpeditionTracker.Summary expeditions,
            PromissoryTracker.Summary promissory,
            ObjectiveTracker.Summary objectives,
            FractureTracker.Summary fracture,
            RelicTracker.Summary relics,
            String report,
            long wallSeconds,
            int slot,
            java.util.Set<String> controlSeats,
            AgendaTracker.Summary agendas,
            FractureTracker.StyxAtEnd styx) {

        FractureTracker.StyxAtEnd styxAtEnd() {
            return styx == null ? FractureTracker.StyxAtEnd.NONE : styx;
        }

        // Per seat, for each round the game reached: how many presses of this kind the AI made.
        List<Double> perSeat(java.util.function.Predicate<String> kinds) {
            List<Double> values = new ArrayList<>();
            for (int r = 1; r <= round; r++) {
                int count = actionsByRound.getOrDefault(r, Map.of()).entrySet().stream()
                        .filter(entry -> kinds.test(entry.getKey()))
                        .mapToInt(Map.Entry::getValue)
                        .sum();
                values.add(seats == 0 ? 0 : (double) count / seats);
            }
            return values;
        }

        int total(String kind) {
            return actionsByRound.values().stream()
                    .mapToInt(round -> round.getOrDefault(kind, 0))
                    .sum();
        }

        // The table's average of one seat value at the start of round 2, 3 and so on.
        List<Double> atRoundStart(String key) {
            return stateAtRoundStart.stream()
                    .map(state -> state.getOrDefault(key, 0.0))
                    .toList();
        }

        // Victory points each round added, for the whole table: the rounds that finished, then the round the game
        // ended in.
        List<Integer> tablePointsPerRound() {
            List<Integer> gained = new ArrayList<>();
            int before = 0;
            List<Map<String, Integer>> snapshots = new ArrayList<>(pointsAfterRound);
            snapshots.add(victoryPoints);
            for (Map<String, Integer> snapshot : snapshots) {
                int total =
                        snapshot.values().stream().mapToInt(Integer::intValue).sum();
                gained.add(total - before);
                before = total;
            }
            return gained;
        }

        List<Integer> leaderPointsAfterRound() {
            List<Map<String, Integer>> snapshots = new ArrayList<>(pointsAfterRound);
            snapshots.add(victoryPoints);
            return snapshots.stream()
                    .map(snapshot -> snapshot.values().stream()
                            .mapToInt(Integer::intValue)
                            .max()
                            .orElse(0))
                    .toList();
        }

        int leaderVictoryPoints() {
            return victoryPoints.values().stream()
                    .mapToInt(Integer::intValue)
                    .max()
                    .orElse(0);
        }

        int totalVictoryPoints() {
            return victoryPoints.values().stream().mapToInt(Integer::intValue).sum();
        }
    }

    // What trading did in one game: accepted offers, offers sent, trade goods gained across the table, Trade
    // settlements
    // sent and accepted, and the trade invariants that did not hold at the end.
    record TradeSummary(
            int trades,
            int offersSent,
            int tradeGoodsGained,
            int settlementsSent,
            int settlementsAccepted,
            List<String> violations) {}

    // One action card play, with who made it, the round it was made in and whether a Sabotage cancelled it.
    record ActionCardUse(String faction, String card, int round, boolean canceled) {}

    // One Overrule pick: who overruled which strategy card in which round, and whether the seat's victory points rose
    // between the pick and the end of that turn.
    record OverruleUse(String faction, int round, String strategyCard, boolean scored) {}

    // The action cards played in one game, and which seats played with the pre-existing (legacy) card rules in an
    // A/B run (-Dai.actioncards.ab=true).
    // heldCards holds "faction|alias" for every card a seat had in its hand at any point of the game, so a card's play
    // rate can be taken per draw.
    // overrules lists the strategy cards Overrule plays picked; heldAtEnd holds "faction|alias" for the cards still in
    // a hand when the game ended.
    record ActionCardSummary(
            List<ActionCardUse> plays,
            java.util.Set<String> legacySeats,
            java.util.Set<String> heldCards,
            List<OverruleUse> overrules,
            List<String> heldAtEnd) {}

    // Secret objectives scored over the whole table by the phase they score in, and the round in which each action
    // secret was sent to be scored.
    record SecretSummary(int action, int status, int agenda, int other, List<Integer> actionSecretRounds) {}

    private static final String TRADE_GOODS = "TGs";
    private static final String COMMODITIES = "Comms";
    private static final int AI_DEBT_CAP = 4;
    private static final java.util.regex.Pattern ITEM =
            java.util.regex.Pattern.compile("^sending([^_]+)_receiving([^_]+)_([A-Za-z]+)_(\\d{1,6})$");

    private final SelfPlayEnvironment env;
    final String name;
    // Names this game's printed lines and output files. Both games of an A/B pair have the same name, so theirs adds
    // which of the two it is.
    final String label;
    private final List<String> seatIds = new ArrayList<>();
    private TextChannel actions;
    private final List<String> victoryPointsByRound = new ArrayList<>();
    private final List<Map<String, Integer>> pointsAfterRound = new ArrayList<>();
    private final List<Map<String, Double>> stateAtRoundStart = new ArrayList<>();
    private int recordedRound;
    private long wallStart = System.nanoTime();
    private TurnDurations turnDurations;
    private HarnessTiming harness;
    private final int slot;
    // Every random draw the game thread makes (dice, decks, seat ids, AI profile seeds) comes from this seed, so a game
    // replays from -Dai.selfplay.seed=<printed seed> with its slot. Without the property each batch picks a base seed.
    static final long BASE_SEED = Long.getLong("ai.selfplay.seed", System.nanoTime() & 0xFFFFFFFFL);
    // Every game starts its virtual clock here and is named after its seed, so a printed seed replays the same game:
    // game names and message times feed the AI.
    static final long CLOCK_START = 1_790_000_000_000L;

    static String seededName(String prefix, long seed) {
        return prefix + Math.floorMod(seed, 1_000_000L);
    }

    final long seed;
    private final java.util.Set<String> legacySeats = new java.util.LinkedHashSet<>();
    private final java.util.Set<String> heldCards = new java.util.LinkedHashSet<>();
    private final List<Integer> playRounds = new ArrayList<>();
    private final ObjectiveTracker objectives = new ObjectiveTracker();
    private final AgendaTracker agendas = new AgendaTracker();
    private final RelicTracker relics = new RelicTracker();
    private boolean relicsHandedOut;
    private final FractureTracker fracture;
    private String probedTurn = "";
    private String probedAgenda = "";
    private ManagedGame observedManaged;
    private Game observedGame;
    private int fleetLogRound;
    private final ResearchPlanLog researchPlans =
            ResearchPlanLog.enabled() ? new ResearchPlanLog(System.out::println) : null;

    SelfPlayGame(SelfPlayEnvironment env, String name) {
        this(env, name, 0);
    }

    // -Dai.selfplay.ab=EXPERIMENT,...|all|none: games run in pairs that share a seed (slots 2k and 2k+1), and half of
    // the seats play with those experiments switched off, the other half in the paired game.
    static final java.util.Optional<java.util.Set<ti4.ai.AiExperiments.Experiment>> AB =
            ti4.ai.AiExperiments.abExperiments();

    // -Dai.selfplay.ab=none: both games of a pair play the same AI in every seat, so they must be the same game.
    static boolean changesNothing() {
        return AB.isPresent() && AB.get().isEmpty() && AB_PERSONALITY.isBlank();
    }

    // The game slot with A/B pairs folded together, so both games of a pair get the same objectives and seating.
    static int pairSlot(int slot) {
        return AB.isPresent() ? slot / 2 : slot;
    }

    static long seedFor(int slot) {
        return BASE_SEED + pairSlot(slot);
    }

    // Both games of a pair get this name. The AI seeds seat ids, agenda forecasts and combat delays from the game's
    // name, so with a name of its own each game would take its own course even when the experiment changes nothing.
    static String pairName(int slot) {
        return "aiab" + Math.floorMod(seedFor(slot), 1_000_000L);
    }

    static String labelFor(String name, int slot) {
        return AB.isPresent() ? name + (slot % 2 == 0 ? "a" : "b") : name;
    }

    // Clears everything kept outside the game, so the next game with this name (the other half of an A/B pair) draws
    // the same seat ids and starts with no memory of this one.
    void forget() {
        AiRuntime.forget(name);
        ti4.ai.Hostility.forget(name);
        GameManager.delete(name);
        ti4.game.persistence.ManagedPlayers.forgetWithoutGames(seatIds);
    }

    SelfPlayGame(SelfPlayEnvironment env, String name, int slot) {
        this(env, name, slot, seedFor(slot));
    }

    SelfPlayGame(SelfPlayEnvironment env, String name, int slot, long seed) {
        this.env = env;
        this.name = name;
        this.label = labelFor(name, slot);
        this.slot = slot;
        this.seed = seed;
        this.fracture = new FractureTracker(FRACTURE_SEED * 1009L + seed);
        this.turnDurations = new TurnDurations(label, SelfPlayGame::printTurn);
    }

    Game setUp(List<String> factions) throws Exception {
        return setUp(SelfPlaySetup.Table.allAi(factions));
    }

    Game setUp(SelfPlaySetup.Table table) throws Exception {
        RandomHelper.seedThisThread(seed);
        env.seeded = true;
        actions = env.discord.createTextChannel(name + "-actions");
        TextChannel tableTalk = env.discord.createTextChannel(name + "-table-talk");
        ThreadChannel mapUpdates =
                actions.createThreadChannel(name + "-bot-map-updates").complete();

        // The same setup /ai watch uses, so a batch also exercises the production path; this harness drives its own
        // lane, so the runtime's registration is dropped again.
        Game game = SelfPlaySetup.setUp(
                name, owner(), new SelfPlaySetup.Channels(actions, tableTalk, mapUpdates), table, false, setupEvent());
        game.getRealPlayers().forEach(seat -> seatIds.add(seat.getUserID()));
        AiRuntime.forget(name);
        env.trajectory = TrajectoryLog.openIfEnabled(label, () -> env.gameMessages.messages(name));
        env.game = () -> {
            ManagedGame managed = GameManager.getManagedGame(name);
            return managed == null ? null : managed.getGame();
        };
        env.agendaTieBroken = agendas::tieBroken;
        agendas.readTradesFrom(() -> env.tradeLedger);
        env.agendaDecisions = agendas::decided;
        env.agendaPresses = (faction, customId, outcome) -> agendas.pressed(env.now(), faction, customId, outcome);
        game.setShowBanners(false);
        markLegacySeats(game);
        markControlSeats(game);
        // -Dai.selfplay.give=summit,mining_initiative deals those action cards to every seat, to exercise a card flow.
        for (String alias : System.getProperty("ai.selfplay.give", "").split(",")) {
            if (alias.isBlank()) continue;
            for (Player seat : game.getRealPlayers()) {
                if (game.getActionCards().contains(alias.trim())) {
                    game.drawSpecificActionCard(alias.trim(), seat.getUserID());
                } else {
                    seat.setActionCard(alias.trim());
                }
            }
        }
        giveChosenTechs(game);
        revealChosenObjectives(game, pairSlot(slot));
        GameManager.save(game, "AI self-play setup");
        if (!GameManager.isValid(name) || GameManager.getManagedGame(name) == null) {
            throw new IllegalStateException(
                    "The game was not registered after setup: valid=" + GameManager.isValid(name));
        }
        return game;
    }

    // -Dai.selfplay.techs=pm,qdn gives each listed technology to the seats whose faction technologies include it (or to
    // every seat for a generic technology), so a batch can exercise a faction technology from round one.
    private static void giveChosenTechs(Game game) {
        for (String alias : System.getProperty("ai.selfplay.techs", "").split(",")) {
            String tech = alias.trim();
            if (tech.isEmpty()) continue;
            List<Player> owners = game.getRealPlayers().stream()
                    .filter(seat -> seat.getFactionTechs().contains(tech))
                    .toList();
            for (Player seat : owners.isEmpty() ? game.getRealPlayers() : owners) seat.addTech(tech);
        }
    }

    // -Dai.selfplay.objectives=intimidate,monument puts these stage one objectives on top of the deck, so the start of
    // the game reveals them and a batch can study how seats play towards particular objectives.
    // -Dai.selfplay.objectiveseed=N instead stacks a stage one order drawn from N and the game slot. Two batches run
    // with the same seed reveal the same objectives in each slot (same seating, same map), so they can be compared
    // game by game, which removes the objective draw from the noise of an A/B comparison. With both properties the
    // chosen objectives come first and the seeded order fills the rest, so a study of one objective is paired too.
    private static void revealChosenObjectives(Game game, int slot) {
        List<String> peekable = game.getPublicObjectives1Peekable();
        List<String> deck = game.getPublicObjectives1();
        List<String> chosen = java.util.Arrays.stream(
                        System.getProperty("ai.selfplay.objectives", "").split(","))
                .map(String::trim)
                .filter(id -> !id.isEmpty())
                .toList();
        Integer seed = Integer.getInteger("ai.selfplay.objectiveseed");
        if (seed != null) {
            List<String> all = new ArrayList<>(peekable);
            all.addAll(deck);
            all.removeAll(chosen);
            java.util.Collections.sort(all);
            java.util.Collections.shuffle(all, new java.util.Random(seed * 1009L + slot));
            List<String> stacked = new ArrayList<>(chosen);
            stacked.addAll(all.subList(0, Math.max(0, Math.min(5 - chosen.size(), all.size()))));
            chosen = List.copyOf(stacked);
        }
        if (chosen.isEmpty()) return;
        stackOnTop(peekable, deck, chosen);
    }

    // The stage one objectives still to be revealed sit in the peekable list first, then the deck. The chosen ones go
    // to
    // the front, and the peekable list keeps its size: anything pushed past its end goes back on top of the deck.
    // Growing the peekable list instead made the status phases reveal stage one objectives for the whole game, so
    // seeded
    // batches never saw a stage two objective.
    static void stackOnTop(List<String> peekable, List<String> deck, List<String> chosen) {
        int peekableSize = peekable.size();
        peekable.removeAll(chosen);
        deck.removeAll(chosen);
        if (peekableSize == 0) {
            deck.addAll(0, chosen);
            return;
        }
        peekable.addAll(0, chosen);
        while (peekable.size() > peekableSize) deck.addFirst(peekable.removeLast());
    }

    // -Dai.actioncards.ab=true plays half of the seats with the action card rules from before the statistics, rotating
    // which half by game number, so the two can be compared inside the same games.
    private void markLegacySeats(Game game) {
        if (!AiSettings.isActionCardAbTest()) return;
        List<Player> seats = game.getRealPlayers();
        for (int index = 0; index < seats.size(); index++) {
            if ((index + slot) % 2 != 0) continue;
            AiSettings.markLegacyActionCards(seats.get(index));
            legacySeats.add(seats.get(index).getFaction());
        }
    }

    // The control half of an A/B pair: a split of the table that AbSides moves from pair to pair to balance which
    // factions share a side, swapped in the odd game of the pair.
    // -Dai.selfplay.ab.personality=FLOATER gives the treatment half that personality (the control half stays
    // NEUTRAL).
    static final String AB_PERSONALITY = System.getProperty("ai.selfplay.ab.personality", "");

    private void markControlSeats(Game game) {
        if (AB.isEmpty()) return;
        List<Player> seats = game.getRealPlayers();
        List<String> seated = seats.stream().map(Player::getFaction).toList();
        java.util.function.IntFunction<List<String>> seating =
                pair -> pair == slot / 2 || abSeating == null ? seated : abSeating.apply(pair);
        java.util.Set<String> control = AbSides.controlFactions(seating, slot, BASE_SEED);
        for (int index = 0; index < seats.size(); index++) {
            if (!control.contains(seated.get(index))) {
                if (!AB_PERSONALITY.isBlank()) {
                    ti4.ai.AiPersonality.set(
                            seats.get(index),
                            ti4.ai.AiPersonality.parse(AB_PERSONALITY).orElseThrow());
                }
                continue;
            }
            ti4.ai.AiExperiments.disable(seats.get(index), AB.get());
            ti4.ai.AiPersonality.set(seats.get(index), ti4.ai.AiPersonality.NEUTRAL);
            controlSeats.add(seats.get(index).getFaction());
        }
    }

    private void printPersonalities(Game game) {
        if (game == null || AB_PERSONALITY.isBlank()) return;
        String seats = game.getRealPlayers().stream()
                .map(player -> player.getFaction() + "=" + ti4.ai.AiPersonality.of(player) + " vp="
                        + player.getTotalVictoryPoints() + " tg=" + player.getTg() + " relations=["
                        + player.getStoredValue("aiRelations") + "]")
                .collect(java.util.stream.Collectors.joining("; "));
        System.out.printf("PERSONALITY slot=%d seed=%d %s%n", slot, seed, seats);
    }

    private final java.util.Set<String> controlSeats = new java.util.LinkedHashSet<>();

    // The factions every pair of the batch seats, so the A/B split can balance this pair against the earlier ones.
    // Without it the batch is taken to seat this game's factions in every pair.
    private java.util.function.IntFunction<List<String>> abSeating;

    SelfPlayGame abSeating(java.util.function.IntFunction<List<String>> seating) {
        this.abSeating = seating;
        return this;
    }

    private AiLane lane;

    boolean isDraftingATrade(Player player) {
        return lane != null
                && ti4.ai.trade.TradeDrafts.inProgress(
                        lane.seat(player.getUserID()).memory());
    }

    // The first action phase lets the active seat start its turn's deals in the same tick that begins the phase, before
    // a
    // scenario can force its state; this gives every seat back its turn's deal budget and its used trading windows.
    void forgetTradeTurn(Game game) {
        if (lane == null) return;
        for (Player player : game.getRealPlayers()) {
            AiMemory memory = lane.seat(player.getUserID()).memory();
            for (String prefix : TRADE_TURN_KEYS) {
                memory.keysStartingWith(prefix).forEach(memory::remove);
            }
        }
    }

    // -Dai.selfplay.fleetlog=true: one fleet line per seat at the start of each round.
    private void logFleets(Game game) {
        if (!ti4.ai.tactical.FleetLog.enabled() || game.getRound() == fleetLogRound) return;
        fleetLogRound = game.getRound();
        for (Player player : game.getRealPlayers()) {
            System.out.println(ti4.ai.tactical.FleetLog.line(game, player));
        }
    }

    private void logResearchPlans(Game game) {
        if (researchPlans == null) return;
        try {
            researchPlans.observe(game);
        } catch (RuntimeException e) {
            System.out.println("RESEARCHPLAN error " + e);
        }
    }

    // -Dai.selfplay.styxprobe=true: one diagnostic line for the active seat at the start of each of its action-phase
    // turns.
    private void probeStyx(Game game) {
        if (!ti4.ai.tactical.StyxProbe.enabled() || !"action".equalsIgnoreCase(game.getPhaseOfGame())) return;
        Player active = game.getActivePlayer();
        if (active == null) return;
        String turn = game.getRound() + "|" + active.getFaction();
        if (probedTurn.equals(turn)) return;
        probedTurn = turn;
        try {
            ti4.ai.tactical.StyxProbe.report(game, active).ifPresent(System.out::println);
        } catch (RuntimeException e) {
            System.out.println("STYXPROBE error " + e);
        }
    }

    // -Dai.selfplay.agendaprior=true: one line per seat for each agenda, at the first harness step that sees it.
    private void probeAgendaPrior(Game game) {
        if (!ti4.ai.agenda.AgendaPriorProbe.enabled()) return;
        String phase = game.getPhaseOfGame();
        String info = game.getCurrentAgendaInfo();
        if (phase == null || !phase.toLowerCase(java.util.Locale.ROOT).startsWith("agenda")) return;
        if (info == null || info.isBlank()) return;
        String agenda = game.getRound() + "|" + info;
        if (probedAgenda.equals(agenda)) return;
        probedAgenda = agenda;
        try {
            ti4.ai.agenda.AgendaPriorProbe.report(name, game).forEach(System.out::println);
        } catch (RuntimeException e) {
            System.out.println(ti4.ai.agenda.AgendaPriorProbe.PREFIX + " error " + e);
        }
    }

    Outcome run(Predicate<Game> stopWhen, long maxVirtualMillis, int maxTicks) {
        env.markStart();
        if (lane == null) lane = new AiLane(name);
        long lastProgressAt = env.now();
        String lastProgress = "";
        int ticks = 0;
        harness = new HarnessTiming(label);
        harness.start();
        try {
            while (true) {
                long now = env.now();
                HarnessTiming.Mark reloadStart = HarnessTiming.Mark.now();
                ManagedGame managed = GameManager.getManagedGame(name);
                boolean reloads = managed != observedManaged || observedGame == null;
                Game game = observed(managed);
                HarnessTiming.Mark reloadEnd = HarnessTiming.Mark.now();
                if (game == null) return outcome(Ending.LOST_GAME, null, ticks);
                // The round is known only once the game is loaded; the load is charged to the round it loaded.
                harness.observeRound(game.getRound(), this::saveBytes);
                harness.iteration();
                if (reloads) {
                    harness.add(
                            HarnessTiming.RELOAD,
                            reloadEnd.wall() - reloadStart.wall(),
                            reloadEnd.cpu() - reloadStart.cpu());
                }
                HarnessTiming.Mark mark = HarnessTiming.Mark.now();
                long observeStart = mark.wall();
                // The trackers probe the AI (objective plans, agenda forecasts) on the harness's reloaded copy, outside
                // any decision. An isolated memo keeps what they work out out of the caches the AI shares across
                // decisions: unscoped, an imagined rival turn inside them became the outermost scope and wrote
                // masked-hand tactical rankings into SaveMemo, where the next real decision on the same save could read
                // them.
                try (DecisionMemo.Open probes = DecisionMemo.openIsolated()) {
                    recordVictoryPoints(game);
                    recordPlayRounds(game);
                    mark = harness.add("track.rounds", mark);
                    env.promissory.observe(game);
                    mark = harness.add("track.promissory", mark);
                    objectives.observe(game);
                    mark = harness.add("track.objectives", mark);
                    agendas.observe(game, now);
                    mark = harness.add("track.agendas", mark);
                    relics.observe(game);
                    mark = harness.add("track.relics", mark);
                    env.leaders.observe(game);
                    mark = harness.add("track.leaders", mark);
                    env.factionComponents.observe(game, env.discord);
                    mark = harness.add("track.factionComponents", mark);
                    env.spending.observe(game);
                    mark = harness.add("track.spending", mark);
                }
                boolean forced = false;
                if (fracture.due(game)) {
                    force(game, fracture::enter);
                    forced = true;
                }
                if (relicsDue(game)) {
                    relicsHandedOut = true;
                    force(game, this::handOutRelics);
                    forced = true;
                }
                // What the harness itself changed is not a seat spending: the spending diffs start again after it.
                if (forced) env.spending.rebase(game);
                mark = harness.add("harness.saves", mark);
                try (DecisionMemo.Open probes = DecisionMemo.openIsolated()) {
                    fracture.observe(game);
                    mark = harness.add("track.fracture", mark);
                    probeStyx(game);
                    probeAgendaPrior(game);
                    logFleets(game);
                    logResearchPlans(game);
                    mark = harness.add("track.logs", mark);
                    closeOverrulePicks(game, false);
                    mark = harness.add("track.overrule", mark);
                    turnDurations.observe(game, now);
                    mark = harness.add("track.turns", mark);
                }
                ti4.ai.trace.TimingReport.recordOutside("harness.observe", mark.wall() - observeStart);
                if (stopWhen.test(game)) return outcome(Ending.STOP_CONDITION, game, ticks);
                if (AiTickRunner.reachedVictoryPoints(game)) return outcome(Ending.VICTORY_POINTS, game, ticks);
                mark = harness.add("check.stop", mark);
                if (announcedGameOver()) return outcome(Ending.OBJECTIVES_EXHAUSTED, game, ticks);
                if (announcedLoop()) return outcome(Ending.LOOPED, game, ticks);
                mark = harness.add("check.notices", mark);
                if (env.elapsedMillis() > maxVirtualMillis || ticks >= maxTicks)
                    return outcome(Ending.LIMIT, game, ticks);

                String progress = progressOf(game, managed);
                if (!progress.equals(lastProgress)) {
                    lastProgress = progress;
                    lastProgressAt = now;
                } else if (now - lastProgressAt > STALL_MILLIS) {
                    return outcome(Ending.STALLED, game, ticks);
                }

                if (lane.observeModified(managed.getLastModifiedDate())) {
                    lane.markDirty(now + AiSettings.DEBOUNCE.toMillis());
                }
                if (lane.watchdogDue(now, AiSettings.WATCHDOG_PERIOD.toMillis())) lane.markDirty(now);
                mark = harness.add("check.progress", mark);
                if (lane.isDue(now) && lane.tryStart()) {
                    long tickStart = System.nanoTime();
                    try {
                        AiTickRunner.tick(lane, now);
                    } finally {
                        lane.finish();
                        turnDurations.ticked(System.nanoTime() - tickStart);
                        mark = harness.add(HarnessTiming.TICK, mark);
                    }
                    ticks++;
                    recordHands(game);
                    harness.add(HarnessTiming.HANDS, mark);
                }
                env.advance(STEP_MILLIS);
            }
        } finally {
            harness.finish(saveBytes());
        }
    }

    private boolean relicsDue(Game game) {
        return RELICS_PER_SEAT > 0
                && !relicsHandedOut
                && "action".equalsIgnoreCase(game.getPhaseOfGame())
                && game.getActivePlayer() != null;
    }

    private void handOutRelics(Game game) {
        for (Player seat : game.getRealPlayers()) {
            for (int i = 0; i < RELICS_PER_SEAT; i++) {
                ti4.helpers.RelicHelper.drawRelicAndNotify(seat, ownerEvent(), game);
            }
        }
    }

    // The AI posts this notice once every objective has been revealed and the referee will not end the game itself.
    private boolean announcedGameOver() {
        return recentNoticeStartsWith("🏁");
    }

    // A seat that keeps falling back on the same unsure choice stops and says so; nothing can move the game on.
    private boolean announcedLoop() {
        return recentNoticeStartsWith(ti4.ai.fallback.AiConfusionService.LOOP_NOTICE_MARK);
    }

    private boolean recentNoticeStartsWith(String mark) {
        List<FakeMessage> messages = env.discord.channel(actions.getIdLong()).liveMessages();
        for (int i = messages.size() - 1; i >= Math.max(0, messages.size() - 5); i--) {
            if (messages.get(i).content().startsWith(mark)) return true;
        }
        return false;
    }

    // Changes the game between ticks the way a test scenario needs, and saves it. A turn the change starts is stamped
    // by the engine on the game clock, which is the virtual clock here, so its messages belong to it.
    void force(Game game, java.util.function.Consumer<Game> change) {
        change.accept(game);
        saveObserved(game, "AI self-play scenario");
    }

    // Everything the game, the fake Discord and the AI keep for this game at one moment of the virtual clock: the save
    // file, channels and messages, message reactions, per-game AI state, the seats' runtime state (pressed buttons,
    // memory, action history) and the seeded random source. Restoring it and running on plays the same game again.
    record Snapshot(
            String save,
            ti4.testUtils.discord.FakeDiscord.Snapshot discord,
            List<ti4.message.GameMessage> gameMessages,
            AiGameState.Snapshot aiState,
            AiLane lane,
            long clock,
            byte[] random) {}

    Snapshot snapshot() {
        Game game = observed(GameManager.getManagedGame(name));
        return new Snapshot(
                ti4.game.persistence.SaveText.of(game),
                env.discord.snapshot(),
                env.gameMessages.snapshot(name),
                AiGameState.snapshot(name),
                lane == null ? null : lane.copy(),
                env.now(),
                serialized(RandomHelper.current()));
    }

    void restore(Snapshot snapshot) {
        Game game = ti4.game.persistence.SaveText.read(snapshot.save());
        GameManager.save(game, "AI self-play restore");
        observedGame = null;
        observedManaged = null;
        env.discord.restore(snapshot.discord());
        env.gameMessages.restore(name, snapshot.gameMessages());
        AiGameState.restore(name, snapshot.aiState());
        lane = snapshot.lane() == null ? null : snapshot.lane().copy();
        env.clock.set(snapshot.clock());
        RandomHelper.useForThisThread((java.util.Random) deserialized(snapshot.random()));
        // The AI's global breaker counts failed presses on the real clock, which no snapshot holds: playouts run back
        // to
        // back would add up one timeline's failures (a lookahead's vetoed horizon press ends each one) until every AI
        // stopped acting.
        AiTickRunner.clearRecentFailures();
    }

    private static byte[] serialized(java.io.Serializable value) {
        try (var bytes = new java.io.ByteArrayOutputStream();
                var out = new java.io.ObjectOutputStream(bytes)) {
            out.writeObject(value);
            out.flush();
            return bytes.toByteArray();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static Object deserialized(byte[] bytes) {
        try (var in = new java.io.ObjectInputStream(new java.io.ByteArrayInputStream(bytes))) {
            return in.readObject();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    // Every save replaces the managed game, so while it is the same instance the file is unchanged and the game
    // loaded for it is still current; this spares the harness a full reload of the save file at every check.
    private Game observed(ManagedGame managed) {
        if (managed == null) return null;
        if (managed != observedManaged || observedGame == null) {
            observedGame = managed.getGame();
            observedManaged = observedGame == null ? null : managed;
        }
        return observedGame;
    }

    void forgetObservedGame() {
        observedGame = null;
        observedManaged = null;
    }

    // Drops what a seat's AI remembers from its own hidden hand (memory, recent choices, last decision inputs), for a
    // determinized lookahead; pressed buttons are kept so old prompts are not pressed again.
    void forgetPrivateHistory(String seatId) {
        if (lane != null) lane.seat(seatId).forgetPrivateHistory();
    }

    // True while a seat's AI has nothing remembered from its own hidden hand; leak tests check this after a
    // determinization.
    boolean remembersNothingPrivate(String seatId) {
        return lane == null || lane.seat(seatId).hasNoPrivateHistory();
    }

    private void saveObserved(Game game, String reason) {
        GameManager.save(game, reason);
        if (game == observedGame) observedManaged = GameManager.getManagedGame(name);
    }

    // An interaction from the game's owner in the actions channel, for engine calls a scenario makes itself.
    GenericInteractionCreateEvent ownerEvent() {
        return setupEvent();
    }

    // One line per round, taken when the next round starts, so the report shows how fast each seat scores.
    private void recordVictoryPoints(Game game) {
        if (game.getRound() <= recordedRound) return;
        if (recordedRound > 0) {
            victoryPointsByRound.add("after round " + recordedRound + ": " + victoryPoints(game));
            pointsAfterRound.add(victoryPoints(game));
            stateAtRoundStart.add(seatState(game));
        }
        recordedRound = game.getRound();
    }

    private static Map<String, Double> seatState(Game game) {
        List<Player> seats = game.getRealPlayers();
        Map<String, Double> state = new LinkedHashMap<>();
        state.put(
                "tactic",
                seats.stream().mapToInt(Player::getTacticalCC).average().orElse(0));
        state.put("fleet", seats.stream().mapToInt(Player::getFleetCC).average().orElse(0));
        state.put(
                "strategy",
                seats.stream().mapToInt(Player::getStrategicCC).average().orElse(0));
        state.put(
                "planets",
                seats.stream()
                        .mapToInt(seat -> seat.getPlanets().size())
                        .average()
                        .orElse(0));
        state.put(
                "techs",
                seats.stream()
                        .mapToInt(seat -> seat.getTechs().size())
                        .average()
                        .orElse(0));
        return state;
    }

    private static Map<Integer, Map<String, Integer>> copyOf(Map<Integer, Map<String, Integer>> counts) {
        synchronized (counts) {
            Map<Integer, Map<String, Integer>> copy = new java.util.TreeMap<>();
            counts.forEach((round, kinds) -> copy.put(round, Map.copyOf(kinds)));
            return copy;
        }
    }

    // Points are listed under the faction a seat ends with, and Firmament may end as Obsidian, so the control half is
    // read back from the seats instead of from the factions they started with.
    private java.util.Set<String> controlSeatsAtEnd(Game game) {
        if (controlSeats.isEmpty()) return java.util.Set.of();
        return game.getRealPlayers().stream()
                .filter(ti4.ai.AiExperiments::isControlSeat)
                .map(Player::getFaction)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    private static Map<String, Integer> victoryPoints(Game game) {
        Map<String, Integer> points = new LinkedHashMap<>();
        for (Player player : game.getRealPlayers()) points.put(player.getFaction(), player.getTotalVictoryPoints());
        return points;
    }

    private List<String> scoreboard(Game game) {
        List<String> lines = new ArrayList<>();
        Map<String, List<String>> scored = game.getScoredPublicObjectives();
        game.getRevealedPublicObjectives().keySet().forEach(id -> {
            PublicObjectiveModel model = Mapper.getPublicObjective(id);
            String title = model == null ? id : model.getName() + " (" + model.getPoints() + ")";
            List<String> scorers = scored.getOrDefault(id, List.of()).stream()
                    .map(userId -> describe(game, userId))
                    .toList();
            lines.add(title + ": " + scorers);
        });
        for (Player player : game.getRealPlayers()) {
            lines.add(player.getFaction() + " secrets scored "
                    + player.getSecretsScored().keySet() + ", held "
                    + player.getSecretsUnscored().size() + ", techs "
                    + player.getTechs().size() + ", planets "
                    + player.getPlanets().size() + ", TG " + player.getTg() + ", action cards "
                    + player.getAcCount() + ", fragments "
                    + player.getFragments().size() + ", laws in play "
                    + game.getLaws().size());
        }
        // Action cards each seat played, with sabotaged ones marked, so a batch shows whether the AI uses its hand.
        for (Player player : game.getRealPlayers()) {
            String playerId = ti4.game.GameStats.getTrackedPlayerId(player);
            List<String> plays = game.getGameStats().getActionCardPlays().stream()
                    .filter(play -> playerId != null && playerId.equals(play.getPlayerId()))
                    .map(play -> play.getActionCard() + " r" + roundOfPlay(game, play)
                            + (play.isCanceled() ? " (sabotaged)" : ""))
                    .toList();
            lines.add(player.getFaction() + " action cards played " + plays);
        }
        // Promissory notes: every seat starts with its own faction note and the five generic ones; notes change hands
        // when one is played or traded.
        for (Player player : game.getRealPlayers()) {
            List<String> own = player.getPromissoryNotes().keySet().stream()
                    .filter(player::ownsPromissoryNote)
                    .sorted()
                    .toList();
            List<String> received = player.getPromissoryNotes().keySet().stream()
                    .filter(note -> !player.ownsPromissoryNote(note))
                    .sorted()
                    .toList();
            lines.add(player.getFaction() + " promissory notes: own in hand " + own + ", received " + received
                    + ", in play area " + player.getPromissoryNotesInPlayArea());
        }
        return lines;
    }

    private static String progressOf(Game game, ManagedGame managed) {
        return managed.getLastModifiedDate() + "|" + game.getRound() + "|" + game.getPhaseOfGame() + "|"
                + game.getActivePlayerID();
    }

    private void printTurnDurations() {
        List<TurnDurations.Turn> turns = turnDurations.finish(env.now());
        synchronized (System.out) {
            TurnDurations.summary(turns).forEach(System.out::println);
        }
    }

    private static void printTurn(TurnDurations.Turn turn) {
        System.out.println(turn.line());
    }

    private long saveBytes() {
        java.io.File save = ti4.helpers.Storage.getGameFile(name + ".txt");
        return save.exists() ? save.length() : 0;
    }

    private Outcome outcome(Ending ending, Game game, int ticks) {
        if (harness != null) harness.finish(saveBytes());
        printTurnDurations();
        if (env.trajectory != null) env.trajectory.finish(ending.name(), seed, game);
        return new Outcome(
                ending,
                game == null ? 0 : game.getRound(),
                game == null ? "" : game.getPhaseOfGame(),
                ticks,
                env.elapsedMillis(),
                game == null ? Map.of() : victoryPoints(game),
                List.copyOf(pointsAfterRound),
                copyOf(env.actionsByRound),
                List.copyOf(stateAtRoundStart),
                game == null ? 0 : game.getRealPlayers().size(),
                tradeSummary(ending, game),
                actionCardSummary(game),
                secretSummary(game),
                env.mecatol.summary(),
                env.expeditions.summary(game),
                env.promissory.summary(game),
                objectives.summary(game),
                fracture.summary(),
                relics.summary(game),
                report(ending, game, ticks),
                (System.nanoTime() - wallStart) / 1_000_000_000L,
                slot,
                controlSeatsAtEnd(game),
                agendaSummary(game),
                FractureTracker.StyxAtEnd.of(game));
    }

    private AgendaTracker.Summary agendaSummary(Game game) {
        printPersonalities(game);
        if (game == null) return AgendaTracker.Summary.NOTHING;
        AgendaTracker.Summary summary = agendas.summary(game, env.now());
        AgendaTracker.lines(summary).forEach(System.out::println);
        return summary;
    }

    // A play is stamped with the round the game was in when it was first seen, which is within one tick of the play.
    private void recordPlayRounds(Game game) {
        int plays = game.getGameStats().getActionCardPlays().size();
        while (playRounds.size() < plays) playRounds.add(game.getRound());
    }

    private int roundOfPlay(Game game, ti4.game.GameStats.ActionCardPlay play) {
        recordPlayRounds(game);
        int index = game.getGameStats().getActionCardPlays().indexOf(play);
        return index < 0 || index >= playRounds.size() ? game.getRound() : playRounds.get(index);
    }

    // A pick is closed with the seat's points once the turn it was made in is over (another seat is active, or the
    // round
    // moved on); at the end of the game every pick still open is closed with the final points.
    private void closeOverrulePicks(Game game, boolean gameOver) {
        synchronized (env.overrulePicks) {
            for (SelfPlayEnvironment.OverrulePick pick : env.overrulePicks) {
                if (pick.pointsAfter >= 0) continue;
                Player seat = game.getPlayerFromColorOrFaction(pick.faction);
                if (seat == null) continue;
                boolean turnOver = gameOver
                        || game.getRound() != pick.round
                        || !seat.getUserID().equals(game.getActivePlayerID());
                if (turnOver) pick.pointsAfter = seat.getTotalVictoryPoints();
            }
        }
    }

    private List<OverruleUse> overruleUses(Game game) {
        if (game == null) return List.of();
        closeOverrulePicks(game, true);
        synchronized (env.overrulePicks) {
            return env.overrulePicks.stream()
                    .map(pick -> new OverruleUse(
                            pick.faction,
                            pick.round,
                            Helper.getSCName(pick.initiative, game),
                            pick.pointsAfter > pick.pointsBefore))
                    .toList();
        }
    }

    private void recordHands(Game game) {
        for (Player player : game.getRealPlayers()) {
            for (String alias : player.getActionCards().keySet()) heldCards.add(player.getFaction() + "|" + alias);
        }
    }

    private ActionCardSummary actionCardSummary(Game game) {
        List<ActionCardUse> uses = new ArrayList<>();
        List<String> heldAtEnd = new ArrayList<>();
        if (game != null) {
            for (Player player : game.getRealPlayers()) {
                String playerId = ti4.game.GameStats.getTrackedPlayerId(player);
                game.getGameStats().getActionCardPlays().stream()
                        .filter(play -> playerId != null && playerId.equals(play.getPlayerId()))
                        .forEach(play -> uses.add(new ActionCardUse(
                                player.getFaction(),
                                play.getActionCard(),
                                roundOfPlay(game, play),
                                play.isCanceled())));
                for (String alias : player.getActionCards().keySet()) heldAtEnd.add(player.getFaction() + "|" + alias);
            }
        }
        if (game != null) recordHands(game);
        return new ActionCardSummary(
                List.copyOf(uses),
                java.util.Set.copyOf(legacySeats),
                java.util.Set.copyOf(heldCards),
                overruleUses(game),
                List.copyOf(heldAtEnd));
    }

    private SecretSummary secretSummary(Game game) {
        if (game == null) return new SecretSummary(0, 0, 0, 0, List.of());
        Map<SecretPhase, Integer> scored = new java.util.EnumMap<>(SecretPhase.class);
        for (Player player : game.getRealPlayers()) {
            for (String secret : player.getSecretsScored().keySet())
                scored.merge(SecretPhase.of(secret), 1, Integer::sum);
        }
        return new SecretSummary(
                scored.getOrDefault(SecretPhase.ACTION, 0),
                scored.getOrDefault(SecretPhase.STATUS, 0),
                scored.getOrDefault(SecretPhase.AGENDA, 0),
                scored.getOrDefault(SecretPhase.UNKNOWN, 0),
                List.copyOf(env.actionSecretRounds.values()));
    }

    private List<SelfPlayEnvironment.TradeRecord> ledger() {
        synchronized (env.tradeLedger) {
            return List.copyOf(env.tradeLedger);
        }
    }

    private TradeSummary tradeSummary(Ending ending, Game game) {
        List<SelfPlayEnvironment.TradeRecord> ledger = ledger();
        int gained = game == null
                ? 0
                : game.getRealPlayers().stream()
                        .mapToInt(player -> flow(ledger, player.getFaction())[0] - flow(ledger, player.getFaction())[1])
                        .sum();
        return new TradeSummary(
                ledger.size(),
                env.pressedHandlers.getOrDefault("sendOffer", 0),
                gained,
                env.settlementsSent.values().stream()
                        .mapToInt(Integer::intValue)
                        .sum(),
                env.settlementsAccepted.values().stream()
                        .mapToInt(Integer::intValue)
                        .sum(),
                invariantViolations(ending, game));
    }

    // Trade goods received, trade goods given and commodities given by one faction through accepted offers; commodities
    // a seat receives arrive as trade goods.
    private static int[] flow(List<SelfPlayEnvironment.TradeRecord> ledger, String faction) {
        int[] flow = new int[3];
        for (SelfPlayEnvironment.TradeRecord trade : ledger) {
            for (String item : trade.items()) {
                java.util.regex.Matcher matcher = ITEM.matcher(item);
                if (!matcher.matches()) continue;
                String type = matcher.group(3);
                int amount = Integer.parseInt(matcher.group(4));
                boolean goods = TRADE_GOODS.equals(type) || COMMODITIES.equals(type);
                if (goods && faction.equals(matcher.group(2))) flow[0] += amount;
                if (TRADE_GOODS.equals(type) && faction.equals(matcher.group(1))) flow[1] += amount;
                if (COMMODITIES.equals(type) && faction.equals(matcher.group(1))) flow[2] += amount;
            }
        }
        return flow;
    }

    // Per seat: commodities, debt both ways, offers by button family, what moved through accepted offers and the Trade
    // settlements it sent as holder; then the latest accepted offers.
    private List<String> fractureLines() {
        FractureTracker.Summary summary = fracture.summary();
        if (!summary.entered()) return List.of();
        List<String> lines = new ArrayList<>();
        String by = summary.spawner().isEmpty() ? "" : " by " + summary.spawner();
        lines.add("entered in round " + summary.enteredRound() + by + ", ingress on " + summary.ingress());
        summary.changes()
                .forEach(change -> lines.add("round " + change.round() + ": " + change.planet() + " "
                        + (change.from().isEmpty() ? "unheld" : change.from()) + " -> "
                        + (change.to().isEmpty() ? "unheld" : change.to())));
        return lines;
    }

    private List<String> tradeLines(Game game) {
        List<SelfPlayEnvironment.TradeRecord> ledger = ledger();
        List<String> lines = new ArrayList<>();
        for (Player player : game.getRealPlayers()) {
            String faction = player.getFaction();
            Map<String, Integer> owes = new java.util.TreeMap<>();
            Map<String, Integer> owed = new java.util.TreeMap<>();
            for (Player other : game.getRealPlayers()) {
                if (other == player) continue;
                if (other.getDebtTokenCount(player.getColor()) > 0) {
                    owes.put(other.getColor(), other.getDebtTokenCount(player.getColor()));
                }
                if (player.getDebtTokenCount(other.getColor()) > 0) {
                    owed.put(other.getColor(), player.getDebtTokenCount(other.getColor()));
                }
            }
            Map<String, Integer> presses;
            synchronized (env.pressesBySeat) {
                presses = Map.copyOf(env.pressesBySeat.getOrDefault(faction, Map.of()));
            }
            long acceptedOffers = ledger.stream()
                    .filter(trade -> trade.from().equals(faction))
                    .count();
            int[] flow = flow(ledger, faction);
            lines.add(faction + " commodities " + player.getCommodities() + "/" + player.getCommoditiesTotal()
                    + ", owes " + owes + ", is owed " + owed
                    + ", offers sent " + presses.getOrDefault("sendOffer", 0) + " (" + acceptedOffers + " accepted)"
                    + ", accepted " + presses.getOrDefault("acceptOffer", 0)
                    + ", rescinded " + presses.getOrDefault("rescindOffer", 0)
                    + ", countered or reset " + presses.getOrDefault("resetOffer", 0)
                    + ", trade goods in " + flow[0] + " out " + flow[1] + ", commodities out " + flow[2]
                    + ", Trade settlements accepted " + env.settlementsAccepted.getOrDefault(faction, 0) + "/"
                    + env.settlementsSent.getOrDefault(faction, 0));
        }
        ledger.stream()
                .skip(Math.max(0, ledger.size() - 15))
                .forEach(trade -> lines.add(
                        "round " + trade.round() + ": " + trade.from() + " -> " + trade.to() + " " + trade.items()));
        return lines;
    }

    // Every promissory note that changed hands or was played, then the notes received and still unplayed.
    private List<String> promissoryLines(Game game) {
        PromissoryTracker.Summary summary = env.promissory.summary(game);
        List<String> lines = new ArrayList<>();
        for (PromissoryTracker.Transfer transfer : summary.transfers()) {
            String whose = transfer.givenByOwner() ? "" : " (" + transfer.owner() + "'s)";
            lines.add("round " + transfer.round() + ": " + transfer.from() + " gave " + transfer.note() + whose + " to "
                    + transfer.to());
        }
        for (PromissoryTracker.Play play : summary.plays()) {
            String whose = play.own() ? " (own)" : " (" + play.owner() + "'s)";
            lines.add("round " + play.round() + ": " + play.player() + " played " + play.note() + whose);
        }
        lines.add("received and unplayed at the end: " + summary.receivedUnplayed());
        lines.add("never left their owner: " + summary.neverLeftOwner().size() + " of "
                + summary.ownedNotes().size());
        return lines;
    }

    private List<String> invariantViolations(Ending ending, Game game) {
        List<String> violations = new ArrayList<>();
        if (game == null) return violations;
        for (Player player : game.getRealPlayers()) {
            if (player.getTg() < 0 || player.getCommodities() < 0) {
                violations.add("negative stock: " + player.getFaction() + " TG " + player.getTg() + ", commodities "
                        + player.getCommodities());
            }
            if (!player.getTransactionItems().isEmpty()) {
                violations.add("transaction items left: " + player.getFaction() + " " + player.getTransactionItems());
            }
            if (!ti4.ai.AiSeats.isAiSeat(player)) continue;
            for (Player creditor : game.getRealPlayers()) {
                if (creditor.getDebtTokenCount(player.getColor()) > AI_DEBT_CAP) {
                    violations.add("debt over the cap: " + player.getFaction() + " owes " + creditor.getFaction() + " "
                            + creditor.getDebtTokenCount(player.getColor()));
                }
            }
        }
        boolean stuck = ending == Ending.LOOPED || ending == Ending.STALLED;
        if (stuck && env.lastDecisionReason.startsWith(SelfPlayEnvironment.TRADE_PREFIX)) {
            violations.add("ended " + ending + " on a trade decision: " + env.lastDecisionReason);
        }
        return violations;
    }

    private List<String> invariantLines(Ending ending, Game game) {
        List<String> violations = invariantViolations(ending, game);
        if (violations.isEmpty()) return List.of("TRADE_INVARIANT ok");
        return violations.stream()
                .map(violation -> "TRADE_INVARIANT violated: " + violation)
                .toList();
    }

    String report(Ending ending, Game game, int ticks) {
        StringBuilder report = new StringBuilder();
        report.append("=== AI self-play ")
                .append(ending)
                .append(" (seed ")
                .append(seed)
                .append(')')
                .append(" after ")
                .append(ticks)
                .append(" ticks, ")
                .append(env.elapsedMillis() / 60_000)
                .append(" virtual minutes ===\n");
        if (game == null) {
            report.append("Registered: ")
                    .append(GameManager.isValid(name))
                    .append(", managed: ")
                    .append(GameManager.getManagedGame(name) != null)
                    .append(", file: ")
                    .append(ti4.helpers.Storage.getGameFile(name + ".txt"))
                    .append(" exists ")
                    .append(ti4.helpers.Storage.getGameFile(name + ".txt").exists())
                    .append('\n');
            appendTail(report, "Bot warnings and errors", interesting(env.botProblems), 40);
            appendTail(report, "AI fallbacks", env.fallbacks, 25);
            return report.toString();
        }
        report.append("Round ")
                .append(game.getRound())
                .append(", phase ")
                .append(game.getPhaseOfGame())
                .append(", active ")
                .append(describe(game, game.getActivePlayerID()))
                .append('\n');
        for (Player player : game.getRealPlayers()) {
            report.append("  ")
                    .append(player.getFaction())
                    .append(" (")
                    .append(player.getColor())
                    .append(") VP ")
                    .append(player.getTotalVictoryPoints())
                    .append(", SCs ")
                    .append(player.getSCs())
                    .append(", tactics ")
                    .append(player.getTacticalCC())
                    .append(", passed ")
                    .append(player.isPassed())
                    .append('\n');
        }
        appendTail(report, "Victory points by round", victoryPointsByRound, 20);
        appendTail(report, "Scoreboard", scoreboard(game), 40);
        appendTail(report, "Fracture", fractureLines(), 30);
        appendTail(report, "Trading", tradeLines(game), 30);
        appendTail(report, "Trade invariants", invariantLines(ending, game), 20);
        appendTail(report, "Promissory note moves", promissoryLines(game), 30);
        if (lane != null) appendTail(report, "Thinking", lane.thinking().lines(60, 5), 70);
        if (lane != null && !lane.lastAbort().isEmpty()) {
            appendTail(report, "Last thinking abort", List.of(lane.lastAbort()), 1);
        }
        report.append("Press outcomes: ").append(env.pressOutcomes).append('\n');
        report.append("Pressed handlers: ").append(env.pressedHandlers).append('\n');
        appendTail(
                report,
                "Decisions by reason",
                env.decisionReasons.entrySet().stream()
                        .map(entry -> entry.getValue() + " x " + entry.getKey())
                        .toList(),
                Integer.MAX_VALUE);
        report.append("Missing Spring beans: ").append(env.missingBeans).append('\n');
        appendTail(report, "Circuit breaker", env.circuitBreakerReasons, 10);
        appendTail(report, "Bot warnings and errors", interesting(env.botProblems), 25);
        appendTail(report, "AI fallbacks", env.fallbacks, 25);
        appendTail(report, "Fake Discord action failures", env.discord.actionFailures(), 15);
        appendTail(report, "Fake Discord callback failures", env.discord.callbackFailures(), 15);
        appendTail(report, "Unsupported JDA calls (distinct)", distinct(env.discord.unsupportedCalls()), 30);
        if (!env.idleOnTurn.isEmpty()) appendTail(report, "Idle on its turn", env.idleOnTurn, 200);
        if (!env.watched.isEmpty()) {
            appendTail(report, "Watched trace", env.watched, 400);
            report.append("Full watched trace: ").append(writeWatchedTrace()).append('\n');
        }
        if (SelfPlayEnvironment.WATCH != null) {
            appendTail(
                    report,
                    "Watched messages",
                    env.discord.allMessages().stream()
                            .map(FakeMessage::toString)
                            .filter(text ->
                                    SelfPlayEnvironment.WATCH.matcher(text).find())
                            .toList(),
                    200);
        }
        appendTail(report, "AI trace", env.traceLines(), 80);
        FakeChannel main = env.discord.channel(actions.getIdLong());
        appendTail(
                report,
                "Main channel",
                main.liveMessages().stream().map(FakeMessage::toString).toList(),
                25);
        List<FakeChannel> combats = main.threads().stream()
                .filter(thread -> thread.name().contains("-vs-"))
                .sorted(java.util.Comparator.comparingLong(FakeChannel::latestMessageId)
                        .reversed())
                .limit(3)
                .toList();
        for (FakeChannel thread : combats) {
            List<FakeMessage> messages = thread.liveMessages();
            if (messages.isEmpty()) continue;
            appendTail(
                    report,
                    "Combat thread " + thread.name(),
                    messages.stream().map(FakeMessage::toString).toList(),
                    20);
        }
        for (Player player : game.getRealPlayers()) {
            FakeChannel thread = env.discord.channel(player.getCardsInfoThreadID());
            if (thread == null) continue;
            appendTail(
                    report,
                    player.getFaction() + " private thread",
                    thread.liveMessages().stream()
                            .filter(message -> !message.buttons().isEmpty())
                            .map(FakeMessage::toString)
                            .toList(),
                    5);
        }
        return report.toString();
    }

    private static String describe(Game game, String userId) {
        Player player = userId == null ? null : game.getPlayer(userId);
        return player == null ? "nobody" : player.getFaction();
    }

    private static List<String> interesting(List<String> problems) {
        return problems.stream()
                .filter(problem -> !problem.contains("Bad Buttons detected and sanitized"))
                .toList();
    }

    private static List<String> distinct(List<String> lines) {
        return lines.stream().distinct().toList();
    }

    // The report keeps only the tail of the watched trace; the whole game's trace goes to a file beside the build
    // output.
    private String writeWatchedTrace() {
        java.nio.file.Path file = java.nio.file.Path.of("target", "selfplay-watched", label + ".log");
        try {
            java.nio.file.Files.createDirectories(file.getParent());
            synchronized (env) {
                java.nio.file.Files.write(file, env.watched);
            }
            return file.toAbsolutePath().toString();
        } catch (java.io.IOException e) {
            return "not written (" + e.getMessage() + ")";
        }
    }

    private static void appendTail(StringBuilder report, String title, List<String> lines, int count) {
        report.append("--- ").append(title).append(" (").append(lines.size()).append(") ---\n");
        for (int i = Math.max(0, lines.size() - count); i < lines.size(); i++) {
            report.append("  ").append(lines.get(i)).append('\n');
        }
    }

    static String ownerId() {
        return OWNER_ID;
    }

    private Member owner() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(OWNER_ID);
        when(user.getIdLong()).thenReturn(Long.parseLong(OWNER_ID));
        when(user.getName()).thenReturn("owner");
        when(user.getEffectiveName()).thenReturn("Owner");
        when(user.getAsMention()).thenReturn("<@" + OWNER_ID + ">");
        Member member = mock(Member.class);
        when(member.getId()).thenReturn(OWNER_ID);
        when(member.getIdLong()).thenReturn(Long.parseLong(OWNER_ID));
        when(member.getEffectiveName()).thenReturn("Owner");
        when(member.getUser()).thenReturn(user);
        when(member.getGuild()).thenReturn(env.discord.guild());
        return member;
    }

    private GenericInteractionCreateEvent setupEvent() {
        Member owner = owner();
        User ownerUser = owner.getUser();
        GenericInteractionCreateEvent event = mock(GenericInteractionCreateEvent.class);
        when(event.getMessageChannel()).thenReturn((MessageChannelUnion) actions);
        when(event.getChannel()).thenReturn((net.dv8tion.jda.api.entities.channel.unions.GuildChannelUnion) actions);
        when(event.getUser()).thenReturn(ownerUser);
        when(event.getMember()).thenReturn(owner);
        when(event.getGuild()).thenReturn(env.discord.guild());
        when(event.getJDA()).thenReturn(env.discord.jda());
        return event;
    }
}
