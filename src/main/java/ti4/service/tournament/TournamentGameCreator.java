package ti4.service.tournament;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeoutException;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import ti4.executors.CircuitBreaker;
import ti4.executors.ExecutionLockManager;
import ti4.executors.ExecutionLockType;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.fow.CreateFoWGameService;
import ti4.service.game.CreateGameService;
import ti4.service.tournament.panel.TournamentPanel;
import ti4.service.tournament.setup.TournamentSetupApplier;
import ti4.service.tournament.setup.TournamentSetupGame;
import ti4.spring.service.statistics.matchmaking.queue.MatchmakerService;
import ti4.spring.service.tournament.Tournament;
import ti4.spring.service.tournament.TournamentEntry;
import ti4.spring.service.tournament.TournamentService;
import ti4.spring.service.tournament.TournamentStatus;

@UtilityClass
public class TournamentGameCreator {

    static final int CHANNEL_NAME_LIMIT = 100;
    private static final int TIGL_PREFIX_ROOM = 5;
    private static final long GAME_SPACING_MILLIS = 120_000;
    private static final long THROTTLED_GAME_SPACING_MILLIS = 600_000;
    private static final int WARN_AFTER_SECONDS = 4 * 3600;
    private static final int CATEGORY_CHANNEL_LIMIT = 50;
    private static final int CHANNELS_PER_GAME = 2;
    private static final TournamentJobGuard<Long> RUNNING = new TournamentJobGuard<>();

    public record Preflight(
            int groupCount,
            int pendingGames,
            Map<Integer, List<String>> missingFromHostByGroup,
            List<Integer> groupsWithoutGameMaster,
            List<Integer> groupsWhereGameMasterPlays,
            List<String> takenNames,
            String capacityProblem) {

        public boolean hasMissingPlayers() {
            return !missingFromHostByGroup.isEmpty();
        }
    }

    private record Step(String gameName, String skipped, String failure, boolean discordThrottled) {

        static Step created(String gameName) {
            return new Step(gameName, null, null, false);
        }

        static Step createdWhileThrottled(String gameName) {
            return new Step(gameName, null, null, true);
        }

        static Step skip(String reason) {
            return new Step(null, reason, null, false);
        }

        static Step fail(String reason) {
            return new Step(null, null, reason, false);
        }
    }

    public static boolean isRunning(long tournamentId) {
        return RUNNING.isRunning(tournamentId);
    }

    public static Preflight preflight(Tournament tournament, List<TournamentEntry> entries) {
        Map<Integer, List<TournamentEntry>> groups = TournamentService.groups(entries);
        Guild guild = TournamentDiscord.hostGuild(tournament);
        Map<Integer, String> gameMasters = TournamentService.gameMastersByGroup(tournament);
        Map<Integer, List<String>> missing = new TreeMap<>();
        List<Integer> withoutGameMaster = new ArrayList<>();
        List<Integer> gameMasterPlays = new ArrayList<>();
        List<String> takenNames = new ArrayList<>();
        boolean customNames = TournamentGameNames.usesCustomNames(tournament);
        int pending = 0;
        for (Map.Entry<Integer, List<TournamentEntry>> group : groups.entrySet()) {
            if (group.getValue().getFirst().getGameName() != null) continue;
            pending++;
            if (customNames) {
                String name = TournamentGameNames.customName(tournament, group.getKey());
                if (TournamentGameNames.isTaken(name)
                        && !TournamentLeftovers.isLeftover(tournament, name, group.getValue())) {
                    takenNames.add(name);
                }
            }
            List<String> absent = new ArrayList<>();
            for (TournamentEntry entry : group.getValue()) {
                if (TournamentDiscord.member(guild, entry.getUserId()) == null) absent.add(entry.getUserId());
            }
            String gm = gameMasters.get(group.getKey());
            if (tournament.isFogMode()) {
                if (gm == null) withoutGameMaster.add(group.getKey());
                else if (playsIn(group.getValue(), gm)) gameMasterPlays.add(group.getKey());
                else if (TournamentDiscord.member(guild, gm) == null) absent.add(gm);
            }
            if (!absent.isEmpty()) missing.put(group.getKey(), absent);
        }
        return new Preflight(
                groups.size(),
                pending,
                missing,
                withoutGameMaster,
                gameMasterPlays,
                takenNames,
                capacityProblem(tournament, guild, pending));
    }

