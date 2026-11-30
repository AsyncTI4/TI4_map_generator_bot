package ti4.ai.yin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.eval.FracturePrize;
import ti4.ai.scoring.WinOdds;
import ti4.ai.scoring.WinRace;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;
import ti4.service.map.FractureService;
import ti4.testUtils.BaseTi4Test;

// A rival Yin with Dannel of the Tenth unlocked threatens Styx without any ships: the hero commits infantry straight
// onto the planet. With YIN_STYX on for the seat doing the forecasting, the win race and the win odds count that
// landing as a Styx point once it wins at least half the time. The Yin has no fleet, so the ship take is zero and
// everything measured here is the hero part.
class DannelStyxThreatTest extends BaseTi4Test {

    private YinTestBoard board;
    private Game game;
    private Player viewer;

    @BeforeEach
    void setUp() {
        board = new YinTestBoard();
        game = board.test.game;
        viewer = board.sol;
        FractureService.spawnFracture(null, game);
        board.yin.setTg(3);
        game.setPhaseOfGame("action");
        game.scorePublicObjective(board.yin.getUserID(), game.addCustomPO("Test points", 9));
    }

    private void unlockHero() {
        board.yin.unsafeGetLeader(DannelPlan.HERO).setLocked(false);
    }

    @Test
    void anUnlockedHeroLandsOnStyxMoreOftenThanNot() {
        unlockHero();

        assertThat(DannelPlan.styxLandingWin(game, board.yin)).isGreaterThanOrEqualTo(WinOdds.MAJORITY);
        assertThat(WinRace.styxTakePoint(game, viewer, board.yin)).isEqualTo(1);
        assertThat(WinOdds.reachesGoal(game, viewer, board.yin)).isGreaterThanOrEqualTo(WinOdds.MAJORITY);
    }

    // Landing slots count planets, not infantry: one free slot still lets Dannel put all 3 infantry on Styx, so the
    // threat is the same as with plastic to spare. No slot at all means no landing.
    @Test
    void oneLandingSlotStillLandsThreeInfantry() {
        unlockHero();
        board.test.units(board.home, "darien", board.yin, UnitType.Infantry, 1);
        double spare = DannelPlan.styxLandingWin(game, board.yin);
        String infantry = UnitType.Infantry.getValue();
        int occupied = board.yin.getUnitCap(infantry) - DannelPlan.landingSlots(game, board.yin);

        board.yin.setUnitCap(infantry, occupied + 1);
        assertThat(DannelPlan.landingSlots(game, board.yin)).isEqualTo(1);
        assertThat(DannelPlan.styxLandingWin(game, board.yin)).isEqualTo(spare);

        board.yin.setUnitCap(infantry, occupied);
        assertThat(DannelPlan.landingSlots(game, board.yin)).isZero();
        assertThat(DannelPlan.styxLandingWin(game, board.yin)).isZero();
    }

    @Test
    void aLockedHeroIsNoThreat() {
        assertThat(DannelPlan.styxLandingWin(game, board.yin)).isZero();
        assertThat(WinRace.styxTakePoint(game, viewer, board.yin)).isZero();
        assertThat(WinOdds.reachesGoal(game, viewer, board.yin)).isLessThan(WinOdds.MAJORITY);
    }

    // A used hero is purged: the leader is gone.
    @Test
    void aUsedHeroIsNoThreat() {
        unlockHero();
        board.yin.removeLeader(DannelPlan.HERO);

        assertThat(WinRace.styxTakePoint(game, viewer, board.yin)).isZero();
    }

    @Test
    void aYinAlreadyHoldingStyxIsNotCountedAgain() {
        unlockHero();
        board.yin.addPlanet(FracturePrize.STYX);

        assertThat(DannelPlan.styxLandingWin(game, board.yin)).isZero();
    }

    // The gate is the viewer's flag, not the rival's.
    @Test
    void theViewersFlagOffIgnoresTheHero() {
        unlockHero();
        AiExperiments.disable(viewer, Set.of(Experiment.YIN_STYX));

        assertThat(WinRace.styxTakePoint(game, viewer, board.yin)).isZero();
        assertThat(WinOdds.reachesGoal(game, viewer, board.yin)).isLessThan(WinOdds.MAJORITY);
    }
}
