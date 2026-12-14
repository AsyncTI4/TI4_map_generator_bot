package ti4.service.fow;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.AliasHandler;
import ti4.service.game.GameModeService;
import ti4.service.game.GameSummaryService;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.testUtils.BaseTi4Test;

class TacticalFogServiceTest extends BaseTi4Test {

    private static final String SOL_HOME_POS = "101";
    private static final String NEKRO_HOME_POS = "104";
    private static final String BLUE_SYSTEM_POS = "000";
    private static final String RED_SYSTEM_POS = "202";
    private static final String LATER_POS = "303";

    private Game game;
    private String nekroHome;
    private Player sol;
    private Player nekro;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("tactical-fog-test");
        game.setFowMode(true);
        sol = game.addPlayer("200000000000000001", "Sol");
        sol.setFaction("sol");
        sol.setColor("blue");
        nekro = game.addPlayer("200000000000000002", "Nekro");
        nekro.setFaction("nekro");
        nekro.setColor("black");
        // Home system tiles are found by the faction's tile alias, as Player.getHomeSystemTile does.
        nekroHome = AliasHandler.resolveTile("nekro");
        game.setTile(new Tile(AliasHandler.resolveTile("sol"), SOL_HOME_POS));
        game.setTile(new Tile(nekroHome, NEKRO_HOME_POS));
        game.setTile(new Tile("18", BLUE_SYSTEM_POS));
        game.setTile(new Tile("41", RED_SYSTEM_POS));
    }

    private void endSetup() {
        game.setPhaseOfGame("action");
    }

    @Test
    void nothingIsChartedWhileSetupIsRunning() {
        TacticalFogService.setActive(game, true);

        TacticalFogService.refreshChart(game);

        assertThat(TacticalFogService.isCharted(game)).isFalse();
        assertThat(sol.getFogTiles()).isEmpty();
    }

    @Test
    void theMapIsChartedForEveryPlayerOnceSetupEnds() {
        TacticalFogService.setActive(game, true);
        endSetup();

        TacticalFogService.refreshChart(game);

        assertThat(sol.getFogTiles()).containsEntry(BLUE_SYSTEM_POS, "18").containsEntry(RED_SYSTEM_POS, "41");
        assertThat(nekro.getFogTiles()).containsKeys(BLUE_SYSTEM_POS, RED_SYSTEM_POS);
        // Charted systems carry no round label: the player has charted them, not seen them.
        assertThat(sol.getFogLabels()).doesNotContainKey(BLUE_SYSTEM_POS);
        assertThat(TacticalFogService.isChartedOnly(game, sol, BLUE_SYSTEM_POS)).isTrue();
    }

    @Test
    void turningItOnAfterSetupChartsAtOnce() {
        endSetup();

        TacticalFogService.setActive(game, true);

        assertThat(TacticalFogService.isCharted(game)).isTrue();
        assertThat(sol.getFogTiles()).containsKey(RED_SYSTEM_POS);
    }

    @Test
    void otherHomeSystemsStayHiddenByDefaultButYourOwnIsCharted() {
        endSetup();
        TacticalFogService.setActive(game, true);

        assertThat(sol.getFogTiles()).containsKey(SOL_HOME_POS).doesNotContainKey(NEKRO_HOME_POS);
        assertThat(nekro.getFogTiles()).containsKey(NEKRO_HOME_POS).doesNotContainKey(SOL_HOME_POS);
    }

    @Test
    void chartingHomeSystemsCanBeToggledLater() {
        endSetup();
        TacticalFogService.setActive(game, true);

        TacticalFogService.setChartsHomeSystems(game, true);
        assertThat(sol.getFogTiles()).containsEntry(NEKRO_HOME_POS, nekroHome);

        TacticalFogService.setChartsHomeSystems(game, false);
        assertThat(sol.getFogTiles()).doesNotContainKey(NEKRO_HOME_POS);
    }

    // A home system the player has actually seen stays in their memory when home systems are hidden again.
    @Test
    void hidingHomeSystemsKeepsOnesThePlayerHasSeen() {
        endSetup();
        TacticalFogService.setActive(game, true);
        TacticalFogService.setChartsHomeSystems(game, true);
        sol.updateFogTile(game.getTileByPosition(NEKRO_HOME_POS), "Rnd 2");

        TacticalFogService.setChartsHomeSystems(game, false);

        assertThat(sol.getFogTiles()).containsKey(NEKRO_HOME_POS);
    }

    @Test
    void systemsAddedAfterChartingAreNotCharted() {
        endSetup();
        TacticalFogService.setActive(game, true);

        game.setTile(new Tile("19", LATER_POS));
        TacticalFogService.refreshChart(game);

        assertThat(sol.getFogTiles()).doesNotContainKey(LATER_POS);
        assertThat(sol.buildFogTile(LATER_POS, sol).getTileID()).isEqualTo("0b");
    }

    // With FoW+ / Hide unexplored map an uncharted system shows nothing, a charted one still shows its tile.
    @Test
    void hiddenUnexploredTilesStillShowChartedSystems() {
        game.setFowOption(FOWOption.HIDE_MAP, true);
        endSetup();
        TacticalFogService.setActive(game, true);
        game.setTile(new Tile("19", LATER_POS));

        assertThat(sol.buildFogTile(LATER_POS, sol)).isNull();
        assertThat(sol.buildFogTile(NEKRO_HOME_POS, sol)).isNull();
        assertThat(sol.buildFogTile(RED_SYSTEM_POS, sol).getTileID()).isEqualTo("41");
    }

    @Test
    void chartingAgainPicksUpTheCurrentMap() {
        endSetup();
        TacticalFogService.setActive(game, true);
        game.setTile(new Tile("19", LATER_POS));

        TacticalFogService.chart(game);

        assertThat(sol.getFogTiles()).containsEntry(LATER_POS, "19");
    }

    @Test
    void turningItOffForgetsOnlyChartedSystems() {
        endSetup();
        TacticalFogService.setActive(game, true);
        sol.updateFogTile(game.getTileByPosition(RED_SYSTEM_POS), "Rnd 1");

        TacticalFogService.setActive(game, false);

        assertThat(sol.getFogTiles()).containsOnlyKeys(RED_SYSTEM_POS);
        assertThat(TacticalFogService.isCharted(game)).isFalse();
    }

    // Light fog treats remembered systems as visible; a charted system must not count as remembered.
    @Test
    void lightFogDoesNotRevealChartedSystems() {
        game.setLightFogMode(true);
        endSetup();
        TacticalFogService.setActive(game, true);

        assertThat(game.getTileByPosition(RED_SYSTEM_POS).hasFog(sol)).isTrue();
    }

    private void chartWithRemap(boolean remap) {
        endSetup();
        TacticalFogService.setActive(game, true);
        TacticalFogService.setRemapsChangedTiles(game, remap);
    }

    @Test
    void withoutRemapPlayersKeepTheOldChartedTile() {
        chartWithRemap(false);
        game.setTile(new Tile("19", RED_SYSTEM_POS));

        TacticalFogService.refreshChart(game);

        assertThat(sol.getFogTiles()).containsEntry(RED_SYSTEM_POS, "41");
    }

    @Test
    void remapUpdatesAChangedChartedTileForEveryPlayer() {
        chartWithRemap(true);
        game.setTile(new Tile("19", RED_SYSTEM_POS));

        TacticalFogService.refreshChart(game);

        assertThat(sol.getFogTiles()).containsEntry(RED_SYSTEM_POS, "19");
        assertThat(nekro.getFogTiles()).containsEntry(RED_SYSTEM_POS, "19");
        assertThat(TacticalFogService.chartedSystems(game)).containsEntry(RED_SYSTEM_POS, "19");
        assertThat(TacticalFogService.isChartedOnly(game, sol, RED_SYSTEM_POS)).isTrue();
    }

    // Two systems trading places (e.g. a GM moving planets) are both remapped.
    @Test
    void remapFollowsSwappedTiles() {
        chartWithRemap(true);
        game.setTile(new Tile("41", BLUE_SYSTEM_POS));
        game.setTile(new Tile("18", RED_SYSTEM_POS));

        TacticalFogService.refreshChart(game);

        assertThat(sol.getFogTiles()).containsEntry(BLUE_SYSTEM_POS, "41").containsEntry(RED_SYSTEM_POS, "18");
    }

    // A system the player has seen keeps its "last seen" round label but shows the new tile.
    @Test
    void remapKeepsTheRoundLabelOfASeenSystem() {
        chartWithRemap(true);
        sol.updateFogTile(game.getTileByPosition(RED_SYSTEM_POS), "Rnd 1");
        game.setTile(new Tile("19", RED_SYSTEM_POS));

        TacticalFogService.refreshChart(game);

        assertThat(sol.getFogTiles()).containsEntry(RED_SYSTEM_POS, "19");
        assertThat(sol.getFogLabels()).containsEntry(RED_SYSTEM_POS, "Rnd 1");
    }

    @Test
    void remapForgetsARemovedTile() {
        chartWithRemap(true);
        game.removeTile(RED_SYSTEM_POS);

        TacticalFogService.refreshChart(game);

        assertThat(sol.getFogTiles()).doesNotContainKey(RED_SYSTEM_POS);
        assertThat(TacticalFogService.chartedSystems(game)).doesNotContainKey(RED_SYSTEM_POS);
    }

    // Moving a home system onto a charted position must not reveal it while home systems are hidden.
    @Test
    void remapDoesNotRevealAHomeSystemMovedOntoAChartedPosition() {
        chartWithRemap(true);
        game.removeTile(NEKRO_HOME_POS);
        game.setTile(new Tile(nekroHome, RED_SYSTEM_POS));

        TacticalFogService.refreshChart(game);

        assertThat(sol.getFogTiles()).doesNotContainKey(RED_SYSTEM_POS);
        assertThat(nekro.getFogTiles()).containsEntry(RED_SYSTEM_POS, nekroHome);
    }

    @Test
    void remapDoesNotChartSystemsAddedAtNewPositions() {
        chartWithRemap(true);
        game.setTile(new Tile("19", LATER_POS));

        TacticalFogService.refreshChart(game);

        assertThat(sol.getFogTiles()).doesNotContainKey(LATER_POS);
    }

    @Test
    void itIsListedAsAScenario() {
        TacticalFogService.setActive(game, true);

        assertThat(GameModeService.getModes(game)).contains("Tactical Fog");
        assertThat(GameSummaryService.ModeBreakdown.of(game).scenarios()).contains("Tactical Fog");
    }

    // The flag alone does nothing outside Fog of War: there is no fog to chart.
    @Test
    void itDoesNothingOutsideFogOfWar() {
        game.setFowMode(false);
        game.setTacticalFogMode(true);
        endSetup();

        TacticalFogService.refreshChart(game);

        assertThat(TacticalFogService.isActive(game)).isFalse();
        assertThat(sol.getFogTiles()).isEmpty();
    }

    @Test
    void theChartSurvivesEncoding() {
        Map<String, String> chart = new LinkedHashMap<>();
        chart.put("000", "18");
        chart.put("tl", "82b");

        assertThat(TacticalFogService.decode(TacticalFogService.encode(chart))).isEqualTo(chart);
        assertThat(TacticalFogService.decode("")).isEmpty();
    }
}
