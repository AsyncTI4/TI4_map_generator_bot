package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

class HelperStrategyCardPickLabelTest extends BaseTi4Test {

    private Game game;
    private Player player;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("strategy-card-pick-label-test");
        player = game.addPlayer("101010", "player");
        player.setFaction(game, "sol");
    }

    @Test
    void plainCardHasNoNotes() {
        assertThat(diplomacyLabel()).isEqualTo("Diplomacy");
    }

    @Test
    void tradeGoodsAreCounted() {
        game.setScTradeGood(2, 1);
        assertThat(diplomacyLabel()).isEqualTo("Diplomacy [1 Trade Good]");

        game.setScTradeGood(2, 2);
        assertThat(diplomacyLabel()).isEqualTo("Diplomacy [2 Trade Goods]");
    }

    @Test
    void deflectionIsMarkedOnlyOnTheTargetedCard() {
        game.setStoredValue("deflectedSC", "2");

        assertThat(diplomacyLabel()).isEqualTo("Diplomacy [Deflection]");
        assertThat(label(3)).isEqualTo("Politics");
    }

    @Test
    void deflectionFollowsTradeGoods() {
        game.setScTradeGood(2, 2);
        game.setStoredValue("deflectedSC", "2");

        assertThat(diplomacyLabel()).isEqualTo("Diplomacy [2 Trade Goods, Deflection]");
    }

    @Test
    void fogHidesBothNotes() {
        game.setFowMode(true);
        game.setScTradeGood(2, 2);
        game.setStoredValue("deflectedSC", "2");

        assertThat(diplomacyLabel()).isEqualTo("Diplomacy");
    }

    // Twilight's Fall stores Tartarus under the same key and has its own label.
    @Test
    void twilightsFallShowsTartarusInsteadOfDeflection() {
        game.setTwilightsFallMode(true);
        game.setStoredValue("deflectedSC", "2");

        assertThat(Helper.getRemainingSCButtons(game, player, false))
                .filteredOn(button -> button.getCustomId().endsWith("_scPick_2"))
                .singleElement()
                .satisfies(button ->
                        assertThat(button.getLabel()).contains("Tartarus").doesNotContain("Deflection"));
    }

    private String diplomacyLabel() {
        return label(2);
    }

    private String label(int strategyCard) {
        return Helper.getRemainingSCButtons(game, player).stream()
                .filter(button -> button.getCustomId().equals("FFCC_sol_scPick_" + strategyCard))
                .findFirst()
                .orElseThrow()
                .getLabel();
    }
}
