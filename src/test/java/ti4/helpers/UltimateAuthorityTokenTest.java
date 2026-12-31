package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

class UltimateAuthorityTokenTest extends BaseTi4Test {

    private static final String PLANET = "vefutii";

    private Game game;
    private Tile tile;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("ultimate-authority-test");
        tile = new Tile("20", "304");
        game.setTile(tile);
    }

    private Player addPlayer(String userId, String color) {
        Player player = game.addPlayer(userId, userId);
        player.setColor(color);
        return player;
    }

    private Player arvaxi() {
        Player player = addPlayer("arvaxiId", "red");
        player.addAbility("ultimate_authority");
        return player;
    }

    private void addUnit(Player player, UnitType type, int count) {
        tile.addUnit(PLANET, Units.getUnitKey(type, player.getColorID()), count);
    }

    private void control(Player player) {
        player.addPlanet(PLANET);
        player.refreshPlanet(PLANET);
    }

    private Planet planet() {
        return tile.getUnitHolderFromPlanet(PLANET);
    }

    private void runChecksInUpdateOrder() {
        DiscordantStarsHelper.checkOlradinMech(game);
        DiscordantStarsHelper.checkUltimateAuthority(game);
    }

    @Test
    void anotherPlayersUltimateAuthorityKeepsTheOlradinMechBonus() {
        // The reported bug: Ultimate Authority used to strip the shared token from every planet on the map.
        arvaxi();
        Player olradin = addPlayer("olradinId", "blue");
        olradin.addOwnedUnitByID("olradin_mech_positive");
        control(olradin);
        addUnit(olradin, UnitType.Mech, 1);

        runChecksInUpdateOrder();

        assertThat(planet().getTokenList())
                .contains(Constants.OLRADIN_MECH_INF_PNG)
                .doesNotContain(Constants.ULTIMATE_AUTHORITY_INF_PNG);
    }

    @Test
    void onePlayerWithBothAbilitiesGetsBothBonuses() {
        // A franken player with Ultimate Authority and Olradin mechs: 1 mech plus 2 infantry is 3 units.
        Player franken = arvaxi();
        franken.addOwnedUnitByID("olradin_mech_positive");
        control(franken);
        addUnit(franken, UnitType.Mech, 1);
        addUnit(franken, UnitType.Infantry, 2);

        runChecksInUpdateOrder();

        assertThat(planet().getTokenList())
                .contains(Constants.OLRADIN_MECH_INF_PNG, Constants.ULTIMATE_AUTHORITY_INF_PNG);
    }

    @Test
    void ultimateAuthorityTokenFollowsTheThreeUnitRule() {
        Player arvaxi = arvaxi();
        control(arvaxi);
        addUnit(arvaxi, UnitType.Infantry, 3);

        runChecksInUpdateOrder();
        assertThat(planet().getTokenList()).contains(Constants.ULTIMATE_AUTHORITY_INF_PNG);

        tile.removeUnit(PLANET, Units.getUnitKey(UnitType.Infantry, arvaxi.getColorID()), 1);
        runChecksInUpdateOrder();
        assertThat(planet().getTokenList()).doesNotContain(Constants.ULTIMATE_AUTHORITY_INF_PNG);
    }

    @Test
    void runningGamesSwapTheOldSharedTokenForTheNewOne() {
        // Games from before the fix have the Olradin token on Arvaxi planets; leaving it would give +2.
        Player arvaxi = arvaxi();
        control(arvaxi);
        addUnit(arvaxi, UnitType.Infantry, 3);
        planet().addToken(Constants.OLRADIN_MECH_INF_PNG);

        runChecksInUpdateOrder();

        assertThat(planet().getTokenList())
                .contains(Constants.ULTIMATE_AUTHORITY_INF_PNG)
                .doesNotContain(Constants.OLRADIN_MECH_INF_PNG);
    }
}
