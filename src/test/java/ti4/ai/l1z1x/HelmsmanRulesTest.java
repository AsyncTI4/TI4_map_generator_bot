package ti4.ai.l1z1x;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.prompt;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.brain.StandardBrain;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.tactical.TacticalPlan;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalRules;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// The bot resolves The Helmsman as a pseudo tactical action (PlayHeroService "l1z1xhero"): it sets the L1Z1X hero flag
// and posts the usual system picker, then the normal movement buttons with range and command tokens ignored. The seat
// opens the component action menu, presses the hero, and once the picker is up hands its fleet plan to the tactical
// executor, which activates the chosen system and moves the listed ships.
class HelmsmanRulesTest extends BaseTi4Test {

    private static final String MENU_BUTTON = "FFCC_nekro_componentAction";
    private static final String HERO_BUTTON = "FFCC_nekro_componentActionRes_leader_l1z1xhero";

    private AiTestGame test;
    private Tile home;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.game.newGameSetup();
        test.game.setRound(4);
        test.game.setVp(10);
        home = test.nekroHome();
        Tile mecatol = test.place("18", "000");
        test.place("47", "101");
        test.sol.addPlanet("mr");
        test.units(mecatol, "mr", test.sol, UnitType.Infantry, 1);
        test.aiIsActive("action");
        test.nekro.setTacticalCC(3);
        test.nekro.setStrategicCC(2);
        test.nekro.addLeader(HelmsmanPlan.HERO);
        test.nekro.getLeader(HelmsmanPlan.HERO).orElseThrow().setLocked(false);
        test.units(home, "space", test.nekro, UnitType.Flagship, 1);
        test.units(home, "space", test.nekro, UnitType.Dreadnought, 2);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 4);
    }

    private static AiPrompt turnMenu() {
        return prompt("turn", PromptSource.PUBLIC, NOW, "FFCC_nekro_tacticalAction", MENU_BUTTON);
    }

    private Optional<AiDecision> beforeTactical(AiTurnContext context) {
        return HelmsmanRules.insteadOfTacticalAction(context, Prompts.thisTurn(context));
    }

    private static HelmsmanPlan.Choice choice(double before, double after) {
        return new HelmsmanPlan.Choice(new TacticalPlan(Kind.POSITION, "000", List.of(), Map.of(), 0), before, after);
    }

    @Test
    void opensTheComponentMenuToSendTheFleetBesideMecatol() {
        AiTurnContext context = test.context(turnMenu());

        assertThat(beforeTactical(context).map(AiTestGame::pressedId)).contains(MENU_BUTTON);
    }

    @Test
    void asksOnlyOncePerTurn() {
        AiTurnContext context = test.context(turnMenu());
        beforeTactical(context);
        test.memory.remove("l1z1xHero|" + context.turnKey());

        assertThat(beforeTactical(context)).isEmpty();
    }

    @Test
    void needsTheHeroUnlocked() {
        test.nekro.getLeader(HelmsmanPlan.HERO).orElseThrow().setLocked(true);

        assertThat(beforeTactical(test.context(turnMenu()))).isEmpty();
    }

    // Walks the bot's own flow: menu, hero button, then the system picker, where the executor takes over.
    @Test
    void pressesTheHeroThenHandsThePlanToTheTacticalExecutor() {
        AiTurnContext opening = test.context(turnMenu());
        assertThat(beforeTactical(opening)).isPresent();

        AiPrompt menu = prompt("menu", PromptSource.PUBLIC, NOW + 10, HERO_BUTTON, "deleteButtons");
        AiTurnContext menuOpen = test.contextAt(NOW + 20, turnMenu(), menu);
        assertThat(HelmsmanRules.next(menuOpen).map(AiTestGame::pressedId)).contains(HERO_BUTTON);

        AiTurnContext waiting = test.contextAt(NOW + 30, turnMenu(), menu);
        assertThat(HelmsmanRules.next(waiting)).containsInstanceOf(AiDecision.Wait.class);

        AiPrompt picker =
                prompt("rings", PromptSource.PUBLIC, NOW + 40, "FFCC_nekro_ringTile_101", "FFCC_nekro_ring_1");
        AiTurnContext picking = test.contextAt(NOW + 50, turnMenu(), menu, picker);
        assertThat(HelmsmanRules.next(picking).map(AiTestGame::pressedId)).contains("FFCC_nekro_ringTile_101");
        Optional<TacticalPlan> handed = TacticalRules.rememberedPlan(picking);
        assertThat(handed).isPresent();
        assertThat(handed.get().target()).isEqualTo("101");
        assertThat(handed.get().moves()).anyMatch(move -> move.type() == UnitType.Dreadnought);
    }

    // The bot posts the start-of-turn buttons (End Turn included) beside the hero's ring picker. The seat must keep
    // walking the picker, ring first and then the system, and never end the turn with the hero spent.
    @Test
    void walksTheRingPickerInsteadOfEndingTheTurn() {
        AiPrompt endTurn =
                prompt("after", PromptSource.PUBLIC, NOW + 15, "FFCC_nekro_endOfTurnAbilities", "FFCC_nekro_turnEnd");
        AiPrompt rings = prompt(
                "rings",
                PromptSource.PUBLIC,
                NOW + 40,
                "FFCC_nekro_ringTile_000",
                "FFCC_nekro_ring_1",
                "FFCC_nekro_ring_2");
        AiPrompt ringOne =
                prompt("ringOne", PromptSource.PUBLIC, NOW + 60, "FFCC_nekro_ringTile_101", "FFCC_nekro_ringTile_102");
        startHelmsman();
        StandardBrain brain = new StandardBrain();

        AiDecision ring = brain.decide(test.contextAt(NOW + 50, turnMenu(), endTurn, rings));
        AiDecision system = brain.decide(test.contextAt(NOW + 70, turnMenu(), endTurn, rings, ringOne));

        assertThat(AiTestGame.pressedId(ring)).isEqualTo("FFCC_nekro_ring_1");
        assertThat(AiTestGame.pressedId(system)).isEqualTo("FFCC_nekro_ringTile_101");
    }

    @Test
    void stepsAsideOnceTheSystemIsActivated() {
        startHelmsman();
        AiPrompt rings = prompt("rings", PromptSource.PUBLIC, NOW + 40, "FFCC_nekro_ringTile_101", "FFCC_nekro_ring_1");
        assertThat(HelmsmanRules.next(test.contextAt(NOW + 50, turnMenu(), rings)))
                .isPresent();
        test.game.setStoredValue("currentActionSummary" + test.nekro.getFaction(), " Activated 101");

        assertThat(HelmsmanRules.next(test.contextAt(NOW + 60, turnMenu(), rings)))
                .isEmpty();
        assertThat(HelmsmanRules.next(test.contextAt(NOW + 200_000, turnMenu(), rings)))
                .isEmpty();
    }

    @Test
    void givesUpWhenThePickerNeverComesBack() {
        startHelmsman();
        AiPrompt rings = prompt("rings", PromptSource.PUBLIC, NOW + 40, "FFCC_nekro_ringTile_101");
        assertThat(HelmsmanRules.next(test.contextAt(NOW + 50, turnMenu(), rings)))
                .isPresent();

        assertThat(HelmsmanRules.next(test.contextAt(NOW + 60, turnMenu()))).containsInstanceOf(AiDecision.Wait.class);
        assertThat(HelmsmanRules.next(test.contextAt(NOW + 120_000, turnMenu())))
                .isEmpty();
    }

    private void startHelmsman() {
        assertThat(beforeTactical(test.context(turnMenu()))).isPresent();
        AiPrompt menu = prompt("menu", PromptSource.PUBLIC, NOW + 10, HERO_BUTTON, "deleteButtons");
        assertThat(HelmsmanRules.next(test.contextAt(NOW + 20, turnMenu(), menu))
                        .map(AiTestGame::pressedId))
                .contains(HERO_BUTTON);
    }

    @Test
    void givesUpWhenTheHeroButtonNeverAppears() {
        assertThat(beforeTactical(test.context(turnMenu()))).isPresent();

        assertThat(HelmsmanRules.next(test.contextAt(NOW + 61_000, turnMenu()))).isEmpty();
        assertThat(HelmsmanRules.next(test.contextAt(NOW + 62_000, turnMenu()))).isEmpty();
        assertThat(TacticalRules.rememberedPlan(test.context(turnMenu()))).isEmpty();
    }

    @Test
    void wantsHalfAPointOfFollowUpAndAClearGain() {
        assertThat(HelmsmanRules.worthIt(choice(1, 10), 5, false)).isTrue();
        assertThat(HelmsmanRules.worthIt(choice(1, 3.5), 5, false)).isFalse();
        assertThat(HelmsmanRules.worthIt(choice(9, 10), 5, false)).isFalse();
    }

    // Early in the game the hero is worth more kept; the bar falls by one trade good per round until round five.
    @Test
    void asksForMoreWhileTheGameIsYoung() {
        assertThat(HelmsmanRules.worthIt(choice(2, 4.5), 2, false)).isFalse();
        assertThat(HelmsmanRules.worthIt(choice(2, 4.5), 4, false)).isTrue();
        assertThat(HelmsmanRules.worthIt(choice(2, 4.5), 2, true)).isTrue();
    }
}
