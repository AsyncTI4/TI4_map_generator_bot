package ti4.image.map;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.RenderRandom;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.ColorUtil;
import ti4.image.draw.FactionIcons;
import ti4.image.draw.PlayerTokens;
import ti4.image.draw.WebsiteOverlays;
import ti4.image.playerarea.ScoringBand;
import ti4.image.playerarea.ScoringBand.Card;
import ti4.image.playerarea.ScoringBand.OrderRow;
import ti4.image.playerarea.ScoringBand.Ready;
import ti4.image.playerarea.ScoringBand.Seat;
import ti4.image.playerarea.ScoringBand.Stage;
import ti4.image.playerarea.ScoringBand.Token;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;
import ti4.service.megagame.MegagameGroupService;
import ti4.settings.users.PlayerAreaStyle;

final class ScoringBandSection {

    private static final int BOTTOM_MARGIN = 20;
    private static final int SEAT_ICON = 60;
    private static final int NO_STRATEGY_CARD = 100;

    private ScoringBandSection() {}

    static int draw(RenderContext ctx, Graphics2D g2, int left, int y, PlayerAreaStyle style) {
        int x = BoardLayout.PLAYER_AREAS_LEFT + left;
        int width = Math.min(ctx.canvas().playerAreasWidth(), ctx.canvas().width()) - x;
        return drawBand(g2, ctx.game(), ctx.fog(), ctx.overlays(), style, x, y, width);
    }

    static int drawBand(
            Graphics2D g2,
            Game game,
            FogView fog,
            WebsiteOverlays overlays,
            PlayerAreaStyle style,
            int x,
            int y,
            int width) {
        List<Entry> entries = entries(game);
        SupportedLanguage language = Lang.of(game);
        List<Card> cards = entries.stream()
                .map(entry -> card(game, fog, entry.objective(), entry.stage(), language))
                .toList();
        ScoringBand.Data data = new ScoringBand.Data(
                game.getVp(),
                extendedGoal(game),
                highestScore(game),
                track(game, fog),
                cards,
                turnOrder(game, fog),
                language);
        PlayerAreaStyle bandStyle = style == PlayerAreaStyle.GLANCE ? PlayerAreaStyle.EMOJI : style;
        ScoringBand.Drawn drawn = ScoringBand.draw(g2, bandStyle, data, x, y, width);
        registerOverlays(game, overlays, entries, drawn.cardBounds());
        return drawn.bottom() + BOTTOM_MARGIN;
    }

    private record Entry(Objective objective, Stage stage) {}

    static List<OrderRow> turnOrder(Game game, FogView fog) {
        List<Player> seats = game.getRealPlayers().stream()
                .filter(player -> !fog.isPrivate() || player == fog.viewer() || fog.canSeeStats(player))
                .sorted(Player.comparingInitiative())
                .toList();
        if (fog.isPrivate() && seats.stream().allMatch(player -> player == fog.viewer())) {
            return List.of();
        }
        if (!MegagameGroupService.isActive(game)) {
            return List.of(new OrderRow("", seats(game, fog, seats)));
        }
        SupportedLanguage language = Lang.of(game);
        List<OrderRow> rows = new ArrayList<>();
        List<Player> grouped = new ArrayList<>();
        for (String group : MegagameGroupService.groups(game)) {
            List<Player> members = seats.stream()
                    .filter(MegagameGroupService.members(game, group)::contains)
                    .toList();
            grouped.addAll(members);
            rows.add(new OrderRow(groupLabel(group, language), seats(game, fog, members)));
        }
        List<Player> ungrouped =
                seats.stream().filter(player -> !grouped.contains(player)).toList();
        rows.add(new OrderRow(
                ungrouped.isEmpty() ? "" : Msg.of("image.group.none").build(language), seats(game, fog, ungrouped)));
        return List.copyOf(rows);
    }

    static String groupLabel(String group, SupportedLanguage language) {
        return Msg.of("image.group.named").with("group", group).build(language);
    }

    private static List<Seat> seats(Game game, FogView fog, List<Player> players) {
        boolean marksActive = !fog.isPrivate() && "action".equals(game.getPhaseOfGame());
        return players.stream()
                .map(player -> seat(game, fog, player, marksActive))
                .toList();
    }

    private static Seat seat(Game game, FogView fog, Player player, boolean marksActive) {
        int initiative = player.getInitiative();
        boolean active = marksActive && player.getUserID().equals(game.getActivePlayerID());
        return new Seat(
                token(game, fog, player),
                FactionIcons.scaled(player, SEAT_ICON, SEAT_ICON),
                initiative,
                initiativeColour(game, initiative),
                player.isPassed(),
                player.isSpeaker(),
                active,
                ready(game, player));
    }

