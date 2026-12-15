package ti4.service.info;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.i18n.SupportedLanguage;
import ti4.model.BreakthroughModel;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

// Every component display (/search, the map's player area panel, Player Info, cards-info) goes through
// ComponentCards. A card comes with whatever the faction extras place after it, each extra in the form its own
// /search shows it.
class ComponentCardsTest extends BaseTi4Test {

    private static final ComponentCards.View SEARCH = ComponentCards.View.search(SupportedLanguage.EN);

    private static String text(List<MessageEmbed> embeds) {
        return embeds.stream()
                .flatMap(embed -> Stream.concat(
                        Stream.of(embed.getTitle(), embed.getDescription()),
                        embed.getFields().stream().map(MessageEmbed.Field::getValue)))
                .filter(Objects::nonNull)
                .reduce("", (a, b) -> a + "\n" + b);
    }

    private static String breakthroughs(List<String> ids, ComponentCards.View view) {
        List<BreakthroughModel> models =
                ids.stream().map(Mapper::getBreakthrough).toList();
        return text(ComponentCards.breakthroughs(models, view));
    }

    private static String name(String unitId) {
        return Mapper.getUnit(unitId).getName();
    }

    @Test
    void breakthroughShowsTheLinkedUnit() {
        assertThat(breakthroughs(List.of("celdauribt"), SEARCH)).contains("The Celagrom");
    }

    @Test
    void breakthroughShowsTheOtherSideAndTheExtrasPlacedAfterIt() {
        assertThat(breakthroughs(List.of("arcanumbt"), SEARCH))
                .contains(Mapper.getBreakthrough("arcanumbtback").getText().substring(0, 40))
                .contains("Power Word: Fabricate");
    }

    // The Sowing flips into The Reaping only when the player becomes The Obsidian; they are separate cards.
    @Test
    void doesNotLinkTheSowingToTheReaping() {
        assertThat(breakthroughs(List.of("firmamentbt"), SEARCH)).doesNotContain("The Reaping");
    }

    // Listing both sides of a double-sided breakthrough shows each side once, not the pair twice.
    @Test
    void showsEachSideOnceWhenBothSidesAreListed() {
        String backText = Mapper.getBreakthrough("arcanumbtback").getText().substring(0, 40);
        String shown = breakthroughs(List.of("arcanumbt", "arcanumbtback"), SEARCH);
        assertThat(shown.indexOf(backText)).isEqualTo(shown.lastIndexOf(backText));
    }

    // Without a game there is no state to show; in a game the Mobilization Engine says where it is attached.
    @Test
    void showsGameStateOnlyWithAGame() {
        assertThat(breakthroughs(List.of("arvaxibt"), SEARCH)).doesNotContain("Not attached.");
        ComponentCards.View inGame = ComponentCards.View.inGame(new Game(), null, null, SupportedLanguage.EN);
        assertThat(breakthroughs(List.of("arvaxibt"), inGame)).contains("Not attached.");
    }

    @Test
    void extrasFollowEveryKindOfComponent() {
        assertThat(text(ComponentCards.unitIds(List.of("xin_mech"), SEARCH)))
                .contains(name("xin_mechsteel"), name("xin_mechstar"));
        assertThat(text(ComponentCards.techs(List.of("dsxing"), SEARCH)))
                .contains(Mapper.getTech("dsxingsteel").getName());
        assertThat(ComponentCards.abilities(List.of("intrigue"), SEARCH)).hasSizeGreaterThan(1);
    }

    // The in-game views (cards-info, Player Info, the map panel) carry the extras too.
    @Test
    void extrasFollowComponentsInAGame() {
        ComponentCards.View inGame = ComponentCards.View.inGame(new Game(), null, null, SupportedLanguage.EN);
        assertThat(text(ComponentCards.unitIds(List.of("xin_mech"), inGame))).contains(name("xin_mechsteel"));
    }

    // A component listed on its own is not shown a second time as the extra of another listed component.
    @Test
    void showsAnExtraOnceWhenItIsAlsoListed() {
        String shown = text(ComponentCards.unitIds(List.of("xin_mech", "xin_mechsteel"), SEARCH));
        String steel = name("xin_mechsteel");
        assertThat(shown.indexOf(steel)).isEqualTo(shown.lastIndexOf(steel));
    }
}
