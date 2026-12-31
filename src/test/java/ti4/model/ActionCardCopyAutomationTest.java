package ti4.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ti4.game.Game;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

// Copies of a card printed in another set only get its automation through their automationID.
class ActionCardCopyAutomationTest extends BaseTi4Test {

    @ParameterizedTest
    @CsvSource({
        "professional_archeologists2, professional_archeologists",
        "professional_archeologists3, professional_archeologists",
        "professional_archeologists4, professional_archeologists",
        "skilled_retreat_ds, s_retreat1",
        "flank_speed_ds, fs1",
        "pi_expbtl, experimental",
        "disgrace2, disgrace",
        "counterstroke2, counterstroke"
    })
    void copySharesTheAutomationOfTheOriginal(String copy, String original) {
        assertThat(Mapper.getActionCard(copy).getAutomationID())
                .isEqualTo(Mapper.getActionCard(original).getAutomationID());
    }

    @Test
    void heldCopyIsFoundByItsAutomation() {
        Game game = new Game();
        Player player = game.addPlayer("200000000000000001", "Sol");
        player.setFaction("sol");
        player.setActionCard("disgrace2", 1);

        assertThat(player.findPlayableActionCard("disgrace")).contains("disgrace2");
        assertThat(player.findPlayableActionCard("counterstroke")).isEmpty();
    }
}