    private static Color initiativeColour(Game game, int initiative) {
        if (initiative <= 0 || initiative >= NO_STRATEGY_CARD) {
            return Color.LIGHT_GRAY;
        }
        return ColorUtil.getSCColor(initiative, game, true);
    }

    private static Ready ready(Game game, Player player) {
        int resources = 0;
        int influence = 0;
        for (String planetId : player.getReadiedPlanets()) {
            Planet planet = game.getPlanetsInfo().get(planetId);
            if (planet != null) {
                resources += planet.getResources();
                influence += planet.getInfluence();
            }
        }
        return new Ready(resources, influence);
    }

    private static Map<Integer, List<Token>> track(Game game, FogView fog) {
        List<Player> players = new ArrayList<>(game.getRealPlayers());
        if (fog.isPrivate()) {
            RenderRandom.shuffle("scoreTrack.fogShuffle", players);
        }
        Map<Integer, List<Token>> track = new LinkedHashMap<>();
        for (Player player : players) {
            track.computeIfAbsent(player.getTotalVictoryPoints(), score -> new ArrayList<>())
                    .add(token(game, fog, player));
        }
        return track;
    }

    private static Token token(Game game, FogView fog, Player player) {
        boolean generic = fog.shouldConvertToGeneric(player);
        String controlId = generic ? Mapper.getControlID("gray") : Mapper.getControlID(player.getColor());
        Player owner = PlayerTokens.ownerOfToken(game.getPlayers().values(), controlId);
        return new Token(controlId, owner, generic, player == fog.viewer());
    }

    private static List<Entry> entries(Game game) {
        List<Objective> stageOne = Objective.retrievePublic1(game);
        List<Objective> stageTwo = new ArrayList<>(Objective.retrievePublic2(game));
        if (game.isOmegaPhaseMode()) {
            int splitSize = stageOne.size() / 2;
            stageTwo.addAll(stageOne.stream().skip(splitSize).toList());
            stageOne = stageOne.stream().limit(splitSize).toList();
        }
        List<Entry> entries = new ArrayList<>();
        stageOne.forEach(objective -> entries.add(new Entry(objective, Stage.STAGE_ONE)));
        stageTwo.forEach(objective -> entries.add(new Entry(objective, Stage.STAGE_TWO)));
        Objective.retrieveCustom(game).forEach(objective -> entries.add(new Entry(objective, Stage.CUSTOM)));
        return List.copyOf(entries);
    }

    private static Card card(Game game, FogView fog, Objective objective, Stage stage, SupportedLanguage language) {
        boolean revealed = Boolean.TRUE.equals(objective.revealed());
        String title = revealed || game.isRedTapeMode()
                ? objective.localizedName(language)
                : Msg.of("image.objective.unrevealed").build(language);
        int number = revealed && stage != Stage.CUSTOM
                ? game.getRevealedPublicObjectives().getOrDefault(objective.key(), 0)
                : objective.index();
        List<Token> scorers = scorerIds(game, objective).stream()
                .map(game::getPlayer)
                .filter(player -> player != null
                        && !Mapper.getControlID(player.getColor()).contains("null"))
                .map(player -> token(game, fog, player))
                .toList();
        return new Card(stage, number, title, worthOf(game, objective), revealed, scorers);
    }

    private static int worthOf(Game game, Objective objective) {
        return switch (objective.type()) {
            case Stage1 -> 1;
            case Stage2 -> 2;
            case Custom -> game.getCustomPublicVP().getOrDefault(objective.key(), 1);
        };
    }

    private static List<String> scorerIds(Game game, Objective objective) {
        if (Boolean.TRUE.equals(objective.revealed()) && objective.scoredPlayerIDs() != null) {
            return objective.scoredPlayerIDs();
        }
        if (objective.peekPlayerIDs() != null && !game.isFowMode()) {
            return objective.peekPlayerIDs();
        }
        return List.of();
    }

    private static void registerOverlays(
            Game game, WebsiteOverlays overlays, List<Entry> entries, List<Rectangle> bounds) {
        for (int index = 0; index < Math.min(entries.size(), bounds.size()); index++) {
            Objective objective = entries.get(index).objective();
            boolean shown =
                    Boolean.TRUE.equals(objective.revealed()) || game.isRedTapeMode() || game.isCivilizedSocietyMode();
            PublicObjectiveModel model = Mapper.getPublicObjective(objective.key());
            if (shown && model != null) {
                Rectangle box = bounds.get(index);
                overlays.add(model, box.x, box.y, box.width, box.height);
            }
        }
    }

    private static int extendedGoal(Game game) {
        if (game.isAllianceMode()) return 14;
        if (game.isLiberationC4Mode()) return 12;
        return 0;
    }

    private static int highestScore(Game game) {
        return game.getRealPlayers().stream()
                .mapToInt(Player::getTotalVictoryPoints)
                .max()
                .orElse(0);
    }
}
