package ti4.website.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.json.JsonMapperManager;
import ti4.testUtils.BaseTi4Test;

class WebPlanetExpeditionsTest extends BaseTi4Test {

    @Test
    void exportsArtificialGodsExpeditionsGroupedByPlanetAndCompletion() {
        Game game = new Game();
        game.setArtificialGodsMode(true);
        var player = game.addPlayer("user", "user");
        player.setFaction(game, "sol");
        player.setColor("red");
        game.setStoredValue("artificialGodsClaim_minerva0", "sol");
        game.setStoredValue("artificialGodsClaim_apollo2", "sol");

        List<WebPlanetExpeditions> webExpeditions = WebPlanetExpeditions.fromGame(game);

        assertThat(webExpeditions)
                .extracting(WebPlanetExpeditions::getPlanetId)
                .containsExactly("minerva", "apollo", "terminus");
        assertThat(webExpeditions.get(0).getExpeditions())
                .containsExactly(
                        new WebPlanetExpeditions.ExpeditionInfo("Spend 5 Influence", "red"),
                        new WebPlanetExpeditions.ExpeditionInfo("Exhaust a Technology Specialty Planet", null),
                        new WebPlanetExpeditions.ExpeditionInfo("Purge 1 Relic Fragment", null));
        assertThat(webExpeditions.get(1).getExpeditions())
                .containsExactly(
                        new WebPlanetExpeditions.ExpeditionInfo("Spend 5 Resources", null),
                        new WebPlanetExpeditions.ExpeditionInfo("Exhaust Planets of 2 Different Traits", null),
                        new WebPlanetExpeditions.ExpeditionInfo("Discard 2 Action Cards", "red"));
        assertThat(webExpeditions.get(2).getExpeditions())
                .containsExactly(
                        new WebPlanetExpeditions.ExpeditionInfo("Spend 3 Trade Goods", null),
                        new WebPlanetExpeditions.ExpeditionInfo("Exhaust a Legendary Planet", null),
                        new WebPlanetExpeditions.ExpeditionInfo("Discard 1 Secret Objective", null));
        var json = JsonMapperManager.basic().valueToTree(webExpeditions);
        assertThat(json.get(0).get("planetId").asText()).isEqualTo("minerva");
        assertThat(json.get(0).get("expeditions").get(0).get("cost").asText()).isEqualTo("Spend 5 Influence");
        assertThat(json.get(0).get("expeditions").get(1).get("completedBy").isNull())
                .isTrue();
    }

    @Test
    void preservesThunderEdgeExpeditionsWebData() {
        Game game = new Game();
        var player = game.addPlayer("user", "user");
        player.setFaction(game, "sol");
        player.setColor("red");
        game.getExpeditions().setTechSkip("sol");
        game.getExpeditions().setSecret("sol");

        List<WebPlanetExpeditions> webExpeditions = WebPlanetExpeditions.fromGame(game);

        assertThat(webExpeditions).hasSize(1);
        assertThat(webExpeditions.get(0).getPlanetId()).isEqualTo("thundersedge");
        assertThat(webExpeditions.get(0).getExpeditions())
                .containsExactly(
                        new WebPlanetExpeditions.ExpeditionInfo("techSkip", "red"),
                        new WebPlanetExpeditions.ExpeditionInfo("tradeGoods", null),
                        new WebPlanetExpeditions.ExpeditionInfo("fiveRes", null),
                        new WebPlanetExpeditions.ExpeditionInfo("fiveInf", null),
                        new WebPlanetExpeditions.ExpeditionInfo("secret", "red"),
                        new WebPlanetExpeditions.ExpeditionInfo("actionCards", null));
    }
}
