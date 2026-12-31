package ti4.image.map;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.DisplayType;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.PlayerTokens;
import ti4.image.draw.WebsiteOverlays;
import ti4.image.playerarea.LawsBand;
import ti4.image.playerarea.LawsBand.Card;
import ti4.image.playerarea.LawsBand.Kind;
import ti4.image.playerarea.ScoringBand.Token;
import ti4.model.AgendaModel;
import ti4.model.EventModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.SecretObjectiveModel;
import ti4.service.objectives.ObjectiveNames;
import ti4.settings.users.PlayerAreaStyle;

final class LawsBandSection {

    private static final int BOTTOM_MARGIN = 20;
    private static final String ELECT_PLAYER_TYPE = "0";
    private static final String TOKENS_ON_AGENDA = "controlTokensOnAgenda";

    private LawsBandSection() {}

    static int draw(RenderContext ctx, Graphics2D g2, int left, int y, PlayerAreaStyle style) {
        int x = BoardLayout.PLAYER_AREAS_LEFT + left;
        int width = Math.min(ctx.canvas().playerAreasWidth(), ctx.canvas().width()) - x;
        boolean includeLaws = ctx.basicType() != DisplayType.map;
        return drawBand(g2, ctx.game(), ctx.fog(), ctx.overlays(), style, includeLaws, x, y, width);
    }

    static int drawBand(
            Graphics2D g2,
            Game game,
            FogView fog,
            WebsiteOverlays overlays,
            PlayerAreaStyle style,
            boolean includeLaws,
            int x,
            int y,
            int width) {
        List<Card> cards = new ArrayList<>();
        List<AgendaModel> agendas = new ArrayList<>();
        if (includeLaws) {
            addLaws(game, fog, cards, agendas);
        }
        addEvents(game, cards);
        if (cards.isEmpty()) {
            return y;
        }
        PlayerAreaStyle bandStyle = style == PlayerAreaStyle.GLANCE ? PlayerAreaStyle.EMOJI : style;
        LawsBand.Drawn drawn = LawsBand.draw(g2, bandStyle, cards, x, y, width, Lang.of(game));
        for (int index = 0; index < Math.min(agendas.size(), drawn.cardBounds().size()); index++) {
            AgendaModel agenda = agendas.get(index);
            Rectangle box = drawn.cardBounds().get(index);
            if (agenda != null) {
                overlays.add(agenda, box.x, box.y, box.width, box.height);
            }
        }
        return drawn.bottom() + BOTTOM_MARGIN;
    }

    private static void addLaws(Game game, FogView fog, List<Card> cards, List<AgendaModel> agendas) {
        SupportedLanguage language = Lang.of(game);
        Map<String, String> lawsInfo = game.getLawsInfo();
        for (Map.Entry<String, Integer> law : game.getLaws().entrySet()) {
            String lawId = law.getKey();
            String title = Mapper.getAgendaTitle(lawId);
            if (title == null) {
                title = Mapper.getAgendaJustNames().get(lawId);
            }
            if (title == null) {
                continue;
            }
            String localized = Mapper.getLocalizedText().field(ModelType.AGENDA, lawId, "name", null, language);
            if (localized != null) {
                title = localized.toUpperCase(Locale.ROOT);
            }
            AgendaModel agenda = Mapper.getAgenda(lawId);
            String text = agenda == null ? null : agenda.localizedMapText(language);
            if (text == null) {
                text = Mapper.getAgendaForOnly(lawId);
            }
            String elected = lawsInfo.get(lawId);
            Player electedPlayer =
                    elected == null || elected.isEmpty() ? null : game.getPlayerFromColorOrFaction(elected);
            boolean electsPlayer = electedPlayer != null && ELECT_PLAYER_TYPE.equals(Mapper.getAgendaType(lawId));
            boolean hidden = electsPlayer && fog.shouldConvertToGeneric(electedPlayer);
            cards.add(new Card(
                    Kind.LAW,
                    law.getValue(),
                    title,
                    text == null ? "" : text,
                    electedPlayer == null ? electedLabel(elected, language) : null,
                    electsPlayer && !hidden ? electedPlayer : null,
                    hidden,
                    tokensOnAgenda(game, fog, law.getValue())));
            agendas.add(agenda);
        }
    }

    @Nullable
    static String electedLabel(@Nullable String elected, SupportedLanguage language) {
        if (elected == null || elected.isEmpty()) {
            return null;
        }
        PlanetModel planet = Mapper.getPlanet(elected);
        if (planet != null) {
            return planet.localizedName(language);
        }
        SecretObjectiveModel secret = Mapper.getSecretObjective(elected);
        return secret == null ? ObjectiveNames.secretName(elected, language) : secret.localizedName(language);
    }

    private static List<Token> tokensOnAgenda(Game game, FogView fog, int lawNumber) {
        String stored = game.getStoredValue(TOKENS_ON_AGENDA + lawNumber);
        if (stored.isEmpty()) {
            return List.of();
        }
        List<Token> tokens = new ArrayList<>();
        for (String colour : stored.split("_")) {
            Player owner = game.getPlayerFromColorOrFaction(colour);
            boolean generic = owner != null && fog.shouldConvertToGeneric(owner);
            String controlId = generic ? Mapper.getControlID("gray") : Mapper.getControlID(colour);
            if (controlId.contains("null")) {
                continue;
            }
            Player tokenOwner = PlayerTokens.ownerOfToken(game.getPlayers().values(), controlId);
            tokens.add(new Token(controlId, tokenOwner, generic, owner != null && owner == fog.viewer()));
        }
        return tokens;
    }

    private static void addEvents(Game game, List<Card> cards) {
        for (Map.Entry<String, Integer> event : game.getEventsInEffect().entrySet()) {
            EventModel model = Mapper.getEvent(event.getKey());
            if (model != null) {
                cards.add(new Card(
                        Kind.EVENT,
                        event.getValue(),
                        model.getName(),
                        model.getMapText(),
                        null,
                        null,
                        false,
                        List.of()));
            }
        }
    }
}
