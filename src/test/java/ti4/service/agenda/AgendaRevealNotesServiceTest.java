package ti4.service.agenda;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Constants;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class AgendaRevealNotesServiceTest extends BaseTi4Test {

    private Game game;
    private Player sol;
    private Player hacan;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("agenda-notes-test");
        sol = game.addPlayer("200000000000000001", "Sol");
        sol.setFaction("sol");
        sol.setColor("blue");
        giveFactionUnits(sol);
        sol.setTacticalCC(1);
        sol.setFleetCC(2);
        sol.setStrategicCC(2);
        hacan = game.addPlayer("200000000000000002", "Hacan");
        hacan.setFaction("hacan");
        hacan.setColor("yellow");
        giveFactionUnits(hacan);
        hacan.setTacticalCC(2);
        hacan.setFleetCC(2);
        hacan.setStrategicCC(4);
    }

    @Test
    void wormholeResearchListsShipLossesPerAlphaOrBetaSystemAndCommandTokens() {
        // Lodor (tile 26) has an alpha wormhole; tile 19 has none and must not be listed.
        Tile lodor = new Tile("26", "101");
        game.setTile(lodor);
        addShips(lodor, sol, UnitType.Dreadnought, 1);
        addShips(lodor, sol, UnitType.Fighter, 2);
        addShips(lodor, hacan, UnitType.Carrier, 1);
        Tile noWormhole = new Tile("19", "102");
        game.setTile(noWormhole);
        addShips(noWormhole, hacan, UnitType.Dreadnought, 1);

        String notes = AgendaRevealNotesService.buildNotes(game, "wormhole_research");

        assertThat(notes.lines()).allMatch(line -> line.startsWith("-# "));
        assertThat(notes)
                .contains("101: " + sol.getFactionEmoji() + " 5, " + hacan.getFactionEmoji() + " 3")
                .doesNotContain("102")
                .contains("Command tokens: " + sol.getFactionEmoji() + " 1/2/2, " + hacan.getFactionEmoji() + " 2/2/4");
    }

    @Test
    void wormholeResearchSaysSoWhenNoShipsWouldBeDestroyed() {
        game.setTile(new Tile("26", "101"));

        assertThat(AgendaRevealNotesService.buildNotes(game, "wormhole_research"))
                .contains("no ships in alpha or beta wormhole systems")
                .contains("Command tokens:");
    }

    @Test
    void armsReductionListsExcessShipsAndTechSkipPlanetValues() {
        Tile wellon = new Tile("19", "102");
        game.setTile(wellon);
        addShips(wellon, sol, UnitType.Dreadnought, 3);
        addShips(wellon, sol, UnitType.Cruiser, 5);
        hacan.addPlanet("wellon");

        assertThat(AgendaRevealNotesService.buildNotes(game, "arms_reduction"))
                .contains("For: " + sol.getFactionEmoji() + " 1 dreadnought and 1 cruiser")
                .contains(hacan.getFactionEmoji() + " 1/2");
    }

    @Test
    void plowsharesListsInfantryDestroyedAndPlanetsThatGetInfantry() {
        Tile lodor = new Tile("26", "101");
        game.setTile(lodor);
        sol.addPlanet("lodor");
        lodor.addUnit("lodor", Units.getUnitKey(UnitType.Infantry, Mapper.getColorID(sol.getColor())), 3);

        assertThat(AgendaRevealNotesService.buildNotes(game, "plowshares"))
                .contains("For: infantry destroyed and trade goods gained: " + sol.getFactionEmoji() + " 2")
                .contains("Against: infantry placed: " + sol.getFactionEmoji() + " 1");
    }

    @Test
    void pdsAgendasListWhoLosesPds() {
        Tile lodor = new Tile("26", "101");
        game.setTile(lodor);
        lodor.addUnit("lodor", Units.getUnitKey(UnitType.Pds, Mapper.getColorID(sol.getColor())), 1);

        assertThat(AgendaRevealNotesService.buildNotes(game, "defense_act"))
                .isEqualTo("-# Against: loses 1 PDS: " + sol.getFactionEmoji());
        assertThat(AgendaRevealNotesService.buildNotes(game, "travel_ban"))
                .contains("101: " + sol.getFactionEmoji() + " 1");
    }

    @Test
    void wormholeReconCountsTokensPlacedPerFaction() {
        Tile lodor = new Tile("26", "101");
        game.setTile(lodor);
        addShips(lodor, sol, UnitType.Destroyer, 1);

        assertThat(AgendaRevealNotesService.buildNotes(game, "wormhole_recon"))
                .isEqualTo("-# Against: command tokens placed: " + sol.getFactionEmoji() + " 1 (101)");
    }

    @Test
    void commandTokenAgendasShowFleetPoolsAndStandardizationChange() {
        hacan.setFleetCC(5);

        assertThat(AgendaRevealNotesService.buildNotes(game, "regulations"))
                .isEqualTo(
                        "-# Fleet pools: " + sol.getFactionEmoji() + " 2, " + hacan.getFactionEmoji() + " 5 (For: -1)");
        assertThat(AgendaRevealNotesService.buildNotes(game, "standardization"))
                .isEqualTo("-# Command token change if elected: " + sol.getFactionEmoji() + " +3, "
                        + hacan.getFactionEmoji() + " -3");
    }

    @Test
    void cardAndTradeGoodAgendasShowCounts() {
        for (String card : new String[] {"sabotage", "sabotage2", "sabotage3", "sabotage4", "sabotage5"}) {
            sol.setActionCard(card);
        }
        sol.addTech("ws");
        hacan.setTg(7);
        Tile lodor = new Tile("26", "101");
        game.setTile(lodor);
        lodor.addUnit("lodor", Units.getUnitKey(UnitType.Mech, Mapper.getColorID(hacan.getColor())), 2);

        assertThat(AgendaRevealNotesService.buildNotes(game, "sanctions"))
                .isEqualTo("-# Action cards lost (For/Against): " + sol.getFactionEmoji() + " 2/1, "
                        + hacan.getFactionEmoji() + " 0/0");
        assertThat(AgendaRevealNotesService.buildNotes(game, "schematics"))
                .isEqualTo("-# War sun technology: " + sol.getFactionEmoji() + " (5 action cards)");
        assertThat(AgendaRevealNotesService.buildNotes(game, "economic_equality"))
                .isEqualTo("-# Trade goods: " + sol.getFactionEmoji() + " 0, " + hacan.getFactionEmoji() + " 7");
        assertThat(AgendaRevealNotesService.buildNotes(game, "rearmament"))
                .isEqualTo("-# Mechs on the board: " + sol.getFactionEmoji() + " 0, " + hacan.getFactionEmoji() + " 2");
    }

    @Test
    void sanctionsSparesCraftyPlayersOnForButNotOnAgainst() {
        // Yssaril's Crafty lets them hold any number of action cards, so the hand limit of 3 never applies;
        // the Against outcome still discards 1 at random.
        Player yssaril = game.addPlayer("200000000000000003", "Yssaril");
        yssaril.setFaction("yssaril");
        yssaril.setColor("green");
        yssaril.addAbility("crafty");
        giveActionCards(yssaril, 5);

        assertThat(AgendaRevealNotesService.buildNotes(game, "sanctions")).endsWith(yssaril.getFactionEmoji() + " 0/1");
    }

    @Test
    void sanctionsSparesIntergalacticLibraryLoansOwnersOnBothOutcomes() {
        // The Xyrix tech makes the hand limit unaffected by laws and stops laws discarding their action cards.
        Player xyrix = addXyrixPlayer();
        xyrix.addTech("frmiscxyrixg");
        giveActionCards(xyrix, 5);

        assertThat(AgendaRevealNotesService.buildNotes(game, "sanctions")).endsWith(xyrix.getFactionEmoji() + " 0/0");
    }

    @Test
    void sanctionsRaisesTheLimitToSixForAnUnlockedXyrixCommander() {
        // Strificus the Seeker adds 3 to whatever the limit is, so Sanctions leaves them a limit of 6, not 3.
        Player xyrix = addXyrixPlayer();
        xyrix.addLeader("xyrixcommander");
        xyrix.getLeader("xyrixcommander").orElseThrow().setLocked(false);
        giveActionCards(xyrix, 8);

        assertThat(AgendaRevealNotesService.buildNotes(game, "sanctions")).endsWith(xyrix.getFactionEmoji() + " 2/1");
    }

    @Test
    void sanctionsKeepsTheLimitAtThreeWhileTheXyrixCommanderIsLocked() {
        Player xyrix = addXyrixPlayer();
        xyrix.addLeader("xyrixcommander");
        giveActionCards(xyrix, 8);

        assertThat(AgendaRevealNotesService.buildNotes(game, "sanctions")).endsWith(xyrix.getFactionEmoji() + " 5/1");
    }

    private Player addXyrixPlayer() {
        Player xyrix = game.addPlayer("200000000000000004", "Xyrix");
        xyrix.setFaction("xyrix");
        xyrix.setColor("purple");
        return xyrix;
    }

    private static void giveActionCards(Player player, int count) {
        for (int i = 1; i <= count; i++) {
            player.setActionCard("sabotage" + i);
        }
    }

    @Test
    void otherAgendasAndFogGamesGetNoNotes() {
        assertThat(AgendaRevealNotesService.buildNotes(game, "mutiny")).isEmpty();

        game.setFowMode(true);
        assertThat(AgendaRevealNotesService.buildNotes(game, "wormhole_research"))
                .isEmpty();
    }

    private static void giveFactionUnits(Player player) {
        player.setUnitsOwned(
                new HashSet<>(Mapper.getFaction(player.getFaction()).getUnits()));
    }

    private static void addShips(Tile tile, Player player, UnitType type, int count) {
        tile.addUnit(Constants.SPACE, Units.getUnitKey(type, Mapper.getColorID(player.getColor())), count);
    }
}
