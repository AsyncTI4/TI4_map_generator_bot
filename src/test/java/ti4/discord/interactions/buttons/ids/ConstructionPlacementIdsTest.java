package ti4.discord.interactions.buttons.ids;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Test;
import ti4.discord.interactions.routing.ComponentIdEnvelope;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class ConstructionPlacementIdsTest extends BaseTi4Test {

    // genericPlaceUnit before ConstructionPlacementIds, copied as the oracle: the Construction branch ran for a
    // space dock, PDS or monument when the prompt mentioned construction.
    private static boolean oldConstructionPrompt(String promptContent) {
        return promptContent.toLowerCase().contains("construction");
    }

    private static final String CC_NOTE = "\n-# It will place a command token in the system as well.";

    @Test
    void everyPromptThatNowCarriesTheConstructionIdMatchedTheOldCheck() {
        List<String> prompts = new ArrayList<>();
        // ButtonHelperSCs.construction (construction_<unit>), with and without the command-token note, Fog of War
        // only changes the player representation.
        for (String unitName : List.of("PDS", "Space Dock", "Monument", "Raider Stronghold")) {
            String prompt =
                    "<@1>, please choose the planet you wish to put your " + unitName + " on for **Construction**.";
            prompts.add(prompt);
            prompts.add(prompt + CC_NOTE);
        }
        // AgendaHelper, Construction Rider.
        prompts.add("<@1>, you have a _Construction Rider_ to resolve. Please choose the planet you wish to place your"
                + " space dock on.");
        prompts.add("red, you have a _Construction Rider_ to resolve. Please choose the planet you wish to place your"
                + " space dock on.");

        for (String prompt : prompts) {
            assertThat(oldConstructionPrompt(prompt)).as(prompt).isTrue();
        }
    }

    @Test
    void constructionIdsRouteBackToTheSamePlacement() {
        for (String placeId : List.of("place_sd_jord", "place_pds_mr", "place_monument_meer", "place_spacedock_jord")) {
            String raw = ComponentIdEnvelope.ownedBy("sol") + placeId;
            String marked = ConstructionPlacementIds.forConstructionPrompt(raw);
            String handlerId = ComponentIdEnvelope.decode(marked).handlerId();

            assertThat(marked)
                    .isEqualTo(ComponentIdEnvelope.ownedBy("sol") + "place_construction_"
                            + placeId.substring("place_".length()));
            assertThat(handlerId).startsWith(ConstructionPlacementIds.PREFIX);
            assertThat(ConstructionPlacementIds.toPlaceId(handlerId)).isEqualTo(placeId);
            // AddUnitService skips the Cenotaph offer for ids containing "place_"; the marked ids still do.
            assertThat(marked).contains("place_");
        }
    }

    @Test
    void markingKeepsLabelsAndAMutableListForTheUndoButton() {
        List<Button> buttons = new ArrayList<>(List.of(
                Button.success(ComponentIdEnvelope.ownedBy("sol") + "place_sd_jord", "Jord"),
                Button.success(ComponentIdEnvelope.ownedBy("sol") + "place_sd_moll_primus", "Moll Primus")));

        List<Button> marked = ConstructionPlacementIds.forConstructionPrompt(buttons);

        assertThat(marked).isInstanceOf(ArrayList.class);
        assertThat(marked).extracting(Button::getLabel).containsExactly("Jord", "Moll Primus");
        assertThat(marked)
                .extracting(Button::getCustomId)
                .containsExactly("FFCC_sol_place_construction_sd_jord", "FFCC_sol_place_construction_sd_moll_primus");
    }

    @Test
    void longestIdsStayWithinDiscordsCustomIdLimit() {
        String longestFaction = Mapper.getFactionIDs().stream()
                .max(Comparator.comparingInt(String::length))
                .orElseThrow();
        String longestPlanet = Mapper.getPlanetRepresentations().keySet().stream()
                .max(Comparator.comparingInt(String::length))
                .orElseThrow();
        String raw = ComponentIdEnvelope.ownedBy(longestFaction) + "place_monument_" + longestPlanet;

        assertThat(ConstructionPlacementIds.forConstructionPrompt(raw).length()).isLessThanOrEqualTo(100);
    }
}
