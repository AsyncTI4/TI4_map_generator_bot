package ti4.image.map;

import java.awt.Graphics2D;
import java.util.List;
import ti4.game.Expeditions;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.image.draw.PaImage;
import ti4.image.draw.PlayerTokens;
import ti4.service.game.ArtificialGodsService;

final class ExpeditionTracker {

    static final int ARTIFICIAL_GODS_SIZE = 450;

    private record Claim(String claimant, int offsetX, int offsetY) {}

    private ExpeditionTracker() {}

    static boolean isShown(Game game) {
        if (game.isArtificialGodsMode()) return !ArtificialGodsService.allPlanetsPlaced(game);
        return game.isThundersEdge()
                && game.getExpeditions().getRemainingExpeditionCount() > 0
                && game.getTileFromPlanet("thundersedge") == null
                && !game.isTwilightsFallMode();
    }

    static void draw(RenderContext ctx, Graphics2D g2, int x, int y) {
        Game game = ctx.game();
        if (!isShown(game)) return;
        if (game.isArtificialGodsMode()) {
            drawArtificialGods(ctx, g2, x, y);
            return;
        }
        Expeditions exp = game.getExpeditions();

        PaImage.drawGeneral(g2, x, y, "Expeditions.png", Lang.of(game));
        List<Claim> claims = List.of(
                new Claim(exp.getTradeGoods(), 47, 101),
                new Claim(exp.getFiveRes(), 114, 5),
                new Claim(exp.getActionCards(), 182, 101),
                new Claim(exp.getTechSkip(), 47, 150),
                new Claim(exp.getSecret(), 114, 243),
                new Claim(exp.getFiveInf(), 182, 150));
        for (Claim claim : claims) {
            if (claim.claimant() != null) {
                Player p = game.getPlayerFromColorOrFaction(claim.claimant());
                PlayerTokens.readAndDrawControlToken(
                        g2,
                        p,
                        x + claim.offsetX(),
                        y + claim.offsetY(),
                        ctx.fog().isPrivate(),
                        1.0f);
            }
        }
    }

    private static void drawArtificialGods(RenderContext ctx, Graphics2D g2, int x, int y) {
        List<String> planets = ArtificialGodsService.getPlanetNames();
        int[][] offsets = {{120, 25}, {35, 175}, {205, 175}};
        for (int index = 0; index < planets.size(); index++) {
            String planet = planets.get(index);
            if (ctx.game().getTileFromPlanet(planet) != null) continue;
            Graphics2D copy = (Graphics2D) g2.create();
            copy.translate(x + (index == 2 ? 112 : index * 225), y + (index == 2 ? 225 : 0));
            copy.scale(0.75, 0.75);
            PaImage.drawGeneral(copy, 0, 0, "theodisi_" + planet + "_expeditions.png");
            for (int cost = 0;
                    cost < ArtificialGodsService.getExpeditionCosts(planet).size();
                    cost++) {
                String faction = ArtificialGodsService.claimant(ctx.game(), planet, cost);
                if (faction.isBlank()) continue;
                Player claimant = ctx.game().getPlayerFromColorOrFaction(faction);
                PlayerTokens.readAndDrawControlToken(
                        copy,
                        claimant,
                        offsets[cost][0],
                        offsets[cost][1],
                        ctx.fog().isPrivate(),
                        1.0f);
            }
            copy.dispose();
        }
    }
}
