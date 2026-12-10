package ti4.service.tournament.panel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.section.Section;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.collections4.ListUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.GuardedBy;
import ti4.game.Game;
import ti4.game.persistence.GameManager;
import ti4.helpers.DisplayType;
import ti4.image.map.MapRenderPipeline;
import ti4.message.MessageHelper;
import ti4.message.componentsV2.PanelIds;
import ti4.message.componentsV2.PanelView;
import ti4.service.tournament.TournamentDiscord;
import ti4.service.tournament.TournamentGameSnapshot;
import ti4.service.tournament.TournamentGameSnapshot.Seat;
import ti4.service.tournament.TournamentStats;
import ti4.service.tournament.panel.TournamentPanel.Context;
import ti4.spring.service.tournament.Tournament;
import ti4.spring.service.tournament.TournamentEntry;
import ti4.spring.service.tournament.TournamentService;

@GuardedBy(TournamentPanelGuard.class)
final class TournamentPanelDuring {

    private static final String MAP = "trnMap_";
    private static final String DETAILS = "trnDetails_";
    private static final String STATS = "trnStats_";
    private static final int GAMES_PER_PAGE = 5;
    private static final int BODY_BUDGET = 3200;

    private TournamentPanelDuring() {}

    static boolean hasGames(List<TournamentEntry> entries) {
        return !gameNamesByGroup(entries).isEmpty();
    }

    static Map<Integer, String> gameNamesByGroup(List<TournamentEntry> entries) {
        Map<Integer, String> games = new LinkedHashMap<>();
        TournamentService.groups(entries).forEach((group, members) -> {
            String gameName = members.getFirst().getGameName();
            if (gameName != null) games.put(group, gameName);
        });
        return games;
    }

    static PanelView view(Context context) {
        Tournament tournament = context.tournament();
        long id = context.id();
        Map<Integer, String> games = gameNamesByGroup(context.entries());
        List<ActionRow> controls = List.of(ActionRow.of(Buttons.blue(STATS + id, "Stats")));
        if (games.isEmpty()) {
            return PanelView.of(List.of(TextDisplay.of("No games have been created yet.")), controls);
        }
        List<List<Integer>> pages = ListUtils.partition(new ArrayList<>(games.keySet()), GAMES_PER_PAGE);
        int page = Math.clamp(context.page(), 0, pages.size() - 1);
        Map<Integer, String> pageGames = new LinkedHashMap<>();
        pages.get(page).forEach(group -> pageGames.put(group, games.get(group)));
        List<TournamentGameSnapshot> snapshots = TournamentGameSnapshot.load(pageGames, false);

        List<ContainerChildComponent> body = new ArrayList<>();
        body.add(TextDisplay.of("-# Games " + (page * GAMES_PER_PAGE + 1) + "–"
                + (page * GAMES_PER_PAGE + pageGames.size()) + " of " + games.size()
                + ". Loaded when you open this page."));
        boolean withEconomy = fitsWithEconomy(snapshots, tournament.isFogMode());
        for (TournamentGameSnapshot snapshot : snapshots) {
            body.add(gameSection(id, snapshot, tournament.isFogMode(), withEconomy));
        }
        if (snapshots.size() < pageGames.size()) {
            body.add(TextDisplay.of("-# " + (pageGames.size() - snapshots.size()) + " game(s) could not be loaded."));
        }
        return PanelView.of(body, controls).withPages(pages.size());
    }

    private static boolean fitsWithEconomy(List<TournamentGameSnapshot> snapshots, boolean fog) {
        if (fog) return true;
        int length = snapshots.stream()
                .mapToInt(snapshot -> fullBlock(snapshot, true).length())
                .sum();
        return length <= BODY_BUDGET;
    }

    private static Section gameSection(long id, TournamentGameSnapshot snapshot, boolean fog, boolean withEconomy) {
        if (fog) {
            return Section.of(
                    Buttons.gray(PanelIds.of(DETAILS, id, snapshot.gameName()), "Details"),
                    TextDisplay.of(titleLine(snapshot, false)));
        }
        return Section.of(mapButton(id, snapshot.gameName()), TextDisplay.of(fullBlock(snapshot, withEconomy)));
    }

    private static Button mapButton(long id, String gameName) {
        return Buttons.gray(PanelIds.of(MAP, id, gameName), "Map");
    }