    public static boolean playsIn(List<TournamentEntry> members, String userId) {
        return members.stream().anyMatch(entry -> entry.getUserId().equals(userId));
    }

    private static String capacityProblem(Tournament tournament, Guild guild, int pendingGames) {
        if (guild == null) return "The host server can't be found. Pick another one in Settings.";
        if (pendingGames == 0 || tournament.isFogMode()) return null;
        int capacity = CreateGameService.getServerCapacityForNewGames(guild);
        if (capacity >= pendingGames) return null;
        return "**" + guild.getName() + "** only has room for about " + capacity + " more games, but " + pendingGames
                + " are needed. Pick another server in Settings.";
    }

    public static String start(Tournament tournament, String startedBy) {
        if (!CreateGameService.isGameCreationAllowed()) {
            return "Admins have temporarily turned off game creation.";
        }
        if (CircuitBreaker.isOpen()) return "The bot is pausing work after repeated errors. Try again later.";
        long id = tournament.getId();
        if (!RUNNING.submit(id, "Tournament game creation " + id, WARN_AFTER_SECONDS, () -> run(id, startedBy))) {
            return "Games are already being created.";
        }
        return null;
    }

    private static void run(long id, String startedBy) {
        TournamentService service = TournamentService.getBean();
        Tournament tournament = service.find(id).orElse(null);
        if (tournament == null) return;
        Guild guild = TournamentDiscord.hostGuild(tournament);
        GuildMessageChannel reportChannel = TournamentDiscord.channel(tournament.getPanelChannelId());
        if (guild == null || reportChannel == null) {
            TournamentPanel.refresh(id, "The host server or the panel channel can't be found.");
            return;
        }
        if (!service.beginCreating(id)) {
            TournamentPanel.refresh(id, "Approve the groups before creating games.");
            return;
        }
        tournament = service.find(id).orElse(tournament);
        TournamentSignupPosts.refreshNow(id);

        List<String> created = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        String failure = null;
        try {
            Map<Integer, List<TournamentEntry>> groups = TournamentService.groups(service.entries(id));
            List<Map.Entry<Integer, List<TournamentEntry>>> pending = groups.entrySet().stream()
                    .filter(group -> group.getValue().getFirst().getGameName() == null)
                    .toList();
            for (int i = 0; i < pending.size(); i++) {
                Map.Entry<Integer, List<TournamentEntry>> group = pending.get(i);
                boolean last = i == pending.size() - 1;
                long stepStart = System.currentTimeMillis();
                Step step =
                        createOne(tournament, guild, reportChannel, group.getKey(), group.getValue(), groups.size());
                if (step.failure() != null) {
                    failure = "Group " + group.getKey() + ": " + step.failure();
                    break;
                }
                if (step.skipped() != null) {
                    skipped.add("Group " + group.getKey() + ": " + step.skipped());
                    continue;
                }
                created.add(step.gameName());
                long spacing = step.discordThrottled() ? THROTTLED_GAME_SPACING_MILLIS : GAME_SPACING_MILLIS;
                String progress = "Creating games… " + created.size() + " done, latest **" + step.gameName() + "**.";
                if (last) {
                    TournamentPanel.refresh(id, progress);
                    continue;
                }
                TournamentPanel.refresh(
                        id,
                        progress + " Games are spaced out to stay under Discord's rate limits; next one in about "
                                + spacing / 60_000 + " minutes.");
                if (!TournamentPacing.waitAtLeast(System.currentTimeMillis() - stepStart, spacing)) {
                    failure = Thread.interrupted()
                            ? "The bot is shutting down or restarting."
                            : "Paused because the bot is under load.";
                    break;
                }
            }
        } catch (Exception e) {
            BotLogger.error("Tournament game creation failed for tournament " + id, e);
            failure = "Unexpected error: " + e.getMessage();
        } finally {
            if (failure != null) notifyStopped(startedBy, failure, created.size(), reportChannel);
            finish(id, created, skipped, failure, reportChannel);
        }
    }

