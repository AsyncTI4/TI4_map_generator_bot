package ti4.ai.l1z1x;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.prompt;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiDecision;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.secrets.ActionSecretRules;
import ti4.ai.tactical.CombatCardHook;
import ti4.ai.tactical.CombatMoment;
import ti4.ai.tactical.CombatRules;
import ti4.game.Planet;
import ti4.game.Tile;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.service.combat.BombardmentService;
import ti4.testUtils.BaseTi4Test;

// Harrow: after each round of ground combat during the L1Z1X seat's invasion, its ships in the active system may
// BOMBARD the planet the combat is on. The bot leaves its "Roll BOMBARDMENT" button on the ground-combat message, so
// the seat presses it once per finished round: both sides have rolled that round and every hit has been assigned.
class HarrowRulesTest extends BaseTi4Test {

    private static final String LODOR = "lodor";

    private AiTestGame test;
    private String position;
    private Tile tile;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.nekroHome();
        test.nekro.addAbility(HarrowRules.ABILITY);
        position = AiTestGame.neighbourOf(AiTestGame.HOME);
        tile = test.place("26", position);
        test.game.setActiveSystem(position);
        test.sol.addPlanet(LODOR);
        test.units(tile, "space", test.nekro, UnitType.Dreadnought, 2);
        test.units(tile, LODOR, test.nekro, UnitType.Infantry, 2);
        test.units(tile, LODOR, test.sol, UnitType.Infantry, 3);
        test.aiIsActive("action");
        rounds(LODOR, 1, 1);
    }

    private void rounds(String planet, int nekro, int sol) {
        test.game.setStoredValue("combatRoundTrackernekro" + position + planet, String.valueOf(nekro));
        test.game.setStoredValue("combatRoundTrackersol" + position + planet, String.valueOf(sol));
    }

    private String bombard() {
        return "combatRoll_" + position + "_space_bombardment";
    }

    private AiPrompt combatMessage(String planet) {
        return prompt("combat", PromptSource.COMBAT_THREAD, NOW, "combatRoll_" + position + "_" + planet, bombard());
    }

    private AiPrompt combatMessage() {
        return combatMessage(LODOR);
    }

    private Optional<AiDecision> harrow(long now, AiPrompt... prompts) {
        return HarrowRules.next(test.contextAt(now, prompts));
    }

    @Test
    void bombardsOnceTheRoundIsOverAndTheHitsAreAssigned() {
        assertThat(harrow(NOW + 1000, combatMessage()).map(AiTestGame::pressedId))
                .contains(bombard());
    }

    // One press per round: the same finished round never rolls twice, the next one rolls again.
    @Test
    void bombardsOncePerRound() {
        assertThat(harrow(NOW + 1000, combatMessage())).isPresent();
        assertThat(harrow(NOW + 2000, combatMessage())).isEmpty();

        rounds(LODOR, 2, 2);
        assertThat(harrow(NOW + 3000, combatMessage()).map(AiTestGame::pressedId))
                .contains(bombard());
    }

    @Test
    void waitsUntilTheRoundsHitsAreAssigned() {
        AiPrompt hits = prompt("hits", PromptSource.COMBAT_THREAD, NOW, "FFCC_sol_autoAssignGroundHits_lodor_1");

        assertThat(harrow(NOW + 1000, combatMessage(), hits)).isEmpty();
        assertThat(harrow(NOW + 2000, combatMessage()).map(AiTestGame::pressedId))
                .contains(bombard());
    }

    // Mid-round (only one side has rolled) is not the end of a round.
    @Test
    void waitsUntilBothSidesHaveRolled() {
        rounds(LODOR, 2, 1);
        assertThat(harrow(NOW + 1000, combatMessage())).isEmpty();
        rounds(LODOR, 1, 2);
        assertThat(harrow(NOW + 1000, combatMessage())).isEmpty();
    }

    @Test
    void notBeforeTheFirstRound() {
        rounds(LODOR, 0, 0);
        assertThat(harrow(NOW + 1000, combatMessage())).isEmpty();
    }

    // Harrow II: only the active player may use it.
    @Test
    void onlyAsTheActivePlayer() {
        test.isActive(test.sol, "action");
        assertThat(harrow(NOW + 1000, combatMessage())).isEmpty();
    }

    @Test
    void needsTheAbility() {
        test.nekro.removeAbility(HarrowRules.ABILITY);
        assertThat(harrow(NOW + 1000, combatMessage())).isEmpty();
    }

    @Test
    void needsBombardmentUnitsInTheSystem() {
        tile.removeUnit("space", Units.getUnitKey(UnitType.Dreadnought, test.nekro.getColor()), 2);
        test.units(tile, "space", test.nekro, UnitType.Cruiser, 2);
        assertThat(harrow(NOW + 1000, combatMessage())).isEmpty();
    }

    // Harrow I: Planetary Shield blocks it, unless a War Sun in the system turns the shield off.
    @Test
    void planetaryShieldBlocksItUnlessAWarSunIsThere() {
        test.units(tile, LODOR, test.sol, UnitType.Pds, 1);
        assertThat(harrow(NOW + 1000, combatMessage())).isEmpty();

        test.nekro.getUnitsOwned().add("warsun");
        test.units(tile, "space", test.nekro, UnitType.Warsun, 1);
        assertThat(harrow(NOW + 2000, combatMessage()).map(AiTestGame::pressedId))
                .contains(bombard());
    }

    // 2RAM (L1Z1X commander): units with PLANETARY SHIELD do not prevent the seat's BOMBARDMENT, Harrow included.
    @Test
    void twoRamLetsItHarrowAShieldedPlanetWithoutAWarSun() {
        test.units(tile, LODOR, test.sol, UnitType.Pds, 1);
        test.nekro.addLeader("l1z1xcommander");
        assertThat(harrow(NOW + 1000, combatMessage())).isEmpty();

        test.nekro.getLeader("l1z1xcommander").orElseThrow().setLocked(false);
        assertThat(harrow(NOW + 2000, combatMessage()).map(AiTestGame::pressedId))
                .contains(bombard());
    }

    // Harrow III: it may still be used at the end of the round in which the seat's last ground force died.
    @Test
    void stillBombardsInTheRoundItsLastGroundForceDied() {
        AiPrompt hits = prompt("hits", PromptSource.COMBAT_THREAD, NOW, "FFCC_nekro_autoAssignGroundHits_lodor_2");
        assertThat(harrow(NOW + 1000, combatMessage(), hits)).isEmpty();
        tile.removeUnit(LODOR, Units.getUnitKey(UnitType.Infantry, test.nekro.getColor()), 2);

        assertThat(harrow(NOW + 2000, combatMessage()).map(AiTestGame::pressedId))
                .contains(bombard());
    }

    // Without a ground combat it fought this action, leftover round counters from an older combat mean nothing.
    @Test
    void ignoresAStaleCombatWithoutItsOwnGroundForces() {
        tile.removeUnit(LODOR, Units.getUnitKey(UnitType.Infantry, test.nekro.getColor()), 2);
        assertThat(harrow(NOW + 1000, combatMessage())).isEmpty();
    }

    @Test
    void ignoresBombardmentButtonsFromEarlierTurns() {
        AiPrompt old = prompt(
                "combat", PromptSource.COMBAT_THREAD, NOW - 60_000, "combatRoll_" + position + "_" + LODOR, bombard());
        assertThat(harrow(NOW + 1000, old)).isEmpty();
    }

    // With several planets the bot posts a confirm step that auto-assigns the dice, then a "Done Assigning" roll.
    @Test
    void confirmsTheAssignmentInASystemWithTwoPlanets() {
        Tile twoPlanets = twoPlanetSystem();
        String planet = BombardmentService.getBombardablePlanets(test.nekro, test.game, twoPlanets)
                .getFirst();
        test.units(twoPlanets, planet, test.nekro, UnitType.Infantry, 1);
        test.units(twoPlanets, planet, test.sol, UnitType.Infantry, 2);
        rounds(planet, 1, 1);
        String confirm = "bombardConfirm_" + bombard();
        AiPrompt combat =
                prompt("combat", PromptSource.COMBAT_THREAD, NOW, "combatRoll_" + position + "_" + planet, confirm);

        assertThat(harrow(NOW + 1000, combat).map(AiTestGame::pressedId)).contains(confirm);
        assertThat(harrow(NOW + 2000, combat)).containsInstanceOf(AiDecision.Wait.class);

        AiPrompt assignment =
                prompt("assign", PromptSource.COMBAT_THREAD, NOW + 1500, bombard() + "_deleteTheseButtons");
        assertThat(harrow(NOW + 2500, combat, assignment).map(AiTestGame::pressedId))
                .contains(bombard() + "_deleteTheseButtons");
        assertThat(harrow(NOW + 3000, combat, assignment)).isEmpty();
    }

    // The bot auto-assigns every die to the first defended planet; when that is not the planet being fought over,
    // pressing the button would bombard the wrong planet, so the seat leaves it.
    @Test
    void skipsWhenTheBotWouldAssignTheDiceToAnotherPlanet() {
        Tile twoPlanets = twoPlanetSystem();
        List<String> planets = BombardmentService.getBombardablePlanets(test.nekro, test.game, twoPlanets);
        String first = planets.getFirst();
        String second = planets.get(1);
        test.units(twoPlanets, first, test.sol, UnitType.Infantry, 1);
        test.units(twoPlanets, second, test.nekro, UnitType.Infantry, 1);
        test.units(twoPlanets, second, test.sol, UnitType.Infantry, 2);
        rounds(second, 1, 1);
        AiPrompt combat = prompt(
                "combat",
                PromptSource.COMBAT_THREAD,
                NOW,
                "combatRoll_" + position + "_" + second,
                "bombardConfirm_" + bombard());

        assertThat(harrow(NOW + 1000, combat)).isEmpty();
    }

    // Harrow IV α: a mech on the planet being fought over takes part in that combat and does not bombard; one on
    // another planet of the system does.
    @Test
    void countsMechsOnlyOnOtherPlanets() {
        Tile twoPlanets = twoPlanetSystem();
        List<Planet> planets = twoPlanets.getPlanetUnitHolders().stream().toList();
        test.units(twoPlanets, planets.get(0).getName(), test.nekro, UnitType.Mech, 1);
        test.units(twoPlanets, planets.get(1).getName(), test.nekro, UnitType.Mech, 2);

        assertThat(HarrowRules.bombardingUnits(twoPlanets, test.nekro, planets.get(0)))
                .containsEntry(UnitType.Mech, 2)
                .containsEntry(UnitType.Dreadnought, 2);
    }

    // An opponent asking to automate the ground combat would skip every Harrow window, so the seat keeps rolling
    // round by round instead of confirming.
    @Test
    void keepsTheGroundCombatManual() {
        AiPrompt automate = prompt(
                "automate",
                PromptSource.COMBAT_THREAD,
                NOW,
                "FFCC_nekro_automateGroundCombat_nekro_sol_lodor_confirmed");

        Optional<AiDecision> decision =
                CombatRules.next(test.contextFor(test.nekro, Set.of(), NOW + 1000, automate, combatMessage()));

        assertThat(decision.filter(AiDecision.Press.class::isInstance)
                        .map(AiTestGame::pressedId)
                        .filter(id -> id.contains("automateGroundCombat_")))
                .isEmpty();
        assertThat(HarrowRules.keepsGroundCombatManual(test.contextAt(NOW, automate), LODOR))
                .isTrue();

        tile.removeUnit("space", Units.getUnitKey(UnitType.Dreadnought, test.nekro.getColor()), 2);
        assertThat(HarrowRules.keepsGroundCombatManual(test.contextAt(NOW, automate), LODOR))
                .isFalse();
    }

    // The opponent's automation request stays on the table while the seat declines it. That must not read as
    // automation under way: the seat still runs its round-start step (ready for dice and round-start cards).
    @Test
    void declinedAutomationStillRunsTheRoundStartHook() {
        AiPrompt automate = prompt(
                "automate",
                PromptSource.COMBAT_THREAD,
                NOW,
                "FFCC_nekro_automateGroundCombat_nekro_sol_lodor_confirmed");
        AtomicReference<CombatMoment> asked = new AtomicReference<>();
        CombatCardHook hook = (context, moment) -> {
            asked.set(moment);
            return Optional.of(new AiDecision.Wait(Long.MAX_VALUE, "round-start card"));
        };

        Optional<AiDecision> decision =
                CombatRules.next(test.contextFor(test.nekro, Set.of(), NOW + 600_000, automate, combatMessage()), hook);

        assertThat(asked.get()).isNotNull();
        assertThat(asked.get().holder()).isEqualTo(LODOR);
        assertThat(decision).containsInstanceOf(AiDecision.Wait.class);
    }

    // Make an Example of Their World IV: Harrow that destroys the last defender scores it, even though the seat fought
    // ground combat rounds on that planet.
    @Test
    void harrowThatDestroysTheLastDefenderScoresMakeAnExample() {
        test.nekro.setSecret("mew");
        assertThat(harrow(NOW + 1000, combatMessage())).isPresent();
        String score = "so_score_hand_" + test.nekro.getSecretsUnscored().get("mew");
        AiPrompt buttons = prompt("score", PromptSource.AI_THREAD, NOW, score);
        AiPrompt hits = prompt("hits", PromptSource.COMBAT_THREAD, NOW + 1500, "FFCC_sol_autoAssignGroundHits_lodor_3");

        // Hits not yet assigned: nothing to score, and the watch stays.
        assertThat(ActionSecretRules.next(test.contextAt(NOW + 1600, buttons, hits)))
                .isEmpty();
        tile.removeUnit(LODOR, Units.getUnitKey(UnitType.Infantry, test.sol.getColor()), 3);

        assertThat(ActionSecretRules.next(test.contextAt(NOW + 2000, buttons)).map(AiTestGame::pressedId))
                .contains(score);
    }

    // A Harrow that misses, followed by the next round's combat dice killing the last defender, is a ground combat win.
    @Test
    void groundCombatHitsAfterAMissedHarrowDoNotScoreMakeAnExample() {
        test.nekro.setSecret("mew");
        assertThat(harrow(NOW + 1000, combatMessage())).isPresent();
        String score = "so_score_hand_" + test.nekro.getSecretsUnscored().get("mew");
        AiPrompt buttons = prompt("score", PromptSource.AI_THREAD, NOW, score);
        rounds(LODOR, 2, 2);
        tile.removeUnit(LODOR, Units.getUnitKey(UnitType.Infantry, test.sol.getColor()), 3);

        assertThat(ActionSecretRules.next(test.contextAt(NOW + 2000, buttons))).isEmpty();
    }

    private Tile twoPlanetSystem() {
        tile.removeUnit("space", Units.getUnitKey(UnitType.Dreadnought, test.nekro.getColor()), 2);
        Tile twoPlanets = test.place("27", position);
        test.units(twoPlanets, "space", test.nekro, UnitType.Dreadnought, 2);
        return twoPlanets;
    }
}
