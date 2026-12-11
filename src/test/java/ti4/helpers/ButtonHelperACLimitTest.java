package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

class ButtonHelperACLimitTest extends BaseTi4Test {

    private Game game;
    private Player xyrix;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("ac-limit-test");
        xyrix = game.addPlayer("200000000000000001", "Xyrix");
        xyrix.setFaction("xyrix");
        xyrix.setColor("purple");
    }

    @Test
    void sanctionsLowersTheLimitToThree() {
        game.addLaw("sanctions", null);

        assertThat(ButtonHelper.getACLimit(game, xyrix)).isEqualTo(3);
    }

    @Test
    void xyrixCommanderAddsThreeWithoutSanctions() {
        unlockXyrixCommander();

        assertThat(ButtonHelper.getACLimit(game, xyrix)).isEqualTo(10);
    }

    @Test
    void xyrixCommanderAddsThreeOnTopOfTheSanctionsLimit() {
        // The faction's author confirmed limit bonuses are additive, so Sanctions still applies to the base.
        unlockXyrixCommander();
        game.addLaw("sanctions", null);

        assertThat(ButtonHelper.getACLimit(game, xyrix)).isEqualTo(6);
    }

    @Test
    void intergalacticLibraryLoansKeepsTheLimitAtSevenUnderSanctions() {
        xyrix.addTech("frmiscxyrixg");
        game.addLaw("sanctions", null);

        assertThat(ButtonHelper.getACLimit(game, xyrix)).isEqualTo(7);
    }

    @Test
    void limitUnderSanctionsMatchesTheLiveLimitOnceSanctionsPasses() {
        // The reveal note reads getACLimitUnderSanctions before the vote; it must agree with what
        // getACLimit enforces after For resolves.
        unlockXyrixCommander();
        xyrix.addRelic("e6-g0_network");
        int predicted = ButtonHelper.getACLimitUnderSanctions(game, xyrix);

        game.addLaw("sanctions", null);

        assertThat(predicted).isEqualTo(ButtonHelper.getACLimit(game, xyrix)).isEqualTo(8);
    }

    @Test
    void craftyIgnoresTheLimitUnderSanctions() {
        Player yssaril = game.addPlayer("200000000000000002", "Yssaril");
        yssaril.setFaction("yssaril");
        yssaril.addAbility("crafty");

        assertThat(ButtonHelper.getACLimitUnderSanctions(game, yssaril)).isEqualTo(999);
    }

    private void unlockXyrixCommander() {
        xyrix.addLeader("xyrixcommander");
        xyrix.getLeader("xyrixcommander").orElseThrow().setLocked(false);
    }
}
