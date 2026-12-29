package ti4.discord.interactions.buttons.handlers.unit.monuments;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static ti4.testUtils.SentMessages.everythingOn;

import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.AfterEach;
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
import ti4.testUtils.SentMessages;

class FogMonumentTargetsTest extends BaseTi4Test {

    private final ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
    private Game game;
    private Player actor;
    private Player hacan;
    private Tile monumentTile;
    private Tile adjacent;
    private SentMessages sent;

    @BeforeEach
    void setUp() {
        when(event.getComponentId()).thenReturn("test");
        game = new Game();
        game.newGameSetup();
        game.setName("fog-monument-targets-test");
        game.setMonumentsMode(true);
        actor = addPlayer("l1z1x", "red");
        hacan = addPlayer("hacan", "blue");
        monumentTile = addTile("25", "101");
        adjacent = addTile("22", "102");
        sent = new SentMessages();
    }

    @AfterEach
    void tearDown() {
        sent.close();
    }

    private Player addPlayer(String faction, String color) {
        Player player = game.addPlayer(faction + "Id", faction + "User");
        player.setFaction(game, faction);
        player.setColor(color);
        player.addOwnedUnitByID("mech");
        return player;
    }

    private Tile addTile(String tileId, String position) {
        Tile tile = new Tile(tileId, position);
        game.setTile(tile);
        return tile;
    }

    private void placeMonument(String monumentId) {
        actor.addOwnedUnitByID(monumentId);
        monumentTile.addUnit("quann", Units.getUnitKey(UnitType.Monument, actor.getColorID()), 1);
    }

    private Button l1TargetButton() {
        placeMonument("l1z1x_monument");
        adjacent.addCC(Mapper.getCCID(hacan.getColor()));
        MonumentsButtonHandler.selectL1MonumentTarget(event, game, actor, "l1MonumentTarget_102");
        return sent.buttonWithIdContaining("blue");
    }

    @Test
    void commandTokenTargetsShowTheColorInFog() {
        game.setFowMode(true);

        Button button = l1TargetButton();

        assertThat(button.getLabel()).isEqualTo("Blue");
        assertThat(everythingOn(button)).doesNotContainIgnoringCase("hacan");
    }

    @Test
    void commandTokenTargetsShowTheFactionOutsideFog() {
        Button button = l1TargetButton();

        assertThat(button.getLabel()).isEqualTo(hacan.getFactionModel().getShortName());
        assertThat(button.getEmoji().getFormatted()).isEqualTo(hacan.getFactionEmoji());
    }

    @Test
    void mechTargetsShowTheColorInFog() {
        game.setFowMode(true);
        placeMonument("orangetf_monument");
        adjacent.addUnit(Constants.SPACE, Units.getUnitKey(UnitType.Mech, hacan.getColorID()), 1);

        TwilightsFallMonumentsButtonHandler.useOrangeTfMonument(event, game, actor);

        Button button = sent.buttonWithIdContaining("selectOrangeTfMonumentTarget_blue");
        assertThat(button.getLabel()).isEqualTo("Choose Blue");
        assertThat(everythingOn(button)).doesNotContainIgnoringCase("hacan");
    }
}
