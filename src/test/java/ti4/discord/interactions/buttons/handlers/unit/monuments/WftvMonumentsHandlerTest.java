package ti4.discord.interactions.buttons.handlers.unit.monuments;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.AgendaWhensAftersHelper;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.Constants;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.service.game.MonumentsService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;
import ti4.testUtils.BaseTi4Test;

class WftvMonumentsHandlerTest extends BaseTi4Test {

    private Game game;
    private MockedStatic<MessageHelper> messages;
    private final ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);

    @BeforeEach
    void setUp() {
        when(event.getComponentId()).thenReturn("test");
        game = new Game();
        game.newGameSetup();
        game.setName("wftv-monuments-test");
        game.setMonumentsMode(true);
        messages = mockStatic(MessageHelper.class);
    }

    @AfterEach
    void tearDown() {
        messages.close();
    }

    private Player addPlayer(String faction, String color) {
        Player player = game.addPlayer(faction + "Id", faction + "User");
        player.setFaction(game, faction);
        player.setColor(color);
        MonumentsService.addFactionMonument(player, game);
        // setFaction does not load the faction's units, so give the player the ones these tests place.
        List.of("pds", "spacedock", "infantry", "mech", "cruiser").forEach(player::addOwnedUnitByID);
        return player;
    }

    private Tile addTile(String tileId, String position) {
        Tile tile = new Tile(tileId, position);
        game.setTile(tile);
        return tile;
    }

    private void addUnit(Tile tile, String holder, Player player, UnitType type, int count) {
        tile.addUnit(holder, Units.getUnitKey(type, player.getColorID()), count);
    }

    private void control(Player player, String planet) {
        player.addPlanet(planet);
        player.refreshPlanet(planet);
    }

    @Test
    void queensMemoryAddsAnExhaustingRetreatToItsSystemOnlyWhileReady() {
        Player kalora = addPlayer("kalora", "red");
        Tile active = addTile("19", "101");
        Tile monumentTile = addTile("20", "304");
        addUnit(active, Constants.SPACE, kalora, UnitType.Cruiser, 1);
        addUnit(monumentTile, "vefutii", kalora, UnitType.Monument, 1);
        game.setActiveSystem("101");

        List<Button> buttons = ButtonHelperModifyUnits.getRetreatSystemButtons(kalora, game, "101", false, false);
        assertThat(buttons).anySatisfy(button -> {
            assertThat(button.getCustomId()).endsWith("retreatUnitsFrom_101_304");
            assertThat(button.getLabel()).endsWith("(Exhausts Queen's Memory)");
        });

        MonumentsService.exhaustMonument(game, kalora, WftvMonumentsHandler.QUEENS_MEMORY);
        assertThat(ButtonHelperModifyUnits.getRetreatSystemButtons(kalora, game, "101", false, false))
                .noneSatisfy(button -> assertThat(button.getCustomId()).endsWith("_304"));
    }

    @Test
    void queensMemoryIsNotOfferedWhenRetreatingFromANonActiveSystem() {
        Player kalora = addPlayer("kalora", "red");
        Tile monumentTile = addTile("20", "304");
        addTile("19", "101");
        addUnit(monumentTile, "vefutii", kalora, UnitType.Monument, 1);
        game.setActiveSystem("102");

        assertThat(ButtonHelperModifyUnits.getRetreatSystemButtons(kalora, game, "101", false, false))
                .noneSatisfy(button -> assertThat(button.getCustomId()).endsWith("_304"));
    }

    @Test
    void retreatingToQueensMemoryExhaustsItAndAnyOtherRetreatReadiesIt() {
        Player kalora = addPlayer("kalora", "red");
        addTile("19", "101");
        Tile monumentTile = addTile("20", "304");
        addTile("25", "102");
        addUnit(monumentTile, "vefutii", kalora, UnitType.Monument, 1);
        game.setActiveSystem("101");

        WftvMonumentsHandler.resolveQueensMemoryOnRetreat(event, game, kalora, "101", "304");
        assertThat(MonumentsService.isMonumentExhausted(game, kalora, WftvMonumentsHandler.QUEENS_MEMORY))
                .isTrue();

        WftvMonumentsHandler.resolveQueensMemoryOnRetreat(event, game, kalora, "101", "102");
        assertThat(MonumentsService.isMonumentReady(game, kalora, WftvMonumentsHandler.QUEENS_MEMORY))
                .isTrue();
    }

    @Test
    void gnawedSchematicsOffersColoursOwnedByPlayersWithNearbyStructures() {
        Player xan = addPlayer("xan", "red");
        Player neighbour = addPlayer("sol", "blue");
        Player farAway = addPlayer("hacan", "green");
        Tile monumentTile = addTile("25", "101");
        Tile adjacent = addTile("22", "102");
        Tile distant = addTile("24", "307");
        addUnit(monumentTile, "quann", xan, UnitType.Monument, 1);
        addUnit(adjacent, "tarmann", neighbour, UnitType.Pds, 1);
        addUnit(distant, "meharxull", farAway, UnitType.Pds, 1);
        neighbour.addTech("nm");
        farAway.addTech("ps");

        assertThat(WftvMonumentsHandler.getGnawedSchematicsColours(game, xan, Mapper.getTech("hm")))
                .containsExactly(TechnologyType.BIOTIC);
        // The only warfare tech belongs to a player whose structure is not in or adjacent to the monument system.
        assertThat(WftvMonumentsHandler.getGnawedSchematicsColours(game, xan, Mapper.getTech("md")))
                .isEmpty();
        assertThat(WftvMonumentsHandler.getGnawedSchematicsColours(game, xan, Mapper.getTech("nm")))
                .isEmpty();
    }

    @Test
    void gnawedSchematicsIgnoresPlayersWithOnlyNonStructureUnitsNearby() {
        Player xan = addPlayer("xan", "red");
        Player neighbour = addPlayer("sol", "blue");
        Tile monumentTile = addTile("25", "101");
        Tile adjacent = addTile("22", "102");
        addUnit(monumentTile, "quann", xan, UnitType.Monument, 1);
        addUnit(adjacent, "tarmann", neighbour, UnitType.Infantry, 2);
        neighbour.addTech("nm");

        assertThat(WftvMonumentsHandler.getGnawedSchematicsColours(game, xan, Mapper.getTech("hm")))
                .isEmpty();
    }

    @Test
    void anachronSallyportLetsGroundForcesLeaveOnlyWhileReady() {
        Player tyris = addPlayer("tyris", "red");
        Tile monumentTile = addTile("20", "101");
        Tile otherTile = addTile("25", "102");
        addUnit(monumentTile, "vefutii", tyris, UnitType.Monument, 1);
        addUnit(monumentTile, "vefutii", tyris, UnitType.Infantry, 2);
        addUnit(otherTile, "quann", tyris, UnitType.Infantry, 1);

        assertThat(WftvMonumentsHandler.canTransportFromAnachronSallyport(game, tyris, monumentTile))
                .isTrue();
        assertThat(WftvMonumentsHandler.canTransportFromAnachronSallyport(game, tyris, otherTile))
                .isFalse();
        assertThat(WftvMonumentsHandler.getAnachronSallyportMoveFromButton(game, tyris, monumentTile)
                        .getCustomId())
                .contains("tacticalMoveFrom_101");

        MonumentsService.exhaustMonument(game, tyris, WftvMonumentsHandler.ANACHRON_SALLYPORT);
        assertThat(WftvMonumentsHandler.canTransportFromAnachronSallyport(game, tyris, monumentTile))
                .isFalse();
    }

    @Test
    void anachronSallyportNeedsGroundForcesOnTheMonumentPlanet() {
        Player tyris = addPlayer("tyris", "red");
        Tile monumentTile = addTile("20", "101");
        addUnit(monumentTile, "vefutii", tyris, UnitType.Monument, 1);
        addUnit(monumentTile, Constants.SPACE, tyris, UnitType.Infantry, 2);

        assertThat(WftvMonumentsHandler.canTransportFromAnachronSallyport(game, tyris, monumentTile))
                .isFalse();
    }

    @Test
    void vaxelDeepworksAddsOneResourcePerOtherStructure() {
        Player vyserix = addPlayer("vyserix", "red");
        Tile tile = addTile("22", "101");
        Planet tarmann = tile.getUnitHolderFromPlanet("tarmann");
        int baseResources = tarmann.getResources();
        addUnit(tile, "tarmann", vyserix, UnitType.Monument, 1);
        WftvMonumentsHandler.syncVaxelDeepworks(game);
        assertThat(tarmann.getResources()).isEqualTo(baseResources);

        addUnit(tile, "tarmann", vyserix, UnitType.Pds, 2);
        addUnit(tile, "tarmann", vyserix, UnitType.Spacedock, 1);
        addUnit(tile, "tarmann", vyserix, UnitType.Infantry, 3);
        WftvMonumentsHandler.syncVaxelDeepworks(game);
        assertThat(tarmann.getResources()).isEqualTo(baseResources + 3);
        assertThat(tarmann.getTokenList()).containsOnlyOnce("attachment_vaxel_deepworks_3.png");
    }

    @Test
    void vaxelDeepworksFollowsStructuresAddedAndRemoved() {
        Player vyserix = addPlayer("vyserix", "red");
        Tile tile = addTile("22", "101");
        Planet tarmann = tile.getUnitHolderFromPlanet("tarmann");
        control(vyserix, "tarmann");
        int baseResources = tarmann.getResources();
        addUnit(tile, "tarmann", vyserix, UnitType.Monument, 1);

        AddUnitService.addUnits(event, tile, game, vyserix.getColor(), "pds tarmann");
        assertThat(tarmann.getResources()).isEqualTo(baseResources + 1);

        AddUnitService.addUnits(event, tile, game, vyserix.getColor(), "sd tarmann");
        assertThat(tarmann.getResources()).isEqualTo(baseResources + 2);

        RemoveUnitService.removeUnits(event, tile, game, vyserix.getColor(), "pds tarmann");
        assertThat(tarmann.getResources()).isEqualTo(baseResources + 1);
        assertThat(tarmann.getTokenList())
                .contains("attachment_vaxel_deepworks_1.png")
                .doesNotContain("attachment_vaxel_deepworks_2.png");

        RemoveUnitService.removeUnits(event, tile, game, vyserix.getColor(), "monument tarmann");
        assertThat(tarmann.getResources()).isEqualTo(baseResources);
    }

    @Test
    void vaxelDeepworksCanOnlyBePlacedOnBioticCyberneticOrWarfarePlanets() {
        var monument = Mapper.getUnit(WftvMonumentsHandler.VAXEL_DEEPWORKS);

        assertThat(monument.isValid()).isTrue();
        assertThat(monument.canBePlacedOnPlanetTypes(List.of("INDUSTRIAL", "TECH_SPECIALTY", "BIOTIC")))
                .isTrue();
        assertThat(monument.canBePlacedOnPlanetTypes(List.of("HAZARDOUS", "TECH_SPECIALTY", "WARFARE")))
                .isTrue();
        assertThat(monument.canBePlacedOnPlanetTypes(List.of("HAZARDOUS", "TECH_SPECIALTY", "PROPULSION")))
                .isFalse();
        assertThat(monument.canBePlacedOnPlanetTypes(List.of("CULTURAL"))).isFalse();
    }

    @Test
    void rostrumOfDuesIsAnAfterAndExhaustsWhenItsQueueTurnResolves() {
        Player arvaxi = addPlayer("arvaxi", "red");
        Player neighbour = addPlayer("sol", "blue");
        Tile monumentTile = addTile("26", "101");
        addTile("25", "102");
        addUnit(monumentTile, "lodor", arvaxi, UnitType.Monument, 1);
        control(neighbour, "quann");

        assertThat(AgendaWhensAftersHelper.getPossibleAfterNames(arvaxi)).contains("Rostrum of Dues");
        assertThat(WftvMonumentsHandler.getRostrumOfDuesPlanets(game, arvaxi))
                .extracting(Planet::getName)
                .containsExactly("quann");

        WftvMonumentsHandler.resolveQueuedMonumentAfter(game, arvaxi, WftvMonumentsHandler.ROSTRUM_OF_DUES);

        assertThat(MonumentsService.isMonumentExhausted(game, arvaxi, WftvMonumentsHandler.ROSTRUM_OF_DUES))
                .isTrue();
        assertThat(AgendaWhensAftersHelper.getPossibleAfterNames(arvaxi)).doesNotContain("Rostrum of Dues");
    }

    @Test
    void rostrumOfDuesIsNotAnAfterWithoutOtherPlayersReadiedPlanetsNearby() {
        Player arvaxi = addPlayer("arvaxi", "red");
        Player neighbour = addPlayer("sol", "blue");
        Tile monumentTile = addTile("26", "101");
        addTile("25", "102");
        addUnit(monumentTile, "lodor", arvaxi, UnitType.Monument, 1);
        control(arvaxi, "lodor");
        control(neighbour, "quann");
        neighbour.exhaustPlanet("quann");

        assertThat(AgendaWhensAftersHelper.getPossibleAfterNames(arvaxi)).doesNotContain("Rostrum of Dues");
    }

    @Test
    void rostrumOfDuesVotesShowAsAVoteButtonUntilTheNextAgendaIsRevealed() {
        Player arvaxi = addPlayer("arvaxi", "red");
        assertThat(WftvMonumentsHandler.getRostrumOfDuesVoteButtons(game, arvaxi))
                .isEmpty();

        game.setStoredValue(WftvMonumentsHandler.ROSTRUM_VOTES + arvaxi.getFaction(), "4");
        assertThat(WftvMonumentsHandler.getRostrumOfDuesVoteButtons(game, arvaxi))
                .extracting(Button::getCustomId)
                .containsExactly("exhaustForVotes_arvaxiMonument_4");

        WftvMonumentsHandler.clearRostrumOfDuesVotes(game);
        assertThat(WftvMonumentsHandler.getRostrumOfDuesVoteButtons(game, arvaxi))
                .isEmpty();
    }
}
