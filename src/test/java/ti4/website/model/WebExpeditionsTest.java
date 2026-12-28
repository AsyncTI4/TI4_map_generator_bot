package ti4.website.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class WebExpeditionsTest extends BaseTi4Test {

    @Test
    void exportsArtificialGodsExpeditionsGroupedByPlanetAndCompletion() {
        Game game = new Game();
        game.setArtificialGodsMode(true);
        var player = game.addPlayer("user", "user");
        player.setFaction(game, "sol");
        player.setColor("red");
        game.setStoredValue("artificialGodsClaim_minerva0", "sol");
        game.setStoredValue("artificialGodsClaim_apollo2", "sol");

        List<WebExpeditions> webExpeditions = WebExpeditions.fromGame(game);

        assertThat(webExpeditions)
                .extracting(WebExpeditions::getPlanet)
                .containsExactly("minerva", "apollo", "terminus");
        assertThat(webExpeditions.get(0).getExpeditions())
                .containsExactly(
                        new WebExpeditions.ExpeditionInfo("Spend 5 Influence", "red"),
                        new WebExpeditions.ExpeditionInfo("Exhaust a Technology Specialty Planet", null),
                        new WebExpeditions.ExpeditionInfo("Purge 1 Relic Fragment", null));
        assertThat(webExpeditions.get(1).getExpeditions())
                .containsExactly(
                        new WebExpeditions.ExpeditionInfo("Spend 5 Resources", null),
                        new WebExpeditions.ExpeditionInfo("Exhaust Planets of 2 Different Traits", null),
                        new WebExpeditions.ExpeditionInfo("Discard 2 Action Cards", "red"));
        assertThat(webExpeditions.get(2).getExpeditions())
                .containsExactly(
                        new WebExpeditions.ExpeditionInfo("Spend 3 Trade Goods", null),
                        new WebExpeditions.ExpeditionInfo("Exhaust a Legendary Planet", null),
                        new WebExpeditions.ExpeditionInfo("Discard 1 Secret Objective", null));
    }

    @Test
    void preservesThunderEdgeExpeditionsWebData() {
        Game game = new Game();
        var player = game.addPlayer("user", "user");
        player.setFaction(game, "sol");
        player.setColor("red");
        game.getExpeditions().setTechSkip("sol");
        game.getExpeditions().setSecret("sol");

        List<WebExpeditions> webExpeditions = WebExpeditions.fromGame(game);

        assertThat(webExpeditions).hasSize(1);
        assertThat(webExpeditions.get(0).getPlanet()).isEqualTo("thundersedge");
        assertThat(webExpeditions.get(0).getExpeditions())
                .containsExactly(
                        new WebExpeditions.ExpeditionInfo("techSkip", "red"),
                        new WebExpeditions.ExpeditionInfo("tradeGoods", null),
                        new WebExpeditions.ExpeditionInfo("fiveRes", null),
                        new WebExpeditions.ExpeditionInfo("fiveInf", null),
                        new WebExpeditions.ExpeditionInfo("secret", "red"),
                        new WebExpeditions.ExpeditionInfo("actionCards", null));
    }
}
