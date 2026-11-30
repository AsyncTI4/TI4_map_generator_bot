package ti4.image.map;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.RenderRandom;
import ti4.image.draw.PlayerTokens;
import ti4.image.playerarea.ScoringBand;
import ti4.image.playerarea.ScoringBand.Card;
import ti4.image.playerarea.ScoringBand.Stage;
import ti4.image.playerarea.ScoringBand.Token;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;
import ti4.settings.users.PlayerAreaStyle;

final class ScoringBandSection {

    private static final int BOTTOM_MARGIN = 20;

    private ScoringBandSection() {}

    static int draw(RenderContext ctx, Graphics2D g2, int left, int y, PlayerAreaStyle style) {
        Game game = ctx.game();
        int x = BoardLayout.PLAYER_AREAS_LEFT + left;
        int width = ctx.canvas().playerAreasWidth() - x;
        List<Entry> entries = entries(game);
        List<Card> cards = entries.stream()
                .map(entry -> card(ctx, entry.objective(), entry.stage()))
                .toList();
        ScoringBand.Data data =
                new ScoringBand.Data(game.getVp(), extendedGoal(game), highestScore(game), track(ctx), cards);
        PlayerAreaStyle bandStyle = style == PlayerAreaStyle.GLANCE ? PlayerAreaStyle.EMOJI : style;
        ScoringBand.Drawn drawn = ScoringBand.draw(g2, bandStyle, data, x, y, width);
        registerOverlays(ctx, entries, drawn.cardBounds());
        return drawn.bottom() + BOTTOM_MARGIN;
    }

    private record Entry(Objective objective, Stage stage) {}

    private static Map<Integer, List<Token>> track(RenderContext ctx) {
        List<Player> players = new ArrayList<>(ctx.game().getRealPlayers());
        if (ctx.fog().isPrivate()) {
            RenderRandom.shuffle("scoreTrack.fogShuffle", players);
        }
        Map<Integer, List<Token>> track = new LinkedHashMap<>();
        for (Player player : players) {
            track.computeIfAbsent(player.getTotalVictoryPoints(), score -> new ArrayList<>())
                    .add(token(ctx, player));
        }
        return track;
    }

    private static Token token(RenderContext ctx, Player player) {
        FogView fog = ctx.fog();
        boolean generic = fog.shouldConvertToGeneric(player);
        String controlId = generic ? Mapper.getControlID("gray") : Mapper.getControlID(player.getColor());
        Player owner = PlayerTokens.ownerOfToken(ctx.game().getPlayers().values(), controlId);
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

    private static Card card(RenderContext ctx, Objective objective, Stage stage) {
        Game game = ctx.game();
        boolean revealed = Boolean.TRUE.equals(objective.revealed());
        String title = revealed || game.isRedTapeMode() ? nameOf(objective) : "Unrevealed";
        int number = revealed && stage != Stage.CUSTOM
                ? game.getRevealedPublicObjectives().getOrDefault(objective.key(), 0)
                : objective.index();
        List<Token> scorers = scorerIds(game, objective).stream()
                .map(game::getPlayer)
                .filter(player -> player != null
                        && !Mapper.getControlID(player.getColor()).contains("null"))
                .map(player -> token(ctx, player))
                .toList();
        return new Card(stage, number, title, worthOf(game, objective), revealed, scorers);
    }

    private static String nameOf(Objective objective) {
        if (objective.type() == Objective.Type.Custom) {
            return objective.key();
        }
        PublicObjectiveModel model = Mapper.getPublicObjective(objective.key());
        return model == null ? "" : model.getName();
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

    private static void registerOverlays(RenderContext ctx, List<Entry> entries, List<Rectangle> bounds) {
        Game game = ctx.game();
        for (int index = 0; index < Math.min(entries.size(), bounds.size()); index++) {
            Objective objective = entries.get(index).objective();
            boolean shown =
                    Boolean.TRUE.equals(objective.revealed()) || game.isRedTapeMode() || game.isCivilizedSocietyMode();
            PublicObjectiveModel model = Mapper.getPublicObjective(objective.key());
            if (shown && model != null) {
                Rectangle box = bounds.get(index);
                ctx.overlays().add(model, box.x, box.y, box.width, box.height);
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
