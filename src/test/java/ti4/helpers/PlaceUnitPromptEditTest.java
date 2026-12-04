package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class PlaceUnitPromptEditTest {

    // genericPlaceUnit before the change, copied as the oracle. It posted "Placed 2 infantry on X." and deleted the
    // prompt instead of editing it when this returned true.
    private static boolean oldPostsPlacedTwoInfantry(String content, String playerRep, String successMessage) {
        String editedMessage = content;
        if (editedMessage.contains("Produced")) {
            editedMessage += "\n " + successMessage;
        } else {
            editedMessage = playerRep + " " + successMessage;
        }
        return editedMessage.contains("place 2 infantry");
    }

    // Text a prompt carries when one of its place_ buttons is pressed: what each place_ producer posts, and what
    // genericPlaceUnit and Reset Build edit it to. The "place 2 infantry" prompts (Orbital Drop, Muster Manheim,
    // Valhavn agent, Swarm genome) all use placeOneNDone_ or their own ids, never place_.
    private static final List<String> PLACE_PROMPTS = List.of(
            "<@1>, use the buttons to produce up to 4 units in Jord (001) for _Mobilization_.You have available to"
                    + " you to spend: Jord <:r4:1><:i2:2>, and 3 trade goods.",
            "<@1>, please use the buttons to produce.You have available to you to spend:  No readied planets and"
                    + " 0 trade goods.",
            "Produce Units",
            "__Produce Units__",
            "<@1> Use the buttons to produce units. ",
            "<@1>, if you placed this space dock via **Construction**, you may use its PRODUCTION ability"
                    + " immediately in Jord (001) via **Quantum Fabrication**.",
            "Produce 2 different ship types that a neighbor owns in this system. Their cost is reduced by 2.",
            "<@1>, please choose the planet you wish to put your PDS on for **Construction**.",
            "<@1>, you have a _Construction Rider_ to resolve. Please choose the planet you wish to place your space"
                    + " dock on.",
            "Sol is producing units in Jord (001) on the planet Jord.\n> <:infantry:1><:infantry:1>\n",
            "");

    private static final List<String> SUCCESS_MESSAGES = List.of(
            "Produced 2 infantry on Jord.",
            "Produced 2 infantry in space.",
            "Produced 1 mech on Jord.",
            "Produced 1 infantry in space.",
            "Produced 2 fighters in tile Sol (001).",
            "Produced 2 destroyers in tile Sol (001).",
            "Produced 1 carrier in tile Sol (001).",
            "Placed 1 space dock on Jord.",
            "Placed 1 space dock in the space area of the Jord system.",
            "Placed 1 PDS on Jord.");

    @Test
    void theOldPlacedTwoInfantryBranchNeverFiredForAnyPlacePrompt() {
        for (String prompt : PLACE_PROMPTS) {
            for (String successMessage : SUCCESS_MESSAGES) {
                for (String playerRep : List.of("<:sol:1> Sol", "red")) {
                    assertThat(oldPostsPlacedTwoInfantry(prompt, playerRep, successMessage))
                            .as("%s | %s", prompt, successMessage)
                            .isFalse();
                }
            }
        }
    }

    @Test
    void theOracleIsLiveOnlyForTextNoPlacePromptCarries() {
        // Sanity check that the oracle can fire at all: it needs both words in the prompt text.
        assertThat(oldPostsPlacedTwoInfantry(
                        "Produced 1 infantry. Please choose the planet you wish to place 2 infantry on.",
                        "red",
                        "Produced 2 infantry on Jord."))
                .isTrue();
    }
}
