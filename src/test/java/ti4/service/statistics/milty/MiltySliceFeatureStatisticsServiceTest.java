package ti4.service.statistics.milty;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.service.draft.DraftTileManager;
import ti4.service.statistics.milty.MiltySliceFeatureStatisticsService.Tally;
import ti4.service.statistics.milty.SliceShapes.Shape;
import ti4.service.statistics.milty.SliceShapes.ValueBand;
import ti4.testUtils.BaseTi4Test;

class MiltySliceFeatureStatisticsServiceTest extends BaseTi4Test {

    // Slice tile order is left, front, right, 5th tile (towards the next seat), next to Mecatol Rex.
    private static final String PLAIN = "19,20,21,22,23";
    private static final String RIFT_IN_CORE = "41,24,27,28,29";
    private static final String RIFT_AS_5TH = "24,27,28,41,29";
    private static final String RICH = "19,19,19,19,19";
    private static final String EMPTY = "46,46,46,46,46";
    private static final List<String> COLORS = List.of("red", "blue", "green", "yellow", "purple", "black");

    private record Seat(String faction, char slice, int secrets) {}

    // 6pStandard seats sit in number order, and each seat's 5th tile lies towards the next seat.
    private static Game sixPlayerGame() {
        return game(
                "six",
                2,
                "6pStandard",
                List.of(PLAIN, RIFT_AS_5TH, RIFT_IN_CORE, PLAIN, PLAIN, PLAIN, PLAIN),
                new Seat("sol", 'B', 2),
                new Seat("hacan", 'A', 0),
                new Seat("xxcha", 'C', 1),
                new Seat("jolnar", 'D', 0),
                new Seat("letnev", 'E', 0),
                new Seat("l1z1x", 'F', 0));
    }

    @Test
    void theFlankingFifthTileComesFromThePreviousSeat() {
        assertThat(MiltySeatRing.flankingSeat(1, 6, Mapper.getMapTemplate("6pStandard"), 3))
                .isEqualTo(6);
        assertThat(MiltySeatRing.flankingSeat(2, 6, Mapper.getMapTemplate("6pStandard"), 3))
                .isEqualTo(1);
    }

    @Test
    void eachSliceShapeCountsItsOwnTiles() {
        Tally tally = MiltySliceFeatureStatisticsService.tally(List.of(sixPlayerGame()));

        assertThat(tally.games).isEqualTo(1);
        assertThat(tally.players).isEqualTo(6);
        // Only xxcha has the rift among the core 4.
        assertThat(tally.features.get(Shape.CORE).get(SliceFeature.GRAVITY_RIFT).players)
                .isEqualTo(1);
        assertThat(tally.features.get(Shape.CORE).get(SliceFeature.NO_ANOMALY).players)
                .isEqualTo(5);
        // The drafted 5 adds sol's 5th-tile rift.
        assertThat(tally.features.get(Shape.DRAFTED).get(SliceFeature.GRAVITY_RIFT).players)
                .isEqualTo(2);
        assertThat(tally.features.get(Shape.DRAFTED).get(SliceFeature.GRAVITY_RIFT).wins)
                .isEqualTo(1);
        // Sol's 5th tile also flanks hacan (seat 2), so the 6-tile shape gives it to hacan too.
        assertThat(tally.features.get(Shape.SIX_TILES).get(SliceFeature.GRAVITY_RIFT).players)
                .isEqualTo(3);
        // xxcha, the only core rift, scored 1 of 2 VP.
        assertThat(tally.features.get(Shape.CORE).get(SliceFeature.GRAVITY_RIFT).nonWinnerVpShare())
                .isCloseTo(0.5, within(1e-9));
        assertThat(tally.baseline.expectedRate()).isCloseTo(1.0 / 6, within(1e-9));
    }

    @Test
    void sliceValueIsComparedWithTheTableAndFifthTilesCountHalfInTheSixTileShape() {
        Game game = game(
                "values",
                2,
                "6pStandard",
                List.of(RICH, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY),
                new Seat("sol", 'A', 2),
                new Seat("hacan", 'B', 0),
                new Seat("xxcha", 'C', 0),
                new Seat("jolnar", 'D', 0),
                new Seat("letnev", 'E', 0),
                new Seat("l1z1x", 'F', 0));
        double rich = DraftTileManager.findTile("19").abstractValue();
        double empty = DraftTileManager.findTile("46").abstractValue();

        Tally tally = MiltySliceFeatureStatisticsService.tally(List.of(game));

        var core = tally.values.get(Shape.CORE);
        assertThat(core.get(ValueBand.BEST).players).isEqualTo(1);
        assertThat(core.get(ValueBand.BEST).wins).isEqualTo(1);
        assertThat(core.get(ValueBand.STRONGER).players).isEqualTo(1);
        assertThat(core.get(ValueBand.WORST).players).isEqualTo(5);
        assertThat(core.get(ValueBand.WEAKER).players).isEqualTo(5);
        var sixTiles = tally.values.get(Shape.SIX_TILES);
        // Sol: core 4 + half their own 5th tile + half seat 6's empty 5th tile.
        assertThat(sixTiles.get(ValueBand.BEST).sliceValue()).isCloseTo(4.5 * rich + 0.5 * empty, within(1e-9));
        // Hacan alone gets half of sol's rich 5th tile, which lifts them out of the worst spot.
        assertThat(sixTiles.get(ValueBand.WORST).players).isEqualTo(4);
        assertThat(tally.values.get(Shape.DRAFTED).get(ValueBand.WORST).players).isEqualTo(5);
    }

