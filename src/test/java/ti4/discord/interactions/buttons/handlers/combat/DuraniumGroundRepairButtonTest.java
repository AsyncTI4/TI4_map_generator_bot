package ti4.discord.interactions.buttons.handlers.combat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

// After a ground combat round without hits, a player with Duranium Armor is offered a repair as an assignment of 0
// hits. The same 0-hit id can also be left over on an old assignment message, where it only clears the message.
class DuraniumGroundRepairButtonTest extends BaseTi4Test {

    private static final String PLANET = "lodor";
    private static final String REPAIR_BUTTON = "autoAssignGroundHits_lodor_0";

    private Game game;
    private Player sol;
    private Tile tile;
    private UnitKey mech;
    private ButtonInteractionEvent event;
    private MockedStatic<MessageHelper> messages;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("duranium-ground-repair-test");
        sol = game.addPlayer("200000000000000001", "Sol");
        sol.setFaction("sol");
        sol.setColor("blue");
        sol.addOwnedUnitByID("mech");
        tile = new Tile("26", "304");
        game.setTile(tile);
        mech = Units.getUnitKey(UnitType.Mech, "blue");
        tile.addUnit(PLANET, mech, 2);
        event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
        messages = mockStatic(MessageHelper.class);
    }

    @AfterEach
    void tearDown() {
        messages.close();
    }

    private void press() {
        CombatButtonHandler.autoAssignGroundHits(event, sol, REPAIR_BUTTON, game);
    }

    private int damagedMechs() {
        return tile.getUnitHolders().get(PLANET).getDamagedUnitCount(mech);
    }

    @Test
    void repairsOneDamagedUnitAndClearsTheMessageOnce() {
        sol.setTechs(List.of("da"));
        tile.addUnitDamage(PLANET, mech, 2);

        press();

        assertThat(damagedMechs()).isEqualTo(1);
        assertThat(tile.getUnitHolders().get(PLANET).getUnitCount(mech)).isEqualTo(2);
        messages.verify(() -> MessageHelper.sendMessageToChannel(any(), contains("Duranium Armor")));
        verify(event.getMessage()).delete();
        verify(event.getHook(), never()).deleteOriginal();
    }

    @Test
    void withoutDuraniumArmorOnlyTheMessageIsCleared() {
        sol.setTechs(List.of());
        tile.addUnitDamage(PLANET, mech, 1);

        press();

        assertThat(damagedMechs()).isEqualTo(1);
        assertOnlyTheMessageWasCleared();
    }

    // The unit can be repaired or destroyed in another way before the button is pressed.
    @Test
    void withoutADamagedUnitOnlyTheMessageIsCleared() {
        sol.setTechs(List.of("da"));

        press();

        assertThat(damagedMechs()).isZero();
        assertOnlyTheMessageWasCleared();
    }

    private void assertOnlyTheMessageWasCleared() {
        messages.verify(() -> MessageHelper.sendMessageToChannel(any(), anyString()), never());
        verify(event.getHook()).deleteOriginal();
        verify(event.getMessage(), never()).delete();
    }
}
