package ti4.ai.explore;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.pressedId;
import static ti4.ai.AiTestGame.prompt;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.eval.RelicValue;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.strategy.ResearchPolicy;
import ti4.ai.tactical.TacticalRules;
import ti4.ai.turn.ComponentChoice;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// RelicActionRules.option offers the turn ranker the best relic component action (relic fragments, the Enigmatic
// Device or a relic's own ACTION) on the trade-good scale, without comparing it to the tactical plan or adding a
// stall term: the ranker does both once for every option.
class RelicActionRulesTest extends BaseTi4Test {

    private static final String MENU = "FFCC_nekro_componentAction";

    private AiTestGame test;
    private AiPrompt turn;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.nekroHome();
        test.aiIsActive("action");
        turn = prompt("turn", PromptSource.PUBLIC, NOW, "FFCC_nekro_tacticalAction", MENU, "FFCC_nekro_passForRound");
    }

    private Optional<ComponentChoice> option() {
        return RelicActionRules.option(test.context(turn), List.of(turn));
    }

    private void fragments(String... ids) {
        for (String id : ids) test.nekro.addFragment(id);
    }

    @Test
    void offersNothingWithoutFragmentsOrRelics() {
        assertThat(option()).isEmpty();
    }

    // Three fragments of one kind: the gain is the share of a relic draw the rule gives an early use, nothing is
    // spent on top, and no stall value is added.
    @Test
    void offersPurgingFragmentsAtTheEarlyUseValue() {
        fragments("crf1", "crf2", "crf3");

        ComponentChoice choice = option().orElseThrow();

        assertThat(choice.name()).isEqualTo("relic fragments");
        assertThat(choice.gain())
                .isEqualTo(RelicValue.draw(test.game, test.nekro) * FragmentRules.EARLY_USE_SHARE)
                .isEqualTo(FragmentRules.earlyUseValue(test.context(turn)));
        assertThat(choice.spend()).isZero();
        assertThat(choice.must()).isFalse();
    }

    // Without the component action button on this turn there is nothing to open.
    @Test
    void offersNothingWithoutTheComponentActionButton() {
        fragments("crf1", "crf2", "crf3");
        AiPrompt tacticalOnly = prompt("turn", PromptSource.PUBLIC, NOW, "FFCC_nekro_tacticalAction");

        assertThat(RelicActionRules.option(test.context(tacticalOnly), List.of(tacticalOnly)))
                .isEmpty();
    }

    // One relic component action a turn: once it is under way the option is gone.
    @Test
    void offersNothingOnceAComponentActionIsUnderWay() {
        fragments("crf1", "crf2", "crf3", "crf4", "crf5", "crf6");
        assertThat(RelicActionRules.beforePassing(test.context(turn), List.of(turn)))
                .isPresent();

        assertThat(option()).isEmpty();
    }

    // The same board where insteadOfTacticalAction leaves the fragments for a free planet next door: the option is
    // still offered, because the ranker, not the rule, compares it with the tactical plan.
    @Test
    void offersTheFragmentsEvenWhenTheTacticalPlanBeatsThem() {
        fragments("crf1", "crf2", "crf3");
        Tile home = test.game.getTileByPosition(AiTestGame.HOME);
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
        test.units(home, "space", test.nekro, UnitType.Dreadnought, 1);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 2);
        test.place("26", AiTestGame.neighbourOf(AiTestGame.HOME));

        assertThat(option()).isPresent();
        assertThat(RelicActionRules.insteadOfTacticalAction(test.context(turn), List.of(turn)))
                .isEmpty();
    }

    // option() must not write memory: no component flow started and no tactical plan remembered.
    @Test
    void leavesMemoryUntouched() {
        fragments("crf1", "crf2", "crf3");
        test.nekro.addRelic("dynamiscore");
        Map<String, String> before = test.memory.snapshot();

        assertThat(option()).isPresent();

        assertThat(test.memory.snapshot()).isEqualTo(before);
        assertThat(TacticalRules.rememberedPlan(test.context(turn))).isEmpty();
    }

    // take() opens the component actions and the fragment flow continues from there as before.
    @Test
    void takingTheFragmentsOpensTheMenuAndContinues() {
        fragments("crf1", "crf2", "crf3");
        ComponentChoice choice = option().orElseThrow();

        assertThat(pressedId(
                        choice.take().apply(test.context(turn), List.of(turn)).orElseThrow()))
                .isEqualTo(MENU);
        AiPrompt menu = prompt("menu", PromptSource.PUBLIC, NOW + 1, "FFCC_nekro_componentActionRes_getRelic_");
        assertThat(pressedId(RelicActionRules.next(test.context(menu)).orElseThrow()))
                .isEqualTo("FFCC_nekro_componentActionRes_getRelic_");
    }

    // A relic's ACTION is offered at its flow's net value, under the relic's name.
    @Test
    void offersTheDynamisCoreAtItsNetValue() {
        test.nekro.addRelic("dynamiscore");

        ComponentChoice choice = option().orElseThrow();

        assertThat(choice.name()).isEqualTo("Dynamis Core");
        assertThat(choice.gain()).isEqualTo(new DynamisCoreFlow().netValue(test.context(turn)));
        assertThat(choice.spend()).isZero();
        assertThat(choice.must()).isFalse();
        assertThat(pressedId(
                        choice.take().apply(test.context(turn), List.of(turn)).orElseThrow()))
                .isEqualTo(MENU);
        String relicButton = "FFCC_nekro_componentActionRes_relic_dynamiscore";
        AiPrompt relics = prompt("menu", PromptSource.PUBLIC, NOW + 1, relicButton);
        assertThat(pressedId(RelicActionRules.next(test.context(relics)).orElseThrow()))
                .isEqualTo(relicButton);
    }

    // An exhausted relic is not offered.
    @Test
    void offersNoExhaustedRelic() {
        test.nekro.addRelic("titanprototype");
        test.nekro.addExhaustedRelic("titanprototype");

        assertThat(option()).isEmpty();
    }

    // With several relics ready, the one with the highest net value is offered.
    @Test
    void offersTheBestReadyRelic() {
        test.nekro.addRelic("dynamiscore");
        test.nekro.addRelic("titanprototype");
        AiTurnContext context = test.context(turn);
        double core = new DynamisCoreFlow().netValue(context);
        double junior = new JuniorFlow().netValue(context);

        ComponentChoice choice = option().orElseThrow();

        assertThat(choice.gain()).isEqualTo(Math.max(core, junior));
        assertThat(choice.name()).isEqualTo(core >= junior ? "Dynamis Core" : "JR-XS455-O");
    }

    // Fragments and a relic together: the one with the higher gain minus spend is offered.
    @Test
    void offersTheBestOfTheChainedFlows() {
        fragments("crf1", "crf2", "crf3");
        test.nekro.addRelic("dynamiscore");
        AiTurnContext context = test.context(turn);
        double fragments =
                FragmentRules.option(context, List.of(turn)).orElseThrow().gain();
        double relic = RelicFlows.option(context, List.of(turn)).orElseThrow().gain();

        ComponentChoice choice = option().orElseThrow();

        assertThat(choice.gain()).isEqualTo(Math.max(fragments, relic));
    }

    // Enigmatic Device: the gain is the best researchable technology, the spend the 6 resources the rule charges, so
    // gain minus spend is the net value insteadOfTacticalAction compares with the tactical plan today.
    @Test
    void offersTheEnigmaticDeviceAtTheResearchValueLessSixResources() {
        AiTestGame sol = solWithTheDevice();
        Player seat = sol.sol;
        AiPrompt solTurn = solTurn();

        ComponentChoice choice = RelicActionRules.option(solContext(sol, solTurn), List.of(solTurn))
                .orElseThrow();

        double research = ResearchPolicy.bestResearchable(sol.game, seat)
                .map(alias -> ResearchPolicy.researchValue(sol.game, seat, alias))
                .orElseThrow();
        assertThat(choice.name()).isEqualTo("Enigmatic Device");
        assertThat(choice.gain()).isEqualTo(research);
        assertThat(choice.spend()).isEqualTo(EnigmaticDeviceRules.researchCost(sol.game));
        assertThat(choice.toOption().key()).isEqualTo(research - EnigmaticDeviceRules.researchCost(sol.game));
        assertThat(choice.must()).isFalse();
        assertThat(pressedId(choice.take()
                        .apply(solContext(sol, solTurn), List.of(solTurn))
                        .orElseThrow()))
                .isEqualTo("FFCC_sol_componentAction");
    }

    // Without 6 resources to spare the device cannot research, so it is not offered.
    @Test
    void offersNoEnigmaticDeviceWithoutTheResources() {
        AiTestGame sol = solWithTheDevice();
        sol.sol.getPlanets().forEach(sol.sol::exhaustPlanet);
        AiPrompt solTurn = solTurn();

        assertThat(RelicActionRules.option(solContext(sol, solTurn), List.of(solTurn)))
                .isEmpty();
    }

    // The EnigmaticDeviceRulesTest board: Sol holds Jord and Lodor (7 resources) and Antimass Deflectors, which makes
    // Gravity Drive researchable.
    private static AiTestGame solWithTheDevice() {
        AiTestGame sol = AiTestGame.withSolAi();
        sol.place("01", "304");
        sol.place("26", "305");
        sol.sol.addPlanet("jord");
        sol.sol.addPlanet("lodor");
        sol.sol.addRelic("enigmaticdevice");
        sol.isActive(sol.sol, "action");
        return sol;
    }

    private static AiPrompt solTurn() {
        return prompt("turn", PromptSource.PUBLIC, NOW, "FFCC_sol_componentAction", "FFCC_sol_passForRound");
    }

    private static AiTurnContext solContext(AiTestGame sol, AiPrompt solTurn) {
        return sol.contextFor(sol.sol, Set.of(), NOW, solTurn);
    }
}
