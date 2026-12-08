package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

class FogPresetAndAfterLeaksTest extends BaseTi4Test {

    private Game game;
    private Player nekro;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("fog-leaks-test");
        nekro = game.addPlayer("nekro-user", "nekro");
        nekro.setFaction("nekro");
        nekro.setColor("red");
        nekro.addAbility("galactic_threat");
    }

    private static List<String> labels(List<Button> buttons) {
        return buttons.stream().map(Button::getLabel).toList();
    }

    // The preset confirmation used to print the faction from the button id; fog must show the colour instead.
    @Test
    void presetConfirmationNamesTheColourInFog() {
        assertThat(ButtonHelper.presetTargetName(game, "nekro")).isEqualTo("nekro");
        game.setFowMode(true);
        assertThat(ButtonHelper.presetTargetName(game, "nekro")).isEqualTo("red");
        // Strategy card targets stay as they are.
        assertThat(ButtonHelper.presetTargetName(game, "3")).isEqualTo("3");
    }

    // A faction-only "after" in the shared channel tells everyone that faction is in the game.
    @Test
    void factionAftersStayOutOfTheSharedFogChannel() {
        assertThat(labels(AgendaWhensAftersHelper.getAfterButtons(game)))
                .contains("Predict Outcome for Galactic Threat");

        game.setFowMode(true);
        assertThat(labels(AgendaWhensAftersHelper.getAfterButtons(game)))
                .doesNotContain("Predict Outcome for Galactic Threat");
        assertThat(labels(AgendaWhensAftersHelper.ownAfterButtons(game, nekro)))
                .containsExactly("Predict Outcome for Galactic Threat");
    }
}
