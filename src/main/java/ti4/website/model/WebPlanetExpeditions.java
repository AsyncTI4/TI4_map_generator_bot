package ti4.website.model;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import ti4.game.Expeditions;
import ti4.game.Game;
import ti4.game.Player;
import ti4.service.game.ArtificialGodsService;

@Data
public class WebPlanetExpeditions {
    private String planetId;
    private List<ExpeditionInfo> expeditions;

    public static List<WebPlanetExpeditions> fromGame(Game game) {
        if (!game.isThundersEdge()) {
            return null;
        }

        // Expeditions should not be returned if the mode is Twilight's Fall
        if (game.isTwilightsFallMode()) {
            return null;
        }

        if (game.isArtificialGodsMode()) {
            return fromArtificialGodsGame(game);
        }
        return fromThunderEdgeGame(game);
    }

    private static List<WebPlanetExpeditions> fromThunderEdgeGame(Game game) {
        Expeditions expeditions = game.getExpeditions();
        return List.of(createPlanetExpeditions(
                "thundersedge",
                List.of(
                        createExpeditionInfo("techSkip", expeditions.getTechSkip(), game),
                        createExpeditionInfo("tradeGoods", expeditions.getTradeGoods(), game),
                        createExpeditionInfo("fiveRes", expeditions.getFiveRes(), game),
                        createExpeditionInfo("fiveInf", expeditions.getFiveInf(), game),
                        createExpeditionInfo("secret", expeditions.getSecret(), game),
                        createExpeditionInfo("actionCards", expeditions.getActionCards(), game))));
    }

    private static List<WebPlanetExpeditions> fromArtificialGodsGame(Game game) {
        List<WebPlanetExpeditions> webExpeditions = new ArrayList<>();
        for (String planet : ArtificialGodsService.getPlanetNames()) {
            List<String> expeditionCosts = ArtificialGodsService.getExpeditionCosts(planet);
            List<ExpeditionInfo> expeditions = new ArrayList<>();
            for (int index = 0; index < expeditionCosts.size(); index++) {
                expeditions.add(createExpeditionInfo(
                        expeditionCosts.get(index), ArtificialGodsService.claimant(game, planet, index), game));
            }
            webExpeditions.add(createPlanetExpeditions(planet, expeditions));
        }
        return webExpeditions;
    }

    private static WebPlanetExpeditions createPlanetExpeditions(String planetId, List<ExpeditionInfo> expeditions) {
        WebPlanetExpeditions webExpeditions = new WebPlanetExpeditions();
        webExpeditions.planetId = planetId;
        webExpeditions.expeditions = expeditions;
        return webExpeditions;
    }

    private static ExpeditionInfo createExpeditionInfo(String cost, String completedByFaction, Game game) {
        return new ExpeditionInfo(cost, playerColor(completedByFaction, game));
    }

    private static String playerColor(String completedByFaction, Game game) {
        if (completedByFaction == null || completedByFaction.isBlank()) return null;
        Player player = game.getPlayerFromColorOrFaction(completedByFaction);
        return player == null ? null : player.getColor();
    }

    private record ExpeditionInfo(String cost, String completedBy) {}
}