    static String fullBlock(TournamentGameSnapshot snapshot, boolean withEconomy) {
        StringBuilder block = new StringBuilder(titleLine(snapshot, true));
        snapshot.seats().stream()
                .sorted(Comparator.comparingInt(Seat::victoryPoints).reversed())
                .forEach(seat -> block.append('\n').append(seatLine(snapshot, seat, withEconomy)));
        return block.toString();
    }

    private static String titleLine(TournamentGameSnapshot snapshot, boolean namePlayers) {
        String title = "**Group " + snapshot.group() + "** · " + snapshot.link() + " · R" + snapshot.round() + " · "
                + snapshot.phaseLabel();
        if (snapshot.ended()) {
            return title
                    + (namePlayers && !snapshot.winnerUserIds().isEmpty()
                            ? " · 🏁 won by "
                                    + String.join(" & ", TournamentDiscord.userNames(snapshot.winnerUserIds()))
                            : " · 🏁");
        }
        if (snapshot.activeUserId() == null || snapshot.onTurnMillis() == 0) return title;
        String who = namePlayers ? TournamentDiscord.userName(snapshot.activeUserId()) + " " : "";
        return title + " · ⏳ " + who + "on turn " + TournamentGameSnapshot.duration(snapshot.onTurnMillis());
    }

    private static String seatLine(TournamentGameSnapshot snapshot, Seat seat, boolean withEconomy) {
        String line = seat.factionEmoji() + " " + seat.name() + " · **" + seat.victoryPoints() + "**/"
                + snapshot.vpGoal() + " VP";
        if (!withEconomy) return line;
        return line + " · " + seat.resources() + "r " + seat.influence() + "i · " + seat.planets() + " planets · "
                + seat.tradeGoods() + " tg · " + seat.commandTokens() + " CC";
    }

    @ButtonHandler(value = DETAILS, save = false)
    static void details(ButtonInteractionEvent event, String buttonID) {
        long id = PanelIds.key(buttonID, DETAILS);
        String gameName = PanelIds.arg(buttonID, DETAILS);
        Integer group = groupOf(id, gameName);
        if (group == null) {
            TournamentDiscord.ephemeral(event, gameName + " is not a game of this tournament.");
            return;
        }
        List<TournamentGameSnapshot> snapshot = TournamentGameSnapshot.load(Map.of(group, gameName), false);
        if (snapshot.isEmpty()) {
            TournamentDiscord.ephemeral(event, "Couldn't load " + gameName + ".");
            return;
        }
        TournamentDiscord.ephemeralWithComponents(
                event, fullBlock(snapshot.getFirst(), true), List.of(ActionRow.of(mapButton(id, gameName))));
    }

    @ButtonHandler(value = MAP, save = false)
    static void map(ButtonInteractionEvent event, String buttonID) {
        long id = PanelIds.key(buttonID, MAP);
        String gameName = PanelIds.arg(buttonID, MAP);
        if (groupOf(id, gameName) == null || !GameManager.isValid(gameName)) {
            TournamentDiscord.ephemeral(event, gameName + " is not a game of this tournament.");
            return;
        }
        Game game = GameManager.getManagedGame(gameName).getGame();
        if (game == null) {
            TournamentDiscord.ephemeral(event, "Couldn't load " + gameName + ".");
            return;
        }
        if (game.isFowMode()
                && !game.isHasEnded()
                && game.getPlayer(event.getUser().getId()) != null) {
            TournamentDiscord.ephemeral(event, "You play in " + gameName + ", so its full map stays hidden from you.");
            return;
        }
        if (!event.isAcknowledged()) event.deferReply(true).queue();
        MapRenderPipeline.queue(
                game,
                null,
                DisplayType.map,
                fileUpload -> MessageHelper.sendEphemeralFileInResponseToButtonPress(fileUpload, event));
    }

    @ButtonHandler(value = STATS, save = false)
    static void stats(ButtonInteractionEvent event, String buttonID) {
        long id = PanelIds.key(buttonID, STATS);
        Tournament tournament = TournamentService.getBean().find(id).orElse(null);
        if (tournament == null) {
            TournamentDiscord.ephemeral(event, "This tournament no longer exists.");
            return;
        }
        TournamentStats.send(tournament, event);
    }

    private static Integer groupOf(long id, String gameName) {
        return gameNamesByGroup(TournamentService.getBean().entries(id)).entrySet().stream()
                .filter(game -> game.getValue().equals(gameName))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
    }
}
