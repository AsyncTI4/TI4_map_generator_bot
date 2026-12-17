package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// Rhino the Adventurer can stack a second bounty token on a unit space, so the stored bounty became a count.
class ZephyrionBountyTokensTest extends BaseTi4Test {

    private static Game gameWithHacan() {
        Game game = new Game();
        Player hacan = game.addPlayer("user1", "Hacan Player");
        hacan.setFaction("hacan");
        hacan.setColor("yellow");
        return game;
    }

    // Saves from before the rework store the ship name instead of a count; that still means 1 token.
    @Test
    void oldShipNameValueCountsAsOneToken() {
        Game game = gameWithHacan();
        Player hacan = game.getPlayer("user1");
        game.setStoredValue("bountieshacandestroyer", "destroyer");

        assertThat(ZephyrionBountyHandler.bountyTokens(game, hacan, UnitType.Destroyer))
                .isEqualTo(1);
        assertThat(ZephyrionBountyHandler.totalBountyTokens(game)).isEqualTo(1);
    }

    @Test
    void stackedTokensCountTowardTheLimitAndShowInTheLabel() {
        Game game = gameWithHacan();
        Player hacan = game.getPlayer("user1");
        ZephyrionBountyHandler.setBountyTokens(game, hacan, UnitType.Cruiser, 2);
        ZephyrionBountyHandler.setBountyTokens(game, hacan, UnitType.Dreadnought, 1);

        assertThat(ZephyrionBountyHandler.totalBountyTokens(game)).isEqualTo(3);
        assertThat(ZephyrionBountyHandler.getBountiesForPlayer(game))
                .containsExactly("Hacan Cruiser", "Hacan Dreadnought");
        assertThat(ZephyrionBountyHandler.getBountyLabels(game))
                .containsExactly("Hacan Cruiser ×2", "Hacan Dreadnought");
        assertThat(ZephyrionBountyHandler.hasBounty(game, hacan, UnitType.Cruiser))
                .isTrue();
    }

    @Test
    void removingTheLastTokenClearsTheUnitSpace() {
        Game game = gameWithHacan();
        Player hacan = game.getPlayer("user1");
        ZephyrionBountyHandler.setBountyTokens(game, hacan, UnitType.Carrier, 1);
        ZephyrionBountyHandler.setBountyTokens(game, hacan, UnitType.Carrier, 0);

        assertThat(ZephyrionBountyHandler.hasBounty(game, hacan, UnitType.Carrier))
                .isFalse();
        assertThat(game.getStoredValue("bountieshacancarrier")).isEmpty();
    }
}