    private static void notifyStopped(String startedBy, String failure, int created, GuildMessageChannel channel) {
        MessageHelper.sendMessageToChannel(
                channel,
                "<@" + startedBy + "> Tournament game creation stopped after " + created + " new game(s).\n"
                        + "Reason: " + failure + "\nPress **Create** on the panel again to continue.");
    }

    private static void finish(
            long id, List<String> created, List<String> skipped, String failure, GuildMessageChannel reportChannel) {
        TournamentService service = TournamentService.getBean();
        Tournament tournament = service.finishCreating(id).orElse(null);
        List<TournamentEntry> entries = service.entries(id);
        boolean allCreated = tournament != null && tournament.getStatus() == TournamentStatus.CREATED;
        List<String> lines = new ArrayList<>();
        lines.add("Created " + created.size() + " game(s)"
                + (created.isEmpty() ? "." : ": " + String.join(", ", created)));
        if (!skipped.isEmpty()) lines.add("Skipped:\n" + String.join("\n", skipped));
        if (failure != null) lines.add("Stopped: " + failure + "\nPress Create again to continue.");
        if (allCreated) lines.add("All games are created.");
        else if (tournament != null && tournament.getStatus() == TournamentStatus.CREATING) {
            lines.add("Groups with a game are locked. You can still swap or replace players in the other groups.");
        }
        TournamentPanel.refresh(id, String.join("\n", lines));
        TournamentSignupPosts.refreshNow(id);
        if (tournament == null || created.isEmpty()) return;
        if (tournament.isFogMode() && TournamentDiscord.isPublic(reportChannel)) {
            MessageHelper.sendMessageToChannel(
                    reportChannel,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.tournamentGameCreator.rosterIsnTPostedBecause"),
                                    Lang.forChannel(reportChannel),
                                    null));
            return;
        }
        TournamentRoster.post(tournament, entries, reportChannel);
    }

    private static Step createOne(
            Tournament tournament,
            Guild guild,
            GuildMessageChannel reportChannel,
            int group,
            List<TournamentEntry> members,
            int groupCount) {
        Step step = tournament.isFogMode()
                ? createFog(tournament, guild, reportChannel, group, members)
                : createNormal(tournament, guild, reportChannel, group, members, groupCount);
        if (step.gameName() != null) {
            members.forEach(member -> MatchmakerService.get().leaveQueue(member.getUserId()));
        }
        return step;
    }

    static String funName(Tournament tournament, int group, int maxLength) {
        String number = " " + String.format("%02d", group);
        String title = tournament.getSeriesName() + " " + tournament.getRoundLabel();
        return StringUtils.left(title, Math.max(0, maxLength - number.length())).strip() + number;
    }

    static String failureReason(Throwable error) {
        if (ExceptionUtils.indexOfType(error, TimeoutException.class) >= 0) {
            return "Discord did not answer in time (rate limit)";
        }
        Throwable root = ExceptionUtils.getRootCause(error);
        return StringUtils.defaultIfBlank(root.getMessage(), root.getClass().getSimpleName());
    }

    private static void recordGame(Tournament tournament, int group, String gameName) {
        TournamentService.getBean().markGameCreated(tournament.getId(), group, gameName);
    }

    private static Step createNormal(
            Tournament tournament,
            Guild guild,
            GuildMessageChannel reportChannel,
            int group,
            List<TournamentEntry> entries,
            int groupCount) {
        List<Member> members = new ArrayList<>();
        for (TournamentEntry entry : entries) {
            Member member = TournamentDiscord.anyMember(guild, entry.getUserId());
            if (member == null) {
                return Step.skip(
                        TournamentDiscord.userName(entry.getUserId()) + " isn't on any server the bot can see.");
            }
            members.add(member);
        }
        boolean customName = TournamentGameNames.usesCustomNames(tournament);
        String gameName =
                customName ? TournamentGameNames.customName(tournament, group) : CreateGameService.getNextPbdGameName();
        if (customName && TournamentGameNames.isTaken(gameName)) {
            if (!TournamentLeftovers.isLeftover(tournament, gameName, entries)) {
                return Step.skip("the name **" + gameName + "** is already used by a game or role.");
            }
            TournamentLeftovers.remove(guild, gameName);
            MessageHelper.sendMessageToChannel(
                    reportChannel,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.tournamentGameCreator.removedUnfinishedLeftByEarlier")
                                            .with("gameName", String.valueOf(gameName)),
                                    Lang.forChannel(reportChannel),
                                    null));
        }
        String funName = funName(tournament, group, CHANNEL_NAME_LIMIT - gameName.length() - 1 - TIGL_PREFIX_ROOM);
        Category category = category(tournament, guild, group, groupCount);
        Game source = TournamentSetupApplier.copyableSource(tournament);
        boolean copySetup = source != null;
        Game game;
        try {
            game = CreateGameService.createTournamentGameChannels(
                    members, reportChannel, funName, gameName, members.getFirst(), category, !copySetup);
        } catch (Exception e) {
            BotLogger.error("Could not create tournament game " + gameName, e);
            return Step.fail("Creating **" + gameName + "** failed: " + failureReason(e)
                    + ". Wait a few minutes before pressing Create again.");
        }
        if (game == null) {
            resetPbdNumber(gameName);
            return Step.fail("Could not create **" + gameName + "**. Check the server and category capacity.");
        }
        recordGame(tournament, group, gameName);
        Game created = game;
        List<String> setupProblems = new ArrayList<>();
        try {
            ExecutionLockManager.wrapWithLockAndRelease(gameName, ExecutionLockType.WRITE, () -> {
                        if (copySetup) setupProblems.addAll(TournamentSetupApplier.applyToNewGame(source, created));
                        TournamentSetupOptions.applyAll(created, TournamentService.gameSetup(tournament));
                        GameManager.save(created, "Tournament game created");
                    })
                    .run();
        } catch (RuntimeException e) {
            BotLogger.error("Could not finish the setup of tournament game " + gameName, e);
            setupProblems.add("The setup could not be finished: " + e.getMessage()
                    + ". Use **Apply game setup to all games** or set it up by hand.");
        }
        if (!setupProblems.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    reportChannel,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.tournamentGameCreator.setupNotes")
                                            .with("gameName", String.valueOf(gameName))
                                            .with("setupProblems", String.join("\n", setupProblems)),
                                    Lang.of(game),
                                    game));
        }
        return lacksCardsInfoThreads(created) ? Step.createdWhileThrottled(gameName) : Step.created(gameName);
    }

    private static boolean lacksCardsInfoThreads(Game game) {
        return game.getPlayers().values().stream()
                .filter(player -> !player.isNpc() && !player.isDummy())
                .map(Player::getCardsInfoThreadID)
                .anyMatch(id -> StringUtils.isBlank(id) || "null".equals(id));
    }

    private static Step createFog(
            Tournament tournament,
            Guild guild,
            GuildMessageChannel reportChannel,
            int group,
            List<TournamentEntry> entries) {
        List<Member> members = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (TournamentEntry entry : entries) {
            Member member = TournamentDiscord.member(guild, entry.getUserId());
            if (member == null) missing.add(TournamentDiscord.userName(entry.getUserId()));
            else members.add(member);
        }
        String gameMasterId = TournamentService.gameMastersByGroup(tournament).get(group);
        if (gameMasterId == null) return Step.skip("no GM assigned.");
        if (playsIn(entries, gameMasterId)) {
            return Step.skip(
                    "the GM " + TournamentDiscord.userName(gameMasterId) + " plays in this group. Set another GM.");
        }
        Member gameMaster = TournamentDiscord.member(guild, gameMasterId);
        if (gameMaster == null) missing.add(TournamentDiscord.userName(gameMasterId) + " (GM)");
        if (!missing.isEmpty()) {
            return Step.skip("not on **" + guild.getName() + "** yet: " + String.join(", ", missing));
        }
        if (!CreateFoWGameService.serverCanHostNewGame(guild, members.size() + 1)) {
            return Step.fail("**" + guild.getName() + "** is full.");
        }
        String gameName = CreateFoWGameService.getNextFOWGameName();
        CreateFoWGameService.executeCreateFoWGame(
                guild, gameName, funName(tournament, group, CHANNEL_NAME_LIMIT), gameMaster, members, reportChannel);
        recordGame(tournament, group, gameName);
        try {
            String problem = applySetup(tournament, gameName);
            if (problem != null)
                MessageHelper.sendMessageToChannel(
                        reportChannel,
                        Texts.getBean()
                                .render(
                                        Msg.of("common.tournamentGameCreator.setupNotesByProblem")
                                                .with("problem", String.valueOf(problem)),
                                        Lang.forChannel(reportChannel),
                                        null));
        } catch (RuntimeException e) {
            BotLogger.error("Could not finish the setup of tournament game " + gameName, e);
            MessageHelper.sendMessageToChannel(
                    reportChannel,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.tournamentGameCreator.setupNotesSetupCouldNot")
                                            .with("gameName", String.valueOf(gameName)),
                                    Lang.forChannel(reportChannel),
                                    null));
        }
        return Step.created(gameName);
    }

    public static boolean hasAnySetup(Tournament tournament) {
        return TournamentSetupApplier.hasSource(tournament)
                || !TournamentSetupOptions.all().isEmpty();
    }

    public static String applySetup(Tournament tournament, String gameName) {
        if (!hasAnySetup(tournament)) return null;
        if (!GameManager.isValid(gameName)) return gameName + " no longer exists.";
        Game source = TournamentSetupApplier.copyableSource(tournament);
        boolean copySetup = source != null;
        Map<String, String> values = TournamentService.gameSetup(tournament);
        List<String> problems = new ArrayList<>();
        ExecutionLockManager.wrapWithLockAndRelease(gameName, ExecutionLockType.WRITE, () -> {
                    Game game = GameManager.getManagedGame(gameName).getGame();
                    if (copySetup && TournamentSetupGame.dealtOrDrafted(game)) {
                        problems.add(gameName + " skipped: its draft or dealing has started.");
                        return;
                    }
                    if (copySetup) problems.addAll(TournamentSetupApplier.applyToNewGame(source, game));
                    TournamentSetupOptions.applyAll(game, values);
                    GameManager.save(game, "Tournament game setup");
                })
                .run();
        return problems.isEmpty() ? null : gameName + ": " + String.join(" ", problems);
    }

    private static Category category(Tournament tournament, Guild guild, int group, int groupCount) {
        int perCategory = Math.max(1, tournament.getGamesPerCategory());
        int from = ((group - 1) / perCategory) * perCategory + 1;
        int to = Math.min(from + perCategory - 1, groupCount);
        String block = tournament.getSeriesName() + " " + tournament.getRoundLabel() + " " + from + "-";
        return guild.getCategories().stream()
                .filter(category -> category.getName().regionMatches(true, 0, block, 0, block.length()))
                .filter(category -> category.getChannels().size() + CHANNELS_PER_GAME <= CATEGORY_CHANNEL_LIMIT)
                .findFirst()
                .orElseGet(() -> TournamentDiscord.category(guild, StringUtils.left(block + to, 100)));
    }

    private static void resetPbdNumber(String gameName) {
        String number = gameName.startsWith("pbd") ? gameName.substring(3) : "";
        if (StringUtils.isNumeric(number)) GameManager.resetLatestPbdNumberFrom(Integer.parseInt(number));
    }
}
