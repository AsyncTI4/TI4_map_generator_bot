package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.HOME;
import static ti4.ai.AiTestGame.NOW;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.eval.Departure;
import ti4.ai.eval.MoveBudget;
import ti4.ai.eval.MovementCard;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.model.MapPositionMapper;
import ti4.testUtils.BaseTi4Test;

// Emissary Taivra, Captain Mendosa and Myru Vos are exhausted after activating a system, and only when the plan needs
// them; what they grant is legal movement for that activation alone.
class MovementAgentRulesTest extends BaseTi4Test {

    private static final String SEAT = "7100000555555555";
    private static final String SPACE = "space";

    private AiTestGame test;
    private Player seat;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
    }

    private void seat(String faction, String agent) {
        seat = test.addSeat(SEAT, faction, "red");
        seat.addLeader(agent);
        seat.setTacticalCC(3);
    }

    private void activate(String target) {
        test.isActive(seat, "action");
        test.game.setActiveSystem(target);
        test.game.setStoredValue("currentActionSummary" + seat.getFaction(), " Activated " + target);
    }

    private static TacticalPlan plan(String target, UnitType type) {
        return new TacticalPlan(
                TacticalPlan.Kind.POSITION, target, List.of(new UnitMove(HOME, SPACE, type, 1)), Map.of(), 3.0);
    }

    private Optional<String> next(TacticalPlan plan, String agent) {
        AiPrompt moving = AiTestGame.prompt(
                "move", PromptSource.PUBLIC, NOW, "FFCC_" + seat.getFaction() + "_exhaustAgent_" + agent);
        AiTurnContext context = test.contextFor(seat, Set.of(), NOW, moving);
        TacticalRules.remember(context, plan);
        return MovementAgentRules.next(context).map(AiTestGame::pressedId);
    }

    private boolean reaches(String target, UnitType type) {
        Tile tile = test.game.getTileByPosition(target);
        return MoveBudget.feasible(test.game, seat, tile, List.of(new Departure(HOME, type, 1)));
    }

    private static List<String> beside(String position) {
        return MapPositionMapper.getAdjacentTilePositions(position).stream()
                .filter(candidate -> !"x".equals(candidate))
                .toList();
    }

    private static String twoAway(String position) {
        return beside(position).stream()
                .flatMap(next -> beside(next).stream())
                .filter(far -> !far.equals(position) && !beside(position).contains(far))
                .findFirst()
                .orElseThrow();
    }

    // Creuss already treats alpha and beta as one; Taivra also links the delta gate (tile 17) to the active beta
    // system.
    @Test
    void taivraLinksTheActiveWormholeToEveryOther() {
        seat("ghost", "ghostagent");
        test.units(test.place("17", HOME), SPACE, seat, UnitType.Carrier, 1);
        String beta = "319";
        test.place("25", beta);
        activate(beta);

        assertThat(reaches(beta, UnitType.Carrier)).isFalse();
        assertThat(next(plan(beta, UnitType.Carrier), "ghostagent")).contains("FFCC_ghost_exhaustAgent_ghostagent");

        seat.getLeader("ghostagent").orElseThrow().setExhausted(true);
        assertThat(reaches(beta, UnitType.Carrier)).isTrue();
        test.game.setActiveSystem(HOME);
        assertThat(reaches(beta, UnitType.Carrier)).isFalse();
    }

    @Test
    void theCreussPlannerFindsTheStrikeThroughTaivra() {
        seat("ghost", "ghostagent");
        test.units(test.place("17", HOME), SPACE, seat, UnitType.Carrier, 1);
        String beta = "319";
        test.place("25", beta);

        assertThat(TacticalPlanner.needsCard(test.game, seat, plan(beta, UnitType.Carrier), MovementCard.TAIVRA))
                .isTrue();
        assertThat(TacticalPlanner.needsCard(test.game, seat, plan(beta, UnitType.Carrier), MovementCard.MENDOSA))
                .isFalse();
    }

    // The fastest ship on the board moves 2, so Mendosa brings a carrier (1) two systems away, but only one of them.
    @Test
    void mendosaRaisesOneShipToTheFastestSpeed() {
        seat("saar", "saaragent");
        test.units(test.place("26", HOME), SPACE, seat, UnitType.Carrier, 2);
        String far = twoAway(HOME);
        beside(HOME).stream()
                .filter(position -> beside(position).contains(far))
                .forEach(position -> test.place("39", position));
        test.place("27", far);
        test.units(test.place("28", "319"), SPACE, test.sol, UnitType.Cruiser, 1);
        activate(far);

        assertThat(reaches(far, UnitType.Carrier)).isFalse();
        assertThat(next(plan(far, UnitType.Carrier), "saaragent")).contains("FFCC_saar_exhaustAgent_saaragent");

        seat.getLeader("saaragent").orElseThrow().setExhausted(true);
        assertThat(reaches(far, UnitType.Carrier)).isTrue();
        Tile target = test.game.getTileByPosition(far);
        assertThat(MoveBudget.feasible(test.game, seat, target, List.of(new Departure(HOME, UnitType.Carrier, 2))))
                .isFalse();
    }

    @Test
    void aPlanWithinReachKeepsTheAgent() {
        seat("saar", "saaragent");
        test.units(test.place("26", HOME), SPACE, seat, UnitType.Carrier, 1);
        String near = beside(HOME).getFirst();
        test.place("27", near);
        activate(near);

        assertThat(next(plan(near, UnitType.Carrier), "saaragent")).isEmpty();
    }

    @Test
    void myruVosIsSpentOnlyUnderEnemySpaceCannon() {
        seat("firmament", "firmamentagent");
        test.units(test.place("26", HOME), SPACE, seat, UnitType.Carrier, 1);
        String near = beside(HOME).getFirst();
        Tile target = test.place("27", near);
        activate(near);
        assertThat(next(plan(near, UnitType.Carrier), "firmamentagent")).isEmpty();

        test.sol.addPlanet("newalbion");
        test.units(target, "newalbion", test.sol, UnitType.Pds, 1);
        assertThat(next(plan(near, UnitType.Carrier), "firmamentagent"))
                .contains("FFCC_firmament_exhaustAgent_firmamentagent");

        test.units(target, SPACE, seat, UnitType.Carrier, 1);
        assertThat(SpaceCannonWait.pending(test.game, seat, target)).isNotEmpty();
        seat.getLeader("firmamentagent").orElseThrow().setExhausted(true);
        assertThat(SpaceCannonWait.pending(test.game, seat, target)).isEmpty();
    }
}
