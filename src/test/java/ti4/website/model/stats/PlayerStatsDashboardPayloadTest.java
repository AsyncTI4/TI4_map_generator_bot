package ti4.website.model.stats;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class PlayerStatsDashboardPayloadTest extends BaseTi4Test {

    @Test
    void custodiansAreCountedSeparatelyAndNotListedAsAnObjective() {
        Game game = new Game();
        game.setName("pbd1");
        var player = game.addPlayer("u1", "one");
        Integer custodians = game.addCustomPO("Custodian/Imperial", 1);
        game.scorePublicObjective("u1", custodians);
        Integer censure = game.addCustomPO("Political Censure", 1);
        game.scorePublicObjective("u1", censure);

        var payload = new PlayerStatsDashboardPayload(player);

        assertThat(payload.getCustodianPoints()).isEqualTo(1);
        assertThat(payload.getObjectives()).contains("Political Censure").doesNotContain("Custodian/Imperial");
    }
}
