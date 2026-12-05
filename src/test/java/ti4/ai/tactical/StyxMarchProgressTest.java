package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.eval.FractureCampaign;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Constants;
import ti4.helpers.Units.UnitType;
import ti4.model.MapPositionMapper;
import ti4.testUtils.BaseTi4Test;

// Cause 3 of the untaken-Styx diagnosis (aiab9925a/b, aiab9915b): a stack parked at the door was valued as nearly a
// strike. Gravity Drive was added to every ship type, so move-1 dreadnoughts on an ingress three systems from Styx
// looked one activation away; every rear ship that joined the parked stack bought the whole prize again; a march
// parked on the seat's own planet was pinned there as a garrison; and a seat whose ingress lay outside its own slice
// halved every Styx stage. STYX_MARCH_PROGRESS fixes all four.
class StyxMarchProgressTest extends BaseTi4Test {

    private static final String EGRESS_A = "frac2";
    private static final String EGRESS_B = "frac6";

    private FractureScenario fracture;
    private Game game;
    private Player nekro;
    private long modified = 1;

    @BeforeEach
    void setUp() {
        fracture = new FractureScenario();
        game = fracture.board.test.game;
        nekro = fracture.nekro();
        game.setName("styxMarchProgress");
        FractureMarch.forget(game.getName());
        fracture.board.test.aiIsActive("action");
        nekro.addTech("gd");
    }

    @AfterEach
    void tearDown() {
        FractureMarch.forget(game.getName());
    }

    private void changed() {
        game.setLastModifiedDate(modified++);
    }

    private void progressOff() {
        AiExperiments.disable(nekro, Set.of(Experiment.STYX_MARCH_PROGRESS));
        changed();
    }

    private TacticalPlanner.Context context() {
        return new TacticalPlanner.Context(game, nekro);
    }

    private Tile styx() {
        return fracture.fracture(FractureScenario.STYX);
    }

    private void parkAtTheIngress(int dreadnoughts) {
        fracture.ships(fracture.ingress, UnitType.Dreadnought, dreadnoughts);
        fracture.ships(fracture.ingress, UnitType.Carrier, 1);
        fracture.board.test.units(fracture.ingress, "space", nekro, UnitType.Infantry, 4);
        changed();
    }

    private double shareFromTheIngress(TacticalPlanner.Context context) {
        return TacticalPlanner.styxShare(context, fracture.ingress, styx(), context.stageGroup(fracture.ingress), true);
    }

    private static boolean stepsIntoTheEgress(TacticalPlan plan, String ingress) {
        return plan.kind() == Kind.STAGE
                && (EGRESS_A.equals(plan.target()) || EGRESS_B.equals(plan.target()))
                && plan.moves().stream()
                        .anyMatch(move -> move.origin().equals(ingress) && move.type() == UnitType.Dreadnought);
    }

    // Rear ships at home that can join the stack, and a Sardakk fleet on a second ingress that threatens both egress
    // systems, so stepping in pays a counterstrike.
    private void rearShipsAndAThreatToTheEgress() {
        fracture.ships(AiTestGame.HOME, UnitType.Dreadnought, 1);
        fracture.ships(AiTestGame.HOME, UnitType.Carrier, 1);
        Tile gate = fracture.board.test.place("18", "000");
        gate.addToken(Constants.TOKEN_INGRESS, "space");
        fracture.board.test.units(gate, "space", fracture.board.sardakk, UnitType.Cruiser, 2);
        fracture.board.test.units(gate, "space", fracture.board.sardakk, UnitType.Dreadnought, 3);
        changed();
    }

    // The ingress is three systems from Styx. Dreadnoughts move 1: Gravity Drive speeds one of them, not all three,
    // so the stack needs three activations (0.85^2) instead of the old 1 + 1/2 (0.85^0.5).
    @Test
    void gravityDriveSpeedsOneShipNotTheWholeStack() {
        parkAtTheIngress(3);

        assertThat(shareFromTheIngress(context())).isCloseTo(0.85 * 0.85, within(1e-9));

        progressOff();
        assertThat(shareFromTheIngress(context())).isCloseTo(Math.pow(0.85, 0.5), within(1e-9));
    }

    // A lone dreadnought is the one ship Gravity Drive speeds, so its share is unchanged.
    @Test
    void aLoneDreadnoughtStillGetsTheBoost() {
        fracture.ships(fracture.ingress, UnitType.Dreadnought, 1);
        changed();
        double on = shareFromTheIngress(context());

        progressOff();
        assertThat(on).isCloseTo(shareFromTheIngress(context()), within(1e-9));
    }

    // Gravleash Maneuvers moves every non-fighter ship at the boosted pace, so the boost stays on every ship.
    @Test
    void gravleashKeepsTheBoostOnEveryShip() {
        nekro.addBreakthrough("letnevbt");
        nekro.setBreakthroughUnlocked("letnevbt", true);
        parkAtTheIngress(3);
        double on = shareFromTheIngress(context());

        progressOff();
        assertThat(on).isCloseTo(shareFromTheIngress(context()), within(1e-9));
    }

