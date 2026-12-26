package ti4.ai.component;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.HOME;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.prompt;

import java.util.Arrays;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

// One choice per faction where picking the wrong button would hurt; the plain "press it" buttons are covered by
// ChoiceRulesTest and by the self-play line-ups.
class FactionKitChoicesTest extends BaseTi4Test {

    private static final String SEAT = "7100000555555555";
    private static final String SPACE = "space";

    private AiTestGame test;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
    }

    private Player seat(String faction) {
        Player seat = test.addSeat(SEAT, faction, "red");
        seat.setAbilities(new java.util.HashSet<>(Mapper.getFaction(faction).getAbilities()));
        Mapper.getFaction(faction).getLeaders().forEach(seat::addLeader);
        test.isActive(seat, "action");
        return seat;
    }

    private Optional<String> choose(Player seat, String... handlers) {
        String[] owned = Arrays.stream(handlers)
                .map(handler ->
                        handler.startsWith("deleteButtons") ? handler : "FFCC_" + seat.getFaction() + "_" + handler)
                .toArray(String[]::new);
        return FactionKits.choose(test.contextFor(
                        seat, java.util.Set.of(), NOW, prompt("offer", PromptSource.PUBLIC, NOW, owned)))
                .map(AiTestGame::pressedId)
                .map(id -> id.replace("FFCC_" + seat.getFaction() + "_", ""));
    }

    @Test
    void vuilraithCapturesTheMostExpensiveUnit() {
        Player cabal = seat("cabal");

        assertThat(choose(cabal, "cabalAgentCapture_infantry_sol", "cabalAgentCapture_dreadnought_sol"))
                .contains("cabalAgentCapture_dreadnought_sol");
    }

    @Test
    void nomadStoresNothingWithoutEnoughTradeGoods() {
        Player nomad = seat("nomad");

        assertThat(choose(nomad, "exhaustAgent_nomadagentartuno_1")).isEmpty();
        assertThat(choose(nomad, "exhaustAgent_nomadagentartuno_3")).contains("exhaustAgent_nomadagentartuno_3");
    }

    @Test
    void ralNelGivesItsCardToARivalNeverToItself() {
        Player ralnel = seat("ralnel");

        assertThat(choose(ralnel, "handleRalNelAgentPt2_12_ralnel")).isEmpty();
        assertThat(choose(ralnel, "handleRalNelAgentPt2_12_sol", "handleRalNelAgentPt2_12_ralnel"))
                .contains("handleRalNelAgentPt2_12_sol");
    }

    // Opening an empty Data Skimmer again and again once kept Ral Nel from ever passing.
    @Test
    void ralNelOpensDataSkimmerOnlyWhenItHoldsCards() {
        Player ralnel = seat("ralnel");
        ralnel.addBreakthrough("ralnelbt");
        ralnel.setBreakthroughUnlocked("ralnelbt", true);

        assertThat(choose(ralnel, "dataSkimmer_page0")).isEmpty();
        test.game.getDiscardACStatus().put("sabo1", ti4.helpers.ActionCardHelper.ACStatus.ralnelbt);
        assertThat(choose(ralnel, "dataSkimmer_page0")).contains("dataSkimmer_page0");
    }

    @Test
    void deepwroughtCoexistsOnlyWhenOutnumbered() {
        Player deepwrought = seat("deepwrought");
        Tile lodor = test.place("26", HOME);
        test.units(lodor, "lodor", deepwrought, UnitType.Infantry, 3);
        test.units(lodor, "lodor", test.sol, UnitType.Infantry, 1);

        assertThat(choose(deepwrought, "enterCoexistence_lodor", "deleteButtons"))
                .contains("deleteButtons");

        test.units(lodor, "lodor", test.sol, UnitType.Infantry, 4);
        assertThat(ChoiceRules.next(
                                test.contextFor(
                                        deepwrought,
                                        java.util.Set.of(),
                                        NOW,
                                        prompt(
                                                "again",
                                                PromptSource.PUBLIC,
                                                NOW,
                                                "FFCC_deepwrought_enterCoexistence_lodor",
                                                "deleteButtons")),
                                new ti4.ai.deepwrought.DeepwroughtKit().choices())
                        .map(AiTestGame::pressedId))
                .contains("FFCC_deepwrought_enterCoexistence_lodor");
    }

    @Test
    void mahactNeverMovesItsOwnFleetWithBenediction() {
        Player mahact = seat("mahact");
        String beside = AiTestGame.neighbourOf(HOME);
        Tile from = test.place("26", HOME);
        Tile into = test.place("27", beside);
        test.units(from, SPACE, test.sol, UnitType.Dreadnought, 2);
        test.units(into, SPACE, test.nekro, UnitType.Dreadnought, 2);

        assertThat(choose(mahact, "benedictionStep1_" + HOME)).contains("benedictionStep1_" + HOME);

        test.units(into, SPACE, mahact, UnitType.Cruiser, 1);
        assertThat(ChoiceRules.next(
                        test.contextFor(
                                mahact,
                                java.util.Set.of(),
                                NOW,
                                prompt("two", PromptSource.PUBLIC, NOW, "FFCC_mahact_benedictionStep1_" + HOME)),
                        new ti4.ai.mahact.MahactKit().choices()))
                .isEmpty();
    }
}
