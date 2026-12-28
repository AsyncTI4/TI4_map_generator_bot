package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.pressedId;
import static ti4.ai.AiTestGame.prompt;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.explore.ExplorationRules;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CheckDistanceHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

// Each test sets up the game state the bot would be in at one step of a tactical action and checks the single
// button the AI presses next.
class TacticalRulesTest extends BaseTi4Test {

    private AiTestGame test;
    private Tile home;
    private String target;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        home = test.nekroHome();
        target = AiTestGame.neighbourOf(AiTestGame.HOME);
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
        test.units(home, "space", test.nekro, UnitType.Dreadnought, 1);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 2);
        test.place("26", target);
        test.aiIsActive("action");
    }

    @Test
    void startsATacticalActionFromTheTurnButtons() {
        AiPrompt turn =
                prompt("turn", PromptSource.PUBLIC, NOW, "FFCC_nekro_tacticalAction", "FFCC_nekro_strategicAction_1");

        assertThat(pressedId(TacticalRules.start(test.context(turn)).orElseThrow()))
                .isEqualTo("FFCC_nekro_tacticalAction");
    }

    // The system picker names no player; the AI recognises it because it appears during its own turn.
    @Test
    void activatesThePlannedSystemAndRemembersThePlan() {
        AiPrompt picker = prompt("picker", PromptSource.PUBLIC, NOW, "ringTile_" + target, "getTilesThisFarAway_2");

        assertThat(pressedId(TacticalRules.start(test.context(picker)).orElseThrow()))
                .isEqualTo("ringTile_" + target);
        assertThat(test.memory.get(TacticalRules.PLAN_KEY + test.context().turnKey()))
                .isPresent();
    }

    // A picker with more than 25 systems is split over several messages. The planned system can be in an earlier
    // message than the newest one, which only holds the rest of the list and the distance buttons.
    @Test
    void findsThePlannedSystemInAnEarlierPartOfASplitPicker() {
        AiPrompt firstPart =
                prompt("picker-1", PromptSource.PUBLIC, NOW - 100, "getTilesThisFarAway_0", "ringTile_" + target);
        AiPrompt secondPart = prompt("picker-2", PromptSource.PUBLIC, NOW, "ringTile_000", "getTilesThisFarAway_2");

        assertThat(pressedId(
                        TacticalRules.start(test.context(firstPart, secondPart)).orElseThrow()))
                .isEqualTo("ringTile_" + target);
    }

    // When the planned system never shows up, the AI picks the best system the picker does offer instead of handing
    // the picker to the table, where a self-play game would keep paging through distances forever.
    @Test
    void activatesTheBestOfferedSystemWhenThePlannedOneCannotBeFound() {
        TacticalRules.remember(test.context(), new TacticalPlan(Kind.EXPAND, "999", List.of(), Map.of(), 2.0));
        test.memory.put(TacticalRules.PICKER_PRESSES_KEY + test.context().turnKey(), "4");
        AiPrompt picker = prompt("picker", PromptSource.PUBLIC, NOW, "ringTile_" + target, "getTilesThisFarAway_2");

        assertThat(pressedId(TacticalRules.start(test.context(picker)).orElseThrow()))
                .isEqualTo("ringTile_" + target);
        assertThat(TacticalRules.rememberedPlan(test.context()).map(TacticalPlan::target))
                .contains(target);
    }

    // Its command token already lies in the remembered system, so no picker will ever offer it. The AI plans again
    // instead of looking for that system (four self-play games of 2026-12-27 lost time to the fallback this way).
    @Test
    void plansAgainWhenTheRememberedSystemCanNoLongerBeActivated() {
        String locked = "201";
        test.place("46", locked).addCC(Mapper.getCCID(test.nekro.getColor()));
        assertThat(ButtonHelper.canActivateTile(test.game, test.nekro, test.game.getTileByPosition(locked)))
                .isFalse();
        TacticalRules.remember(test.context(), new TacticalPlan(Kind.EXPAND, locked, List.of(), Map.of(), 2.0));
        AiPrompt picker = prompt("picker", PromptSource.PUBLIC, NOW, "getTilesThisFarAway_1");

        assertThat(pressedId(TacticalRules.start(test.context(picker)).orElseThrow()))
                .isEqualTo("getTilesThisFarAway_1");
        assertThat(TacticalRules.rememberedPlan(test.context()).map(TacticalPlan::target))
                .contains(target);
    }

    // The distance menu shows one distance at a time, so a system 6 tiles away takes 6 presses. The AI used to give up
    // after 4, with the button for the next distance still in front of it.
    @Test
    void walksTheDistanceMenuAllTheWayToAFarSystem() {
        String farSystem = "310";
        for (String position : List.of("201", "101", "000", "104", "207", farSystem)) test.place("46", position);
        Map<String, Integer> distances =
                CheckDistanceHelper.getTileDistancesRelativeToAllYourUnlockedTiles(test.game, test.nekro);
        assertThat(distances).containsEntry(farSystem, 6);
        TacticalRules.remember(test.context(), new TacticalPlan(Kind.EXPAND, farSystem, List.of(), Map.of(), 2.0));

        List<String> pressed = new ArrayList<>();
        AiPrompt picker =
                prompt("picker-0", PromptSource.PUBLIC, NOW, "ringTile_" + AiTestGame.HOME, "getTilesThisFarAway_1");
        for (int distance = 1; distance <= 6; distance++) {
            pressed.add(pressedId(TacticalRules.start(test.context(picker)).orElseThrow()));
            picker = distancePage(distances, distance);
        }
        pressed.add(pressedId(TacticalRules.start(test.context(picker)).orElseThrow()));

        assertThat(pressed)
                .containsExactly(
                        "getTilesThisFarAway_1",
                        "getTilesThisFarAway_2",
                        "getTilesThisFarAway_3",
                        "getTilesThisFarAway_4",
                        "getTilesThisFarAway_5",
                        "getTilesThisFarAway_6",
                        "ringTile_" + farSystem);
    }

    // One page of the bot's distance menu: the previous distance, the systems at this distance, the next distance.
    private static AiPrompt distancePage(Map<String, Integer> distances, int distance) {
        List<String> ids = new ArrayList<>();
        ids.add("getTilesThisFarAway_" + (distance - 1));
        distances.forEach((position, away) -> {
            if (away == distance) ids.add("ringTile_" + position);
        });
        if (distances.containsValue(distance + 1)) ids.add("getTilesThisFarAway_" + (distance + 1));
        return prompt("picker-" + distance, PromptSource.PUBLIC, NOW, ids.toArray(String[]::new));
    }

    @Test
    void movesThePlannedUnitsOneAtATimeThenConcludes() {
        activate();
        AiPrompt list = prompt(
                "list",
                PromptSource.PUBLIC,
                NOW,
                "FFCC_nekro_tacticalMoveFrom_" + AiTestGame.HOME,
                "FFCC_nekro_concludeMove_" + target);
        assertThat(pressedId(TacticalRules.continueAction(test.context(list)).orElseThrow()))
                .isEqualTo("FFCC_nekro_tacticalMoveFrom_" + AiTestGame.HOME);

        AiPrompt units = prompt(
                "units",
                PromptSource.PUBLIC,
                NOW + 10,
                "FFCC_nekro_unitTacticalMove_301_1_cv_black",
                "FFCC_nekro_unitTacticalMove_301_1_dn_black",
                "FFCC_nekro_unitTacticalMove_301_1_gf_mordaiii_black",
                "FFCC_nekro_unitTacticalMove_301_2_gf_mordaiii_black",
                "FFCC_nekro_doneWithOneSystem_301");
        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(list, units)).orElseThrow()))
                .isEqualTo("FFCC_nekro_unitTacticalMove_301_1_cv_black");

        stage("301-space", UnitType.Carrier, 1);
        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(list, units)).orElseThrow()))
                .isEqualTo("FFCC_nekro_unitTacticalMove_301_1_gf_mordaiii_black");

        stage("301-mordaiii", UnitType.Infantry, 1);
        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(list, units)).orElseThrow()))
                .isEqualTo("FFCC_nekro_doneWithOneSystem_301");

        AiPrompt backToList = prompt(
                "units",
                PromptSource.PUBLIC,
                NOW + 10,
                "FFCC_nekro_tacticalMoveFrom_301",
                "FFCC_nekro_concludeMove_" + target);
        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(backToList)).orElseThrow()))
                .isEqualTo("FFCC_nekro_concludeMove_" + target);
    }

    @Test
    void landsThenFinishesLandingThenConcludes() {
        activate();
        Tile tile = test.game.getTileByPosition(target);
        test.units(tile, "space", test.nekro, UnitType.Carrier, 1);
        test.units(tile, "space", test.nekro, UnitType.Infantry, 1);
        AiPrompt landing = prompt(
                "landing",
                PromptSource.PUBLIC,
                NOW,
                "FFCC_nekro_landUnits_" + target + "_1gf_lodor_black",
                "FFCC_nekro_doneLanding_" + target + "_movedAll");
        assertThat(pressedId(TacticalRules.continueAction(test.context(landing)).orElseThrow()))
                .isEqualTo("FFCC_nekro_landUnits_" + target + "_1gf_lodor_black");

        tile.removeUnit("space", Units.getUnitKey(UnitType.Infantry, "black"), 1);
        test.units(tile, "lodor", test.nekro, UnitType.Infantry, 1);
        assertThat(pressedId(TacticalRules.continueAction(test.context(landing)).orElseThrow()))
                .isEqualTo("FFCC_nekro_doneLanding_" + target + "_movedAll");

        AiPrompt conclude = prompt("conclude", PromptSource.PUBLIC, NOW + 10, "FFCC_nekro_doneWithTacticalAction");
        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(conclude)).orElseThrow()))
                .isEqualTo("FFCC_nekro_doneWithTacticalAction");
    }

    // The bot gives Lodor to Nekro, and offers to explore it, the moment the infantry lands. Under the rules every unit
    // is committed to its planet and every combat is over before any planet is explored, so it finishes landing first.
    @Test
    void finishesLandingBeforeExploring() {
        activate();
        Tile tile = test.game.getTileByPosition(target);
        test.units(tile, "space", test.nekro, UnitType.Carrier, 1);
        test.units(tile, "lodor", test.nekro, UnitType.Infantry, 1);
        test.nekro.addPlanet("lodor");
        AiPrompt landing = prompt(
                "landing",
                PromptSource.PUBLIC,
                NOW,
                "FFCC_nekro_landUnits_" + target + "_1gf_lodor_black",
                "FFCC_nekro_doneLanding_" + target);
        AiPrompt explore =
                prompt("explore", PromptSource.PUBLIC, NOW + 5, "FFCC_nekro_movedNExplored_filler_lodor_cultural");

        assertThat(pressedId(TacticalRules.continueAction(test.context(landing, explore))
                        .orElseThrow()))
                .isEqualTo("FFCC_nekro_doneLanding_" + target);
        assertThat(ExplorationRules.next(test.context(landing, explore))).isEmpty();

        assertThat(pressedId(TacticalRules.continueAction(test.context(explore)).orElseThrow()))
                .isEqualTo("FFCC_nekro_movedNExplored_filler_lodor_cultural");
    }

    // Mechs are ground forces too: with only a mech aboard, the mech lands.
    @Test
    void landsAMechWhenNoInfantryIsAboard() {
        activate();
        Tile tile = test.game.getTileByPosition(target);
        test.units(tile, "space", test.nekro, UnitType.Carrier, 1);
        test.units(tile, "space", test.nekro, UnitType.Mech, 1);
        AiPrompt landing = prompt(
                "landing",
                PromptSource.PUBLIC,
                NOW,
                "FFCC_nekro_landUnits_" + target + "_1mf_lodor_black",
                "FFCC_nekro_doneLanding_" + target);

        assertThat(pressedId(TacticalRules.continueAction(test.context(landing)).orElseThrow()))
                .isEqualTo("FFCC_nekro_landUnits_" + target + "_1mf_lodor_black");
    }

    // A carrier that brought spare infantry lands only the planned one and keeps the rest aboard for its next
    // expansion.
    @Test
    void landsOnlyThePlannedInfantryAndKeepsTheRestAboard() {
        activate();
        Tile tile = test.game.getTileByPosition(target);
        test.units(tile, "space", test.nekro, UnitType.Carrier, 1);
        test.units(tile, "space", test.nekro, UnitType.Infantry, 2);
        test.units(tile, "lodor", test.nekro, UnitType.Infantry, 1);
        AiPrompt landing = prompt(
                "landing",
                PromptSource.PUBLIC,
                NOW,
                "FFCC_nekro_landUnits_" + target + "_1gf_lodor_black",
                "FFCC_nekro_landUnits_" + target + "_2gf_lodor_black",
                "FFCC_nekro_doneLanding_" + target);

        assertThat(pressedId(TacticalRules.continueAction(test.context(landing)).orElseThrow()))
                .isEqualTo("FFCC_nekro_doneLanding_" + target);
    }

    // A defending plan brings infantry home to a planet that already holds some, so its count is the planet's total:
    // Mordai II holds two and four are wanted, so two land and no more.
    @Test
    void landsOnlyTheMissingInfantryOfADefendingPlan() {
        test.game.setStoredValue("currentActionSummarynekro", " Activated 301 (Mordai II).");
        test.game.setActiveSystem(AiTestGame.HOME);
        TacticalPlan plan = new TacticalPlan(Kind.DEFEND, AiTestGame.HOME, List.of(), Map.of("mordaiii", 4), 2.0);
        test.memory.put(TacticalRules.PLAN_KEY + test.context().turnKey(), plan.encode());
        test.units(home, "space", test.nekro, UnitType.Infantry, 3);
        AiPrompt landing = prompt(
                "landing",
                PromptSource.PUBLIC,
                NOW,
                "FFCC_nekro_landUnits_301_1gf_mordaiii_black",
                "FFCC_nekro_landUnits_301_2gf_mordaiii_black",
                "FFCC_nekro_doneLanding_301");

        assertThat(pressedId(TacticalRules.continueAction(test.context(landing)).orElseThrow()))
                .isEqualTo("FFCC_nekro_landUnits_301_2gf_mordaiii_black");

        home.removeUnit("space", Units.getUnitKey(UnitType.Infantry, "black"), 2);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 2);
        assertThat(pressedId(TacticalRules.continueAction(test.context(landing)).orElseThrow()))
                .isEqualTo("FFCC_nekro_doneLanding_301");
    }

    // Landing waits while enemy ships are still in the active system.
    @Test
    void waitsForSpaceCombatBeforeLanding() {
        activate();
        Tile tile = test.game.getTileByPosition(target);
        test.units(tile, "space", test.nekro, UnitType.Carrier, 1);
        test.units(tile, "space", test.sol, UnitType.Cruiser, 1);
        AiPrompt landing = prompt(
                "landing",
                PromptSource.PUBLIC,
                NOW,
                "FFCC_nekro_landUnits_" + target + "_1gf_lodor_black",
                "FFCC_nekro_doneLanding_" + target);

        assertThat(TacticalRules.continueAction(test.context(landing)).orElseThrow())
                .isInstanceOf(ti4.ai.brain.AiDecision.Wait.class);
    }

    // A tactical action into its home dock builds the remembered plan, then pays with the fewest wasted resources.
    @Test
    void buildsTheRememberedPlanThenPays() {
        test.game.setStoredValue("currentActionSummarynekro", " Activated 301 (Mordai II).");
        test.game.setActiveSystem(AiTestGame.HOME);
        test.memory.put(
                TacticalRules.BUILD_KEY + test.context().turnKey(),
                new ProductionPlanner.BuildPlan(List.of(new ProductionPlanner.BuildOrder(
                                "carrier", AiTestGame.HOME, UnitType.Carrier, 1, 3.0, 2.5, false, false)))
                        .encode());
        AiPrompt production = prompt(
                "production",
                PromptSource.PUBLIC,
                NOW,
                List.of(
                        "FFCC_nekro_place_carrier_301",
                        "FFCC_nekro_place_2gf_mordaiii",
                        "FFCC_nekro_deleteButtons_tacticalAction_301"),
                List.of("Produce Carrier", "Produce 2 Infantry", "Done Producing Units"));
        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(production)).orElseThrow()))
                .isEqualTo("FFCC_nekro_place_carrier_301");

        test.nekro.produceUnit("cv_301_space");
        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(production)).orElseThrow()))
                .isEqualTo("FFCC_nekro_deleteButtons_tacticalAction_301");

        test.game.setStoredValue("producedUnitCostFornekro", "3");
        AiPrompt payment = prompt(
                "payment",
                PromptSource.PUBLIC,
                NOW + 10,
                List.of("spend_mordaiii_res", "reduceTG_1_res", "deleteButtons_tacticalAction"),
                List.of("Mordai II", "Spend 1 TG", "Done Exhausting Planets"));
        assertThat(pressedId(TacticalRules.continueAction(test.context(payment)).orElseThrow()))
                .isEqualTo("spend_mordaiii_res");

        test.nekro.addSpentThing("mordaiii");
        assertThat(pressedId(TacticalRules.continueAction(test.context(payment)).orElseThrow()))
                .isEqualTo("deleteButtons_tacticalAction");
    }

    // With two unit upgrades AI Development Algorithm takes 2 off the bill, so it is exhausted before any planet.
    @Test
    void paysWithAiDevelopmentAlgorithmWithTwoUnitUpgrades() {
        test.game.setStoredValue("currentActionSummarynekro", " Activated 301 (Mordai II).");
        test.game.setActiveSystem(AiTestGame.HOME);
        test.nekro.addTech("aida");
        test.nekro.addTech("cv2");
        test.nekro.addTech("dd2");
        test.game.setStoredValue("producedUnitCostFornekro", "3");
        AiPrompt payment = prompt(
                "payment",
                PromptSource.PUBLIC,
                NOW + 10,
                List.of("spend_mordaiii_res", "exhaustTech_aida", "deleteButtons_tacticalAction"),
                List.of("Mordai II", "Exhaust AI Development Algorithm (2r)", "Done Exhausting Planets"));

        assertThat(pressedId(TacticalRules.continueAction(test.context(payment)).orElseThrow()))
                .isEqualTo("exhaustTech_aida");

        test.nekro.exhaustTech("aida");
        test.nekro.addSpentThing("aida_");
        assertThat(pressedId(TacticalRules.continueAction(test.context(payment)).orElseThrow()))
                .isEqualTo("spend_mordaiii_res");
    }

    // The system picker groups tiles by ring; ring 5 and beyond are split in two halves before the full ring.
    @Test
    void picksTheRingButtonForAPosition() {
        assertThat(TacticalRules.ringButtons("305")).containsExactly("ring_3");
        assertThat(TacticalRules.ringButtons("101")).containsExactly("ring_1");
        assertThat(TacticalRules.ringButtons("503")).containsExactly("ring_5_right", "ring_5");
        assertThat(TacticalRules.ringButtons("515")).containsExactly("ring_5_right", "ring_5");
        assertThat(TacticalRules.ringButtons("516")).containsExactly("ring_5_left", "ring_5");
        assertThat(TacticalRules.ringButtons("530")).containsExactly("ring_5_left", "ring_5");
        assertThat(TacticalRules.ringButtons("tl")).containsExactly("ring_corners");
        assertThat(TacticalRules.ringButtons("br")).containsExactly("ring_corners");
    }

    // Unit move buttons carry an optional state segment (damaged, galvanized) between the unit and its holder.
    @Test
    void matchesUnitMoveButtonsWithOrWithoutAUnitState() {
        assertThat(TacticalRules.matchesTail("mordaiii_black", "mordaiii_black"))
                .isTrue();
        assertThat(TacticalRules.matchesTail("glv_mordaiii_black", "mordaiii_black"))
                .isTrue();
        assertThat(TacticalRules.matchesTail("dmg_black", "black")).isTrue();
        assertThat(TacticalRules.matchesTail("dmg_glv_black", "black")).isTrue();
        assertThat(TacticalRules.matchesTail("black", "black")).isTrue();
    }

    // A planet name in front of the colour means a unit on that planet, not one in space.
    @Test
    void rejectsUnitMoveButtonsForAnotherHolder() {
        assertThat(TacticalRules.matchesTail("mordaiii_black", "black")).isFalse();
        assertThat(TacticalRules.matchesTail("foo_mordaiii_black", "mordaiii_black"))
                .isFalse();
        assertThat(TacticalRules.matchesTail("glv_lodor_black", "mordaiii_black"))
                .isFalse();
        assertThat(TacticalRules.matchesTail("darkblack", "black")).isFalse();
    }

    @Test
    void movesAGalvanizedInfantryWhenThatIsTheOnlyButton() {
        activate();
        AiPrompt units = prompt(
                "units",
                PromptSource.PUBLIC,
                NOW,
                "FFCC_nekro_unitTacticalMove_301_1_gf_lodor_black",
                "FFCC_nekro_unitTacticalMove_301_1_gf_glv_mordaiii_black",
                "FFCC_nekro_doneWithOneSystem_301");
        stage("301-space", UnitType.Carrier, 1);

        assertThat(pressedId(TacticalRules.continueAction(test.context(units)).orElseThrow()))
                .isEqualTo("FFCC_nekro_unitTacticalMove_301_1_gf_glv_mordaiii_black");
    }

    // Production screens without a "2 infantry" button only offer single infantry.
    @Test
    void buildsSingleInfantryWhenThePairButtonIsMissing() {
        test.game.setStoredValue("currentActionSummarynekro", " Activated 301 (Mordai II).");
        test.game.setActiveSystem(AiTestGame.HOME);
        test.memory.put(
                TacticalRules.BUILD_KEY + test.context().turnKey(),
                new ProductionPlanner.BuildPlan(List.of(new ProductionPlanner.BuildOrder(
                                "2gf", "mordaiii", UnitType.Infantry, 2, 1.0, 1.0, false, false)))
                        .encode());
        AiPrompt production = prompt(
                "production",
                PromptSource.PUBLIC,
                NOW,
                List.of(
                        "FFCC_nekro_place_carrier_301",
                        "FFCC_nekro_place_infantry_mordaiii",
                        "FFCC_nekro_deleteButtons_tacticalAction_301"),
                List.of("Produce Carrier", "Produce Infantry", "Done Producing Units"));

        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(production)).orElseThrow()))
                .isEqualTo("FFCC_nekro_place_infantry_mordaiii");
    }

    // Systems with three or more planets offer no "2 fighters" button, so fighters are built one at a time.
    @Test
    void buildsSingleFightersWhenThePairButtonIsMissing() {
        test.game.setStoredValue("currentActionSummarynekro", " Activated 301 (Mordai II).");
        test.game.setActiveSystem(AiTestGame.HOME);
        test.memory.put(
                TacticalRules.BUILD_KEY + test.context().turnKey(),
                new ProductionPlanner.BuildPlan(List.of(new ProductionPlanner.BuildOrder(
                                "2ff", AiTestGame.HOME, UnitType.Fighter, 2, 1.0, 0.2, false, false)))
                        .encode());
        AiPrompt production = prompt(
                "production",
                PromptSource.PUBLIC,
                NOW,
                List.of("FFCC_nekro_place_fighter_301", "FFCC_nekro_deleteButtons_tacticalAction_301"),
                List.of("Produce 1 Fighter", "Done Producing Units"));

        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(production)).orElseThrow()))
                .isEqualTo("FFCC_nekro_place_fighter_301");

        test.nekro.produceUnit("ff_301_space");
        test.nekro.produceUnit("ff_301_space");
        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(production)).orElseThrow()))
                .isEqualTo("FFCC_nekro_deleteButtons_tacticalAction_301");
    }

    // Three planned fighters come as a pair and a single. After the pair only one is left, so the AI presses the
    // single button: pressing the pair again would build a fourth fighter the plan never had room for.
    @Test
    void buildsOnlyTheFightersLeftWhenAPairWouldOvershootThePlan() {
        test.game.setStoredValue("currentActionSummarynekro", " Activated 301 (Mordai II).");
        test.game.setActiveSystem(AiTestGame.HOME);
        test.memory.put(
                TacticalRules.BUILD_KEY + test.context().turnKey(),
                new ProductionPlanner.BuildPlan(List.of(
                                new ProductionPlanner.BuildOrder(
                                        "2ff", AiTestGame.HOME, UnitType.Fighter, 2, 1.0, 0.2, false, false),
                                new ProductionPlanner.BuildOrder(
                                        "fighter", AiTestGame.HOME, UnitType.Fighter, 1, 0.5, 0.1, false, false)))
                        .encode());
        AiPrompt production = prompt(
                "production",
                PromptSource.PUBLIC,
                NOW,
                List.of(
                        "FFCC_nekro_place_2ff_301",
                        "FFCC_nekro_place_fighter_301",
                        "FFCC_nekro_deleteButtons_tacticalAction_301"),
                List.of("Produce 2 Fighters", "Produce 1 Fighter", "Done Producing Units"));

        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(production)).orElseThrow()))
                .isEqualTo("FFCC_nekro_place_2ff_301");

        test.nekro.produceUnit("ff_301_space");
        test.nekro.produceUnit("ff_301_space");
        test.units(home, "space", test.nekro, UnitType.Fighter, 2);
        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(production)).orElseThrow()))
                .isEqualTo("FFCC_nekro_place_fighter_301");
    }

    // The planned fighters only fit aboard the planned carrier. Ships are placed before fighters, so the carrier goes
    // down first even though the plan lists the fighters ahead of it.
    @Test
    void placesTheCarrierBeforeTheFightersItCarries() {
        test.game.setStoredValue("currentActionSummarynekro", " Activated 301 (Mordai II).");
        test.game.setActiveSystem(AiTestGame.HOME);
        // Carrier (4) + dreadnought (1) + the dock's 3 free fighters: eight fighters already fill the space area.
        test.units(home, "space", test.nekro, UnitType.Fighter, 8);
        test.memory.put(TacticalRules.BUILD_KEY + test.context().turnKey(), fightersThenCarrier());
        AiPrompt production = carrierAndFighterButtons();

        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(production)).orElseThrow()))
                .isEqualTo("FFCC_nekro_place_carrier_301");

        test.nekro.produceUnit("cv_301_space");
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(production)).orElseThrow()))
                .isEqualTo("FFCC_nekro_place_2ff_301");
    }

    // If the carrier the fighters were planned for cannot be built (here its button is missing), the AI checks the
    // space area's real capacity and builds no fighters it would have to remove again.
    @Test
    void buildsNoFightersBeyondCapacityWhenTheirCarrierIsNotBuilt() {
        test.game.setStoredValue("currentActionSummarynekro", " Activated 301 (Mordai II).");
        test.game.setActiveSystem(AiTestGame.HOME);
        test.units(home, "space", test.nekro, UnitType.Fighter, 8);
        test.memory.put(TacticalRules.BUILD_KEY + test.context().turnKey(), fightersThenCarrier());
        AiPrompt production = prompt(
                "production",
                PromptSource.PUBLIC,
                NOW,
                List.of("FFCC_nekro_place_2ff_301", "FFCC_nekro_deleteButtons_tacticalAction_301"),
                List.of("Produce 2 Fighters", "Done Producing Units"));

        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(production)).orElseThrow()))
                .isEqualTo("FFCC_nekro_deleteButtons_tacticalAction_301");
    }

    private static String fightersThenCarrier() {
        return new ProductionPlanner.BuildPlan(List.of(
                        new ProductionPlanner.BuildOrder(
                                "2ff", AiTestGame.HOME, UnitType.Fighter, 2, 1.0, 0.2, false, false),
                        new ProductionPlanner.BuildOrder(
                                "carrier", AiTestGame.HOME, UnitType.Carrier, 1, 3.0, 2.5, false, false)))
                .encode();
    }

    private static AiPrompt carrierAndFighterButtons() {
        return prompt(
                "production",
                PromptSource.PUBLIC,
                NOW,
                List.of(
                        "FFCC_nekro_place_2ff_301",
                        "FFCC_nekro_place_carrier_301",
                        "FFCC_nekro_deleteButtons_tacticalAction_301"),
                List.of("Produce 2 Fighters", "Produce Carrier", "Done Producing Units"));
    }

    // Only pairs of infantry or fighters have a single-unit fallback; a missing ship button means the AI is done
    // building.
    @Test
    void finishesBuildingWhenAPlannedShipButtonIsMissing() {
        test.game.setStoredValue("currentActionSummarynekro", " Activated 301 (Mordai II).");
        test.game.setActiveSystem(AiTestGame.HOME);
        test.memory.put(
                TacticalRules.BUILD_KEY + test.context().turnKey(),
                new ProductionPlanner.BuildPlan(List.of(new ProductionPlanner.BuildOrder(
                                "dreadnought", "301", UnitType.Dreadnought, 1, 4.0, 2.0, true, false)))
                        .encode());
        AiPrompt production = prompt(
                "production",
                PromptSource.PUBLIC,
                NOW,
                List.of("FFCC_nekro_place_infantry_mordaiii", "FFCC_nekro_deleteButtons_tacticalAction_301"),
                List.of("Produce Infantry", "Done Producing Units"));

        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(production)).orElseThrow()))
                .isEqualTo("FFCC_nekro_deleteButtons_tacticalAction_301");
    }

    // With Yin Spinner the production message also offers 2 free infantry; it takes them once before it is done.
    @Test
    void spinsTwoInfantryWithYinSpinnerBeforeFinishingTheBuild() {
        test.nekro.addTech("yso");
        test.game.setStoredValue("currentActionSummarynekro", " Activated 301 (Mordai II).");
        test.game.setActiveSystem(AiTestGame.HOME);
        AiPrompt production = prompt(
                "production",
                PromptSource.PUBLIC,
                NOW,
                List.of("FFCC_nekro_deleteButtons_tacticalAction_301", "startYinSpinner"),
                List.of("Done Producing Units", "Yin Spin 2 Duders"));

        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(production)).orElseThrow()))
                .isEqualTo("startYinSpinner");
        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(production)).orElseThrow()))
                .isEqualTo("FFCC_nekro_deleteButtons_tacticalAction_301");
    }

    // Ground forces of two players on one planet mean a ground combat. If no combat thread shows up within the
    // grace period and the bot asks nothing, the forces coexist there, and the AI finishes its action. It used to hand
    // the
    // turn to the fallback, which concluded the action without building.
    @Test
    void finishesTheActionWhenNoGroundCombatStarts() {
        activateWithGroundCombat();
        AiPrompt conclude = prompt("conclude", PromptSource.PUBLIC, NOW, "FFCC_nekro_doneWithTacticalAction");

        AiDecision first = TacticalRules.continueAction(test.context(conclude)).orElseThrow();
        assertThat(first).isInstanceOf(AiDecision.Wait.class);
        long graceEnds = ((AiDecision.Wait) first).untilMillis();
        assertThat(graceEnds).isGreaterThan(NOW);

        assertThat(TacticalRules.continueAction(test.contextAt(graceEnds - 1, conclude))
                        .orElseThrow())
                .isInstanceOf(AiDecision.Wait.class);
        AiDecision later = TacticalRules.continueAction(test.contextAt(graceEnds, conclude))
                .orElseThrow();
        assertThat(pressedId(later)).isEqualTo("FFCC_nekro_doneWithTacticalAction");
    }

    // Ground forces left coexisting on a planet make the bot ask the active player whether to fight. Waiting for a
    // combat thread nobody starts stalled a self-play game (2026-11-30), so the AI starts the ground combat itself.
    @Test
    void fightsGroundForcesItIsAskedAboutCoexistingWith() {
        activateWithGroundCombat();
        AiPrompt unsure = AiTestGame.withContent(
                prompt("unsure", PromptSource.PUBLIC, NOW, "startCombatOn_lodor", "deleteButtons"),
                test.nekro.getRepresentation() + " the game is unsure if a combat should occur on Lodor");

        assertThat(pressedId(TacticalRules.continueAction(test.context(unsure)).orElseThrow()))
                .isEqualTo("startCombatOn_lodor");
    }

    @Test
    void keepsWaitingWhileTheCombatThreadIsOpen() {
        activateWithGroundCombat();
        AiPrompt conclude = prompt("conclude", PromptSource.PUBLIC, NOW, "FFCC_nekro_doneWithTacticalAction");
        AiPrompt thread =
                prompt("combat", PromptSource.COMBAT_THREAD, NOW, "getDamageButtons_" + target + "_groundcombat");

        AiDecision decision = TacticalRules.continueAction(test.contextAt(NOW + 3_600_000L, conclude, thread))
                .orElseThrow();

        assertThat(decision).isInstanceOf(AiDecision.Wait.class);
    }

    // The thread of a space combat, or of an earlier turn's invasion, says nothing about a ground combat now. A
    // self-play game (2026-12-27) hung on Mecatol Rex because the AI coexisted there and kept waiting for that thread.
    @Test
    void doesNotWaitForAGroundCombatBecauseOfTheSpaceCombatThread() {
        activateWithGroundCombat();
        AiPrompt conclude = prompt("conclude", PromptSource.PUBLIC, NOW, "FFCC_nekro_doneWithTacticalAction");
        AiPrompt space =
                prompt("combat", PromptSource.COMBAT_THREAD, NOW, "getDamageButtons_" + target + "_spacecombat");

        AiDecision first =
                TacticalRules.continueAction(test.context(conclude, space)).orElseThrow();
        long graceEnds = ((AiDecision.Wait) first).untilMillis();

        assertThat(pressedId(TacticalRules.continueAction(test.contextAt(graceEnds, conclude, space))
                        .orElseThrow()))
                .isEqualTo("FFCC_nekro_doneWithTacticalAction");
    }

    @Test
    void goesOnAtOnceWhereItChoseToCoexist() {
        activateWithGroundCombat();
        AiPrompt conclude = prompt("conclude", PromptSource.PUBLIC, NOW, "FFCC_nekro_doneWithTacticalAction");
        TacticalRules.chooseCoexistence(test.context(conclude), "lodor");

        assertThat(pressedId(
                        TacticalRules.continueAction(test.context(conclude)).orElseThrow()))
                .isEqualTo("FFCC_nekro_doneWithTacticalAction");
    }

    private void activateWithGroundCombat() {
        test.game.setStoredValue("currentActionSummarynekro", " Activated " + target + " (Lodor).");
        test.game.setActiveSystem(target);
        Tile tile = test.game.getTileByPosition(target);
        test.units(tile, "lodor", test.nekro, UnitType.Infantry, 1);
        test.units(tile, "lodor", test.sol, UnitType.Infantry, 1);
    }

    private void activate() {
        test.game.setStoredValue("currentActionSummarynekro", " Activated " + target + " (Lodor).");
        test.game.setActiveSystem(target);
        TacticalPlan plan = new TacticalPlan(
                Kind.EXPAND,
                target,
                List.of(
                        new UnitMove(AiTestGame.HOME, "space", UnitType.Carrier, 1),
                        new UnitMove(AiTestGame.HOME, "mordaiii", UnitType.Infantry, 1)),
                Map.of("lodor", 1),
                3.4);
        test.memory.put(TacticalRules.PLAN_KEY + test.context().turnKey(), plan.encode());
    }

    private void stage(String key, UnitType type, int count) {
        Map<UnitKey, List<Integer>> units =
                test.game.getTacticalActionDisplacement().computeIfAbsent(key, ignored -> new HashMap<>());
        List<Integer> states = new ArrayList<>(List.of(count, 0, 0, 0));
        units.put(Units.getUnitKey(type, "black"), states);
    }

    // With Fleet Logistics the bot offers a second action once the first is done. Taking it is only worth it when
    // something is urgent: Sol's lone infantry on Lodor is a target to hit now. The AI starts the second tactical
    // action, then picks its system even though the first action's system is still the active one and the bot has
    // reset its tactical-action flags.
    @Test
    void takesASecondTacticalActionWithFleetLogisticsToAttack() {
        test.nekro.addTech("fl");
        test.sol.addPlanet("lodor");
        test.units(test.game.getTileByPosition(target), "lodor", test.sol, UnitType.Infantry, 1);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 3);
        String firstTarget = "105";
        test.game.setActiveSystem(firstTarget);
        test.game.setStoredValue("currentActionSummarynekro", " Activated " + firstTarget + ".");
        test.game.setStoredValue("gameEventTacticalLogged", "yes");
        AiPrompt first = prompt("first", PromptSource.PUBLIC, NOW, "FFCC_nekro_tacticalAction");
        AiPrompt after = prompt(
                "after", PromptSource.PUBLIC, NOW + 10, "FFCC_nekro_tacticalAction", "FFCC_nekro_endOfTurnAbilities");
        Set<String> pressed = Set.of("first|FFCC_nekro_tacticalAction");
        AiTurnContext afterFirst = test.context(pressed, first, after);

        assertThat(pressedId(TacticalRules.secondAction(afterFirst, Prompts.thisTurn(afterFirst))
                        .orElseThrow()))
                .isEqualTo("FFCC_nekro_tacticalAction");

        test.game.setStoredValue("gameEventTacticalLogged", "");
        AiPrompt picker = prompt("picker", PromptSource.PUBLIC, NOW + 20, "ringTile_" + target, "ringTile_105");
        AiTurnContext picking = test.contextAt(NOW + 30, first, after, picker);
        assertThat(TacticalRules.inProgress(picking)).isFalse();
        assertThat(TacticalRules.pickingSystem(picking)).isTrue();
        assertThat(pressedId(TacticalRules.start(picking).orElseThrow())).isEqualTo("ringTile_" + target);
    }

    // A free planet next door is not urgent: it can wait for the next turn, so the seat plays slowly and ends its
    // turn instead of spending Fleet Logistics' second action. Sol's home is placed so that the planet lies on the
    // border, where the territory bonus is small.
    @Test
    void playsSlowlyWithoutAnUrgentSecondAction() {
        test.nekro.addTech("fl");
        test.solHomeBeside(target);
        test.game.setActiveSystem("105");
        test.game.setStoredValue("currentActionSummarynekro", " Activated 105.");
        test.game.setStoredValue("gameEventTacticalLogged", "yes");
        AiPrompt first = prompt("first", PromptSource.PUBLIC, NOW, "FFCC_nekro_tacticalAction");
        AiPrompt after = prompt(
                "after", PromptSource.PUBLIC, NOW + 10, "FFCC_nekro_tacticalAction", "FFCC_nekro_endOfTurnAbilities");
        AiTurnContext afterFirst = test.context(Set.of("first|FFCC_nekro_tacticalAction"), first, after);

        assertThat(TacticalRules.secondAction(afterFirst, Prompts.thisTurn(afterFirst)))
                .isEmpty();
    }

    // Without Fleet Logistics the turn ends after one action.
    @Test
    void takesNoSecondActionWithoutFleetLogistics() {
        test.game.setActiveSystem("105");
        test.game.setStoredValue("currentActionSummarynekro", " Activated 105.");
        test.game.setStoredValue("gameEventTacticalLogged", "yes");
        AiPrompt first = prompt("first", PromptSource.PUBLIC, NOW, "FFCC_nekro_tacticalAction");
        AiPrompt after = prompt("after", PromptSource.PUBLIC, NOW + 10, "FFCC_nekro_endOfTurnAbilities");
        AiTurnContext afterFirst = test.context(Set.of("first|FFCC_nekro_tacticalAction"), first, after);

        assertThat(TacticalRules.secondAction(afterFirst, Prompts.thisTurn(afterFirst)))
                .isEmpty();
    }
}
