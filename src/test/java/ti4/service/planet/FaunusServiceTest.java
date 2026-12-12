package ti4.service.planet;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

class FaunusServiceTest extends BaseTi4Test {

    private Game game;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("faunus-service-test");
    }

    private Planet planetOnTile(String tileId, String position, String planetName) {
        game.setTile(new Tile(tileId, position));
        return (Planet) game.getTileByPosition(position).getUnitHolders().get(planetName);
    }

    @Test
    void anEmptyNonHomeNonLegendaryPlanetIsATarget() {
        Planet quann = planetOnTile("25", "101", "quann");

        assertThat(FaunusService.isFaunusTarget(game, quann)).isTrue();
    }

    @Test
    void controllingThePlanetDoesNotStopItBeingATarget() {
        Planet quann = planetOnTile("25", "101", "quann");
        Player owner = game.addPlayer("111", "owner");
        owner.setFaction("hacan");
        owner.setColor("yellow");
        owner.addPlanet("quann");

        assertThat(FaunusService.isFaunusTarget(game, quann)).isTrue();
    }

    @Test
    void aPlanetContainingUnitsIsNotATarget() {
        Planet quann = planetOnTile("25", "101", "quann");
        quann.addUnit(Units.getUnitKey(UnitType.Infantry, "blu"), 1);

        assertThat(FaunusService.isFaunusTarget(game, quann)).isFalse();
    }

    @Test
    void aLegendaryPlanetIsNotATarget() {
        Planet primor = planetOnTile("65", "101", "primor");

        assertThat(FaunusService.isFaunusTarget(game, primor)).isFalse();
    }

    @Test
    void aHomePlanetIsNotATarget() {
        Planet jord = planetOnTile("01", "201", "jord");
        Player sol = game.addPlayer("111", "sol");
        sol.setFaction("sol");
        sol.setColor("blue");

        assertThat(FaunusService.isFaunusTarget(game, jord)).isFalse();
    }

    @Test
    void aSpaceStationIsNotATarget() {
        Planet station = planetOnTile("111", "101", "oluzstation");

        assertThat(FaunusService.isFaunusTarget(game, station)).isFalse();
    }

    @Test
    void aPlanetWithAnAttachmentIsNotATarget() {
        Planet quann = planetOnTile("25", "101", "quann");
        quann.addToken("attachment_biotic.png");

        assertThat(FaunusService.isFaunusTarget(game, quann)).isFalse();
    }

    // Relic and Free People tokens sit on planets like attachments but are not attachments for Faunus.
    @Test
    void relicAndFreePeopleTokensDoNotStopAPlanetBeingATarget() {
        Planet quann = planetOnTile("25", "101", "quann");
        quann.addToken("token_relictoken.png");
        quann.addToken("token_freepeople.png");

        assertThat(FaunusService.isFaunusTarget(game, quann)).isTrue();
    }

    @Test
    void aRelicTokenDoesNotExcuseARealAttachment() {
        Planet quann = planetOnTile("25", "101", "quann");
        quann.addToken("token_relictoken.png");
        quann.addToken("attachment_biotic.png");

        assertThat(FaunusService.isFaunusTarget(game, quann)).isFalse();
    }
}
