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

    // Ta's designs are attachments, not cards in the faction data, so they come from the extras.
    @Test
    void taShowsItsDesigns() {
        assertThat(shownText("ta"))
                .contains("Design: Abundance", "Design: Prestige", "Design: Transpose", "Grand Design");
    }

    // The throne planets and Aurelion Station are planet cards, not cards in the faction data.
    // The Aurelion unit is already on the back of Lost Throne, so it must not be listed again.
    @Test
    void thronesShowsItsThronePlanets() {
        String text = shownText("thrones");

        assertThat(text).contains("Cineron", "Gyraxis", "Lethara", "Skarnath", "Throne of Pride");
        assertThat(text.split("_Aurelion_", -1)).hasSize(2);
    }

    // The Deep's planet card isn't in its Deep Space tile, so it comes from the extras.
    @Test
    void deepShowsItsPlanetCard() {
        assertThat(shownText("deep")).contains("The Deep (3/1)").doesNotContain("null");
    }

    // Planet cards a faction gains from an ability, tech, breakthrough or flipped unit live outside its home system.
    @Test
    void factionsShowPlanetCardsTheyGainOutsideTheirHomeSystem() {
        assertThat(shownText("arcanum")).contains("Fabricate Station");
        assertThat(shownText("clade")).contains("Gamma Irridius");
        assertThat(shownText("deep")).contains("The Deep, Ascended");
        assertThat(shownText("drahn")).contains("Nevermore");
        assertThat(shownText("keleresplus")).contains("Custodia Vigilia (Plus)");
        assertThat(shownText("stoneborn")).contains("Mobile Mountain");
        assertThat(shownText("veylor")).contains("Inner Sanctum");
    }

    // Keleres shows its Thunder's Edge cards: Executive Order replaces the old I.I.H.Q. tech,
    // which is now the breakthrough that grants Custodia Vigilia.
    @Test
    void keleresShowsItsThundersEdgeComponents() {
        for (String keleres : List.of("keleresa", "keleresm", "keleresx")) {
            String text = shownText(keleres);

            assertThat(text).contains("Executive Order", "Custodia Vigilia (2/3)");
            assertThat(text.split("I\\.I\\.H\\.Q\\. Modernization", -1)).hasSize(2);
        }
    }

    // Thunder's Edge games give Xxcha the updated hero, so that's the one shown.
    @Test
    void xxchaShowsItsThundersEdgeHero() {
        assertThat(shownText("xxcha"))
                .contains(Mapper.getLeader("xxchahero-te").getAbilityText().substring(0, 40))
                .doesNotContain(Mapper.getLeader("xxchahero").getAbilityText().substring(0, 40));
    }

    // These factions pick their hero at setup from heroes that aren't on their faction sheet.
    @Test
    void factionsShowEveryHeroTheyCanPick() {
        assertThat(shownText("keleresplus"))
                .contains(Mapper.getLeader("keleresplusheroargent").getName());
        assertThat(shownText("drahn"))
                .contains(Mapper.getLeader("drahnheroarborec").getName());
        assertThat(shownText("councilors"))
                .contains(
                        Mapper.getLeader("councilorsheroeric").getName(),
                        Mapper.getLeader("councilorsheroterk").getName());
    }

    // Stoneborn's relic fragments are explore cards drawn by Trovantous, not cards in the faction data.
    @Test
    void stonebornShowsItsFragments() {
        assertThat(shownText("stoneborn"))
                .contains(
                        "Stoneborn Cultural Fragment",
                        "Stoneborn Hazardous Fragment",
                        "Stoneborn Industrial Fragment",
                        "Stoneborn Unknown Fragment");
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
