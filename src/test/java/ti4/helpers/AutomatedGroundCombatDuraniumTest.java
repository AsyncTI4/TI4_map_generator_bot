package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.image.tile.SystemContextImage;
import ti4.message.MessageHelper;
import ti4.service.combat.CombatRollService;
import ti4.service.combat.CombatRollType;
import ti4.service.combat.StartCombatService;
import ti4.testUtils.BaseTi4Test;

// Duranium Armor repairs once per combat round, after the normal hit assignment. The hit a Sardakk mech produces by
// sustaining is assigned separately and must not allow another repair.
class AutomatedGroundCombatDuraniumTest extends BaseTi4Test {

    private static final String PLANET = "lodor";

    private Game game;
    private Player sol;
    private Player sardakk;
    private Tile tile;
    private UnitKey solMech;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("automated-ground-combat-duranium-test");
        sol = addPlayer("200000000000000001", "sol", "blue", "mech");
        sol.setTechs(List.of("da"));
        sardakk = addPlayer("200000000000000002", "sardakk", "red", "sardakk_mech");
        tile = new Tile("26", "304");
        game.setTile(tile);
        solMech = Units.getUnitKey(UnitType.Mech, "blue");
        tile.addUnit(PLANET, solMech, 3);
        tile.addUnitDamage(PLANET, solMech, 2);
        tile.addUnit(PLANET, Units.getUnitKey(UnitType.Mech, "red"), 1);
    }

    private Player addPlayer(String id, String faction, String color, String mechId) {
        Player player = game.addPlayer(id, faction);
        player.setFaction(faction);
        player.setColor(color);
        player.addOwnedUnitByID(mechId);
        return player;
    }

    // Two hits make the lone Sardakk mech sustain and then die, so the combat lasts exactly one round.
    private void automateOneRound(Player p1, Player p2) {
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
        try (MockedStatic<CombatRollService> rolls = mockStatic(CombatRollService.class);
                MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class);
                MockedStatic<SystemContextImage> images = mockStatic(SystemContextImage.class);
                MockedStatic<StartCombatService> combats = mockStatic(StartCombatService.class)) {
            rolls.when(() -> CombatRollService.secondHalfOfCombatRoll(
                            eq(sol), any(), any(), any(), any(), eq(CombatRollType.combatround), eq(true)))
                    .thenReturn(2);
            ButtonHelperModifyUnits.automateGroundCombat(p1, p2, PLANET, game, event);
        }
    }

    private void assertOneRepairThenOneSustain() {
        assertThat(tile.getUnitHolders().get(PLANET).getUnitCount(solMech)).isEqualTo(3);
        assertThat(tile.getUnitHolders().get(PLANET).getDamagedUnitCount(solMech))
                .isEqualTo(2);
    }

    @Test
    void hitFromASardakkMechDoesNotAllowASecondRepair() {
        automateOneRound(sol, sardakk);

        assertOneRepairThenOneSustain();
    }

    @Test
    void hitFromASardakkMechDoesNotAllowASecondRepairForTheSecondPlayer() {
        automateOneRound(sardakk, sol);

        assertOneRepairThenOneSustain();
    }
}