    // aiab9925b: sardakk's stack sat on its ingress and every turn rear ships joined it for the whole Styx prize
    // (STAGE@303 15.50 against STAGE@frac6 14.10). With the flag off the rear carrier and dreadnought joining the
    // parked stack outrank the step in; with it on the join is worth only what it adds and the parked stack steps in.
    @Test
    void aStackParkedAtTheIngressStepsIntoTheEgressInsteadOfStaying() {
        parkAtTheIngress(3);
        rearShipsAndAThreatToTheEgress();
        String ingress = fracture.ingress.getPosition();

        TacticalPlan on = TacticalPlanner.ranked(game, nekro).getFirst();
        assertThat(stepsIntoTheEgress(on, ingress)).as("%s", on).isTrue();

        progressOff();
        TacticalPlan off = TacticalPlanner.ranked(game, nekro).getFirst();
        assertThat(off.kind()).isEqualTo(Kind.STAGE);
        assertThat(off.target()).isEqualTo(ingress);
    }

    // The join alone: the parked stack's own march is subtracted, so the rear ships score only their small addition.
    @Test
    void joiningAParkedStackScoresOnlyWhatItAdds() {
        parkAtTheIngress(3);
        rearShipsAndAThreatToTheEgress();

        double on = joinScore();
        progressOff();
        double off = joinScore();

        assertThat(on).isLessThan(TacticalPlanner.MIN_SCORE);
        assertThat(off).isGreaterThan(10);
    }

    private double joinScore() {
        TacticalPlanner.Context context = context();
        Player neutral = TacticalPlanner.singleOpponent(game, nekro, styx());
        TacticalPlanner.Gathering join = TacticalPlanner.gather(
                        context, styx(), fracture.ingress, TacticalPlanner.STYX_MARCH_HORIZON)
                .orElseThrow();
        return TacticalPlanner.stagePlan(context, styx(), neutral, join)
                .orElseThrow()
                .score();
    }

    // The ingress is Nekro's own planet with a space dock and a Sardakk raid next door. Plain holdBack keeps two of
    // the three dreadnoughts home; once the march is remembered there, it releases them because the planet's real
    // risk (about 1 TG) is far below the march stake.
    @Test
    void aRememberedMarchReleasesItsShipsFromTheIngressGarrison() {
        nekro.addPlanet("lodor");
        fracture.board.test.units(fracture.ingress, "lodor", nekro, UnitType.Infantry, 1);
        fracture.board.test.units(fracture.ingress, "lodor", nekro, UnitType.Spacedock, 1);
        fracture.ships(fracture.ingress, UnitType.Dreadnought, 3);
        fracture.ships(fracture.ingress, UnitType.Carrier, 1);
        String near = MapPositionMapper.getAdjacentTilePositions(fracture.ingress.getPosition()).stream()
                .filter(position -> !"x".equals(position) && game.getTileByPosition(position) == null)
                .findFirst()
                .orElseThrow();
        Tile raid = fracture.board.test.place("46", near);
        fracture.board.test.units(raid, "space", fracture.board.sardakk, UnitType.Carrier, 2);
        fracture.board.test.units(raid, "space", fracture.board.sardakk, UnitType.Cruiser, 2);
        fracture.board.test.units(raid, "space", fracture.board.sardakk, UnitType.Infantry, 6);
        changed();

        assertThat(dreadnoughtsFree()).isEqualTo(1);

        FractureMarch.remember(game, nekro, fracture.ingress.getPosition());
        changed();
        assertThat(TacticalPlanner.marchRelease(context(), fracture.ingress)).isPositive();
        assertThat(dreadnoughtsFree()).isEqualTo(3);

        progressOff();
        assertThat(TacticalPlanner.marchRelease(context(), fracture.ingress)).isZero();
        assertThat(dreadnoughtsFree()).isEqualTo(1);
    }

    private int dreadnoughtsFree() {
        List<UnitMove> group = context().stageGroup(fracture.ingress);
        return group.stream()
                .filter(move -> move.type() == UnitType.Dreadnought)
                .mapToInt(UnitMove::count)
                .sum();
    }

    // aiab9925b: Sol sat on ingresses outside its slice and every Styx stage was halved by FOREIGN_ROUTE_SHARE. The
    // route share now follows reachability: a ship on (or one activation from) an ingress nobody else holds gets the
    // full share.
    @Test
    void routeShareFollowsReachabilityNotTerritory() {
        fracture.ingress.removeToken(Constants.TOKEN_INGRESS, "space");
        Tile gate = fracture.board.test.place("18", "000");
        gate.addToken(Constants.TOKEN_INGRESS, "space");
        changed();
        assertThat(FractureCampaign.routeShare(game, nekro)).isEqualTo(FractureCampaign.FOREIGN_ROUTE_SHARE);

        fracture.ships(gate, UnitType.Dreadnought, 1);
        changed();
        assertThat(FractureCampaign.routeShare(game, nekro)).isEqualTo(1);

        progressOff();
        assertThat(FractureCampaign.routeShare(game, nekro)).isEqualTo(FractureCampaign.FOREIGN_ROUTE_SHARE);
    }

    // An ingress with another player's ships on it is a route through a system someone else holds.
    @Test
    void anIngressAnotherPlayerHoldsKeepsTheForeignShare() {
        fracture.ingress.removeToken(Constants.TOKEN_INGRESS, "space");
        Tile gate = fracture.board.test.place("18", "000");
        gate.addToken(Constants.TOKEN_INGRESS, "space");
        fracture.ships(gate, UnitType.Dreadnought, 1);
        fracture.board.test.units(gate, "space", fracture.board.sardakk, UnitType.Cruiser, 1);
        changed();

        assertThat(FractureCampaign.routeShare(game, nekro)).isEqualTo(FractureCampaign.FOREIGN_ROUTE_SHARE);
    }
}
