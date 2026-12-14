package ti4.service.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.discord.interactions.buttons.ids.DoneLandingIds;
import ti4.game.Game;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

class FinishLandingEchoTest extends BaseTi4Test {

    private static String finishMovementMessage(boolean movedAllUnits) {
        return TacticalMessages.render(
                TacticalActionService.finishMovementMessage(movedAllUnits), SupportedLanguage.EN, new Game());
    }

    private static final String MOVED_ALL = "Moved all units to the space area.";
    private static final String NOTHING_MOVED =
            "Nothing moved. Use buttons to decide if you wish to build (if you can), or finish the activation.";

    // doneLanding before DoneLandingIds, copied as the oracle: echo the prompt unless it says "Moved all units".
    private static boolean oldEchoes(String promptContent) {
        return !promptContent.contains("Moved all units to the space area.");
    }

    @Test
    void finishMovementPromptsKeepTheirOldText() {
        assertThat(finishMovementMessage(true)).isEqualTo(MOVED_ALL);
        assertThat(finishMovementMessage(false)).isEqualTo(NOTHING_MOVED);
    }

    @Test
    void finishMovementPromptsDecideTheEchoLikeTheirText() {
        for (boolean movedAllUnits : List.of(true, false)) {
            String prompt = finishMovementMessage(movedAllUnits);
            String doneLanding = DoneLandingIds.of("305", movedAllUnits);

            assertThat(DoneLandingIds.echoesPrompt(doneLanding))
                    .as("prompt: %s", prompt)
                    .isEqualTo(oldEchoes(prompt));
        }
    }

    @Test
    void otherLandingPromptsStillEcho() {
        // Every other producer of doneLanding_ buttons, with the text the prompt carries when Done is pressed:
        // /add_units and /land_units, the Zelian agent, and the Mirveda commander and Combat Drones edits, which
        // replace the prompt text and rebuild the landing buttons without the flag.
        List<String> prompts = List.of(
                "<@1> you can use these buttons to land troops if necessary",
                "<@1>, you may now land troops in Jord (001).",
                "<:mirveda:1> turned 2 infantry into 2 fighters using Assault Machina, the Mirveda commander.",
                "<:sol:1> turned 1 fighter into 1 infantry using their **Combat Drones** ability.",
                "red turned 0 infantry into 0 fighters using Assault Machina, the Mirveda commander.");
        for (String prompt : prompts) {
            assertThat(DoneLandingIds.echoesPrompt(DoneLandingIds.of("305", false)))
                    .as("prompt: %s", prompt)
                    .isEqualTo(oldEchoes(prompt));
        }
    }

    @Test
    void landingClicksKeepThePromptTextSoTheFlagCarriesOver() {
        // landUnits_, spaceUnits_, refreshLandingButtons, the Khrask commander and the Atokera hero re-post the same
        // content and rebuild the buttons with the flag read from the message, so the decision stays the same.
        for (boolean movedAllUnits : List.of(true, false)) {
            String prompt = finishMovementMessage(movedAllUnits);
            String rebuilt = DoneLandingIds.of("305", movedAllUnits);
            assertThat(DoneLandingIds.echoesPrompt(rebuilt)).isEqualTo(oldEchoes(prompt));
        }
    }

    @Test
    void doneLandingIdsPostedBeforeTheChangeEcho() {
        // Display only: an old "Moved all units" prompt is echoed once more after deploy.
        assertThat(DoneLandingIds.echoesPrompt("doneLanding_305")).isTrue();
        assertThat(DoneLandingIds.echoesPrompt("doneLanding")).isTrue();
    }
}
