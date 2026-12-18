package ti4.discord.interactions.buttons.handlers.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the show-map prompts and buttons, written as the old English literals. */
class ShowGameButtonHandlerTextTest extends BaseTi4Test {

    private static String en(String key) {
        return Msg.of(key).build(SupportedLanguage.EN);
    }

    @Test
    void mapPromptsMatch() {
        assertThat(en("common.showGame.classic.button")).isEqualTo("Classic Map");
        assertThat(en("common.showGame.previewV2.button")).isEqualTo("Player Area V2 (only you)");
        assertThat(en("common.showGame.whichPart")).isEqualTo("Which part of the map do you want to see?");
        assertThat(en("turn.startButtons.showMap.button")).isEqualTo("Show Map");
        assertThat(en("common.showGame.playerStats.button")).isEqualTo("Show Player Stats");
        assertThat(en("common.showGame.fullMap.button")).isEqualTo("Show Full Map");
        assertThat(en("common.showGame.noGame")).isEqualTo("Could not find a game for this channel.");
    }
}
