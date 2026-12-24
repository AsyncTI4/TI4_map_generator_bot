package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class BlackMarketIntelAcd2ButtonHandlerTest extends BaseTi4Test {

    // The two longest secret ids: both in one custom_id would exceed Discord's 100 characters.
    private static final String FIRST_SECRET = "really_learn_the_secrets_of_the_cosmos_pbd100";
    private static final String SECOND_SECRET = "incorporate_legends_in_your_history_pbd100";

    private Game game;
    private Player yssaril;
    private Player sol;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("black-market-intel-test");
        yssaril = addPlayer("yssaril-id", "yssaril", "green");
        sol = addPlayer("sol-id", "sol", "navy");
        yssaril.setSecret(FIRST_SECRET, 11);
        yssaril.setSecret(SECOND_SECRET, 22);
        yssaril.setSecret("dts", 33);
    }

    @Test
    void targetButtons_offerEachFactionOnceAndFitTheIdLimit() {
        List<Button> buttons = targetButtons();

        assertThat(buttons).hasSize(1);
        assertThat(buttons.getFirst().getLabel())
                .isEqualTo(sol.getFactionModel().getShortName());
        assertThat(buttons.getFirst().getCustomId())
                .endsWith("blackMarketIntelTarget_sol_11_22")
                .hasSizeLessThanOrEqualTo(100);
    }

    @Test
    void targetButtons_showColorInsteadOfFactionInFog() {
        game.setFowMode(true);

        assertThat(targetButtons().getFirst().getLabel()).isEqualTo(sol.getColorIfCanSeeStats(yssaril));
    }

    @Test
    void secretButtons_offerOnlyTheDrawnSecretsStillInHand() {
        // "dts" was in hand before the card was played, so it must not be offered.
        List<Button> buttons = BlackMarketIntelAcd2ButtonHandler.getSecretButtons(yssaril, sol, List.of("11", "22"));

        assertThat(buttons)
                .extracting(Button::getLabel)
                .containsExactlyInAnyOrder(
                        Mapper.getSecretObjective(FIRST_SECRET).getName(),
                        Mapper.getSecretObjective(SECOND_SECRET).getName());

        yssaril.removeSecret(11);

        assertThat(BlackMarketIntelAcd2ButtonHandler.getSecretButtons(yssaril, sol, List.of("11", "22")))
                .hasSize(1);
    }

    private List<Button> targetButtons() {
        return BlackMarketIntelAcd2ButtonHandler.getTargetButtons(
                yssaril, List.of(sol), List.of(FIRST_SECRET, SECOND_SECRET));
    }

    private Player addPlayer(String userId, String faction, String color) {
        Player player = game.addPlayer(userId, faction);
        player.setFaction(faction);
        player.setColor(color);
        return player;
    }
}