    @Test
    void victoryPointsAreScaledByTheGoalAndExpectedWinsByThePlayerCount() {
        Game fourPlayers = game(
                "four",
                4,
                "null",
                List.of(RIFT_IN_CORE, PLAIN, PLAIN, PLAIN, PLAIN),
                new Seat("sol", 'A', 2),
                new Seat("hacan", 'B', 4),
                new Seat("xxcha", 'C', 0),
                new Seat("jolnar", 'D', 0));

        var rift = MiltySliceFeatureStatisticsService.tally(List.of(sixPlayerGame(), fourPlayers))
                .features
                .get(Shape.CORE)
                .get(SliceFeature.GRAVITY_RIFT);

        // xxcha in the 6-player game (1 of 2 VP) and sol in the 4-player game (2 of 4 VP).
        assertThat(rift.players).isEqualTo(2);
        assertThat(rift.wins).isZero();
        assertThat(rift.expectedRate()).isCloseTo((1.0 / 6 + 1.0 / 4) / 2, within(1e-9));
        assertThat(rift.nonWinnerVpShare()).isCloseTo(0.5, within(1e-9));
    }

    @Test
    void gamesWithoutAUsableDraftAreCountedAsSkipped() {
        Game noDraft = sixPlayerGame();
        noDraft.setMiltyDraftString("||||null");
        Game randomSetup = game(
                "random",
                2,
                "null",
                List.of(RIFT_IN_CORE, PLAIN, PLAIN),
                new Seat("sol", 'A', 2),
                new Seat("hacan", 'B', 0),
                new Seat("xxcha", 'C', 0));
        Game shortSlices = game(
                "short",
                2,
                "null",
                List.of("19,20,21,22", PLAIN, PLAIN, PLAIN),
                new Seat("sol", 'A', 2),
                new Seat("hacan", 'B', 0),
                new Seat("xxcha", 'C', 0));
        Game strangers = sixPlayerGame();
        strangers.setMiltyDraftString(
                strangers.getMiltyDraftString().replace("sol", "naalu").replace("-user", "-old"));

        Tally tally = MiltySliceFeatureStatisticsService.tally(List.of(noDraft, randomSetup, shortSlices, strangers));

        assertThat(tally.games).isZero();
        assertThat(tally.noDraftData).isEqualTo(1);
        assertThat(tally.randomSetups).isEqualTo(1);
        assertThat(tally.nonStandardSlices).isEqualTo(1);
        assertThat(tally.unmatchedPlayers).isEqualTo(1);
    }

    @Test
    void replacedPlayersAreMatchedByFactionIncludingKeleres() {
        Game game = game(
                "replaced",
                2,
                "null",
                List.of(RIFT_IN_CORE, PLAIN, PLAIN, PLAIN),
                new Seat("keleresa", 'A', 2),
                new Seat("hacan", 'B', 0),
                new Seat("xxcha", 'C', 0));
        // The draft knew the seats' earlier owners, and Keleres by the flavour offered in the draft.
        game.setMiltyDraftString(
                game.getMiltyDraftString().replace("-user", "-old").replace("keleresa,", "keleresm,"));

        Tally tally = MiltySliceFeatureStatisticsService.tally(List.of(game));

        assertThat(tally.games).isEqualTo(1);
        assertThat(tally.features.get(Shape.CORE).get(SliceFeature.GRAVITY_RIFT).wins)
                .isEqualTo(1);
    }

    @Test
    void theReportAndChartsCoverEveryShape() {
        List<String> blocks = MiltySliceFeatureStatisticsService.buildReport(List.of(sixPlayerGame()));

        assertThat(blocks).hasSize(1 + 2 * Shape.values().length);
        assertThat(blocks.getFirst()).contains("Games analysed: 1 | Players: 6");
        assertThat(blocks.get(1)).startsWith("### Core 4 tiles: anomalies").contains("**Gravity rift**");
        assertThat(blocks.get(2)).startsWith("### Core 4 tiles: slice value").contains("**Best at the table**");
        assertThat(blocks).allSatisfy(block -> assertThat(block).hasSizeLessThan(2000));
        assertThat(MiltySliceFeatureStatisticsService.charts(
                        MiltySliceFeatureStatisticsService.tally(List.of(sixPlayerGame()))))
                .hasSize(2 * Shape.values().length);
    }

    private static Game game(String name, int goal, String template, List<String> slices, Seat... seats) {
        Game game = new Game();
        game.setName(name);
        game.setVp(goal);
        game.setRound(3);
        game.setHasEnded(true);
        List<String> userIds = new ArrayList<>();
        List<String> picks = new ArrayList<>();
        for (int i = 0; i < seats.length; i++) {
            Seat seat = seats[i];
            String userId = seat.faction() + "-user";
            Player player = game.addPlayer(userId, userId);
            player.setFaction(seat.faction());
            player.setColor(COLORS.get(i));
            for (int secret = 0; secret < seat.secrets(); secret++) {
                player.setSecretScored("so_" + seat.faction() + secret);
            }
            userIds.add(userId);
            picks.add(seat.faction() + "," + seat.slice() + "," + (i + 1));
        }
        game.setMiltyDraftString(String.join(
                "|",
                String.join(";", slices),
                "sol,hacan",
                String.join(",", userIds),
                String.join(";", picks),
                template));
        return game;
    }
}
