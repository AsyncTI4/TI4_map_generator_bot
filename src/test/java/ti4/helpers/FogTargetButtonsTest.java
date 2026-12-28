package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static ti4.testUtils.SentMessages.everythingOn;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.service.breakthrough.ValefarZService;
import ti4.testUtils.BaseTi4Test;
import ti4.testUtils.SentMessages;

/** Buttons and texts about another player must name them by color, not by faction, in Fog of War. */
class FogTargetButtonsTest extends BaseTi4Test {

    private final ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
    private Game game;
    private Player actor;
    private Player hacan;
    private Tile tile;
    private Tile adjacent;
    private SentMessages sent;

    @BeforeEach
    void setUp() {
        when(event.getComponentId()).thenReturn("test");
        game = new Game();
        game.newGameSetup();
        game.setName("fog-target-buttons-test");
        game.setFowMode(true);
        actor = addPlayer("nekro", "red");
        hacan = addPlayer("hacan", "blue");
        tile = addTile("25", "101");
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
        List.of("dreadnought", "flagship").forEach(player::addOwnedUnitByID);
        return player;
    }

    private Tile addTile(String tileId, String position) {
        Tile added = new Tile(tileId, position);
        game.setTile(added);
        return added;
    }

    @Test
    void empyreanFlagshipRepairNamesTheOwnerByColorAndStillFindsThem() {
        var dreadnought = Units.getUnitKey(UnitType.Dreadnought, hacan.getColorID());
        tile.addUnit(Constants.SPACE, dreadnought, 1);
        tile.getSpaceUnitHolder().addDamagedUnit(dreadnought, 1);

        ButtonHelperFactionSpecific.empyreanFlagshipAbilityStep1(
                game, actor, event, "empyreanFlagshipAbilityStep1_101");
        Button button = sent.buttonWithIdContaining("empyreanFlagshipAbilityStep2_101_blue_");
        assertThat(everythingOn(button)).doesNotContainIgnoringCase("hacan");

        ButtonHelperFactionSpecific.empyreanFlagshipAbilityStep2(game, actor, event, button.getCustomId());
        assertThat(tile.getSpaceUnitHolder().getDamagedUnitCount(UnitType.Dreadnought, hacan.getColorID()))
                .isZero();
    }

    @Test
    void peaceAccordsPlanetsShowTheOwnersColor() {
        actor.addPlanet("quann");
        hacan.addPlanet("tarmann");

        List<Button> buttons = ButtonHelperAbilities.getXxchaPeaceAccordsButtons(game, actor, event, "");

        assertThat(buttons).anySatisfy(button -> {
            assertThat(button.getCustomId()).isEqualTo("peaceAccords_tarmann");
            assertThat(button.getEmoji().getFormatted()).isEqualTo(hacan.fogSafeEmoji());
        });
        assertThat(buttons)
                .allSatisfy(button -> assertThat(everythingOn(button)).doesNotContainIgnoringCase("hacan"));
    }

    @Test
    void valefarZButtonUsesTheColorButStoresTheFaction() {
        actor.addBreakthrough("nekrobt");
        actor.setBreakthroughUnlocked("nekrobt", true);

        ButtonHelperFactionSpecific.nekroStealTech(game, actor, event, "nekroStealTech_blue");
        Button button = sent.buttonWithIdContaining("valefarZ_");
        assertThat(button.getCustomId()).endsWith("valefarZ_blue");
        assertThat(everythingOn(button)).doesNotContainIgnoringCase("hacan");

        ValefarZService.resolveValefarZ(event, game, actor, "valefarZ_blue");
        assertThat(game.getStoredValue("valefarZ")).isEqualTo("hacan|");
        assertThat(sent.texts()).anyMatch(text -> text.startsWith("Placed a Valefar Z token on the blue flagship"));
    }

    @Test
    void targetNamesAreColorsOnlyInFog() {
        assertThat(FoWHelper.fogSafeTargetName(hacan)).isEqualTo("Blue");

        game.setFowMode(false);
        assertThat(FoWHelper.fogSafeTargetName(hacan))
                .isEqualTo(hacan.getFactionModel().getShortName());
    }
}
