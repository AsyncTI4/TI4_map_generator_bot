package ti4.service.info;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import org.junit.jupiter.api.Test;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class FactionComponentsServiceTest extends BaseTi4Test {

    // Placeholder factions (Twilight's Fall, Franken, TK Nova) have no home system, starting tech or fleet,
    // so every card type must cope with missing data instead of throwing.
    @Test
    void buildsComponentCardsForEveryFaction() {
        List<String> failures = new ArrayList<>();
        for (String faction : Mapper.getFactionIDs()) {
            try {
                FactionComponentsService.cards(faction, true);
            } catch (RuntimeException e) {
                failures.add(faction + ": " + e);
            }
        }
        assertThat(failures).isEmpty();
    }

    // An extra anchored to a card the faction doesn't show would silently vanish from the dump.
    @Test
    void everyExtraIsAnchoredToAShownCard() {
        List<String> failures = new ArrayList<>();
        for (FactionComponentExtras extras : FactionComponentExtrasCatalog.EXTRAS) {
            Set<String> unplaced = FactionComponentsService.unplacedExtraAnchors(extras.faction());
            if (!unplaced.isEmpty()) {
                failures.add(extras.faction() + ": " + unplaced);
            }
        }
        assertThat(failures).isEmpty();
    }

    // Xin's Intrigue cards live in code, not card data, so they come from the extras.
    @Test
    void xinShowsEveryIntrigueCard() {
        String text = shownText("xin");

        assertThat(text).contains("Levy", "Intervention", "Omen", "Recruit", "Gambit");
        assertThat(text).contains("Commission", "Legislation", "Cosmos", "Secure", "Mandate");
    }

    // Both monuments flip, so both sides are shown.
    @Test
    void flippingMonumentsShowBothSides() {
        assertThat(shownText("toldar", true)).contains("The People's Temple", "Charnel Fane");
        assertThat(shownText("zealots", true)).contains("Vault Of New Phrad", "Reliquat Unleashed");
    }

    // Call of the Haunted's Pantheon leaders aren't on the Revenant faction sheet, so they come from the extras.
    @Test
    void revenantShowsEveryPantheonAndItsLeaders() {
        String text = shownText("revenant");

        assertThat(text)
                .contains(
                        "Pantheon of Exploration",
                        "Pantheon of War",
                        "Pantheon of Production",
                        "Pantheon of Wisdom",
                        "Pantheon of the People");
        for (String leader : List.of("revenantstonebornagent", "revenantveylorcommander", "revenantthurvialihero")) {
            assertThat(text).contains(Mapper.getLeader(leader).getName());
        }
    }

    private static String shownText(String faction) {
        return shownText(faction, false);
    }

    private static String shownText(String faction, boolean showMonument) {
        return FactionComponentsService.cards(faction, showMonument).stream()
                .flatMap(List::stream)
                .filter(TextDisplay.class::isInstance)
                .map(component -> ((TextDisplay) component).getContent())
                .reduce("", (a, b) -> a + "\n" + b);
    }
}
