package ti4.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

class UnitModelTest extends BaseTi4Test {
    @Test
    void testUnitModels() {
        System.out.println("Validating `" + Mapper.getUnits().size() + "` Unit Models");
        for (UnitModel unitModel : Mapper.getUnits().values()) {
            assertTrue(
                    validateFaction(unitModel),
                    unitModel.getAlias() + ": invalid Faction: "
                            + unitModel.getFaction().orElse(null));
            assertTrue(
                    validateBaseType(unitModel),
                    unitModel.getAlias() + ": invalid BaseType: " + unitModel.getBaseType());
            assertTrue(
                    validateRequiredTechId(unitModel),
                    unitModel.getAlias() + ": invalid RequiredTechId: "
                            + unitModel.getRequiredTechId().orElse(null));
            assertTrue(
                    validateUpgradesToUnitId(unitModel),
                    unitModel.getAlias() + ": invalid UpgradesToUnitId: "
                            + unitModel.getUpgradesToUnitId().orElse(null));
            assertTrue(
                    validateUpgradesFromUnitId(unitModel),
                    unitModel.getAlias() + ": invalid UpgradesFromUnitId: "
                            + unitModel.getUpgradesFromUnitId().orElse(null));
            assertTrue(
                    validateHomebrewReplacesID(unitModel),
                    unitModel.getAlias() + ": invalid HomebrewReplacesID: "
                            + unitModel.getHomebrewReplacesID().orElse(null));
            assertTrue(
                    validateAsyncID(unitModel), unitModel.getAlias() + ": invalid asyncID: " + unitModel.getAsyncId());
        }
    }

    // Direct Hit (and Spark, its Twilight's Fall counterpart) only offers ships flagged canBeDirectHit, so a ship that
    // can sustain damage needs the flag unless its card grants immunity.
    @Test
    void sustainingShipsCanBeDirectHitUnlessTheirCardSaysOtherwise() {
        List<String> unflaggedShips = Mapper.getUnits().values().stream()
                .filter(unit -> unit.getIsShip() && unit.getSustainDamage() && !unit.getCanBeDirectHit())
                .filter(unit -> !mentionsDirectHitOrSpark(unit))
                .map(UnitModel::getId)
                .sorted()
                .toList();

        assertEquals(List.of(), unflaggedShips);
    }

    private static boolean mentionsDirectHitOrSpark(UnitModel unit) {
        String ability = unit.getAbility().orElse("").toLowerCase(Locale.ROOT);
        return ability.contains("direct hit") || ability.contains("spark");
    }

    @Test
    void getAfbValuesApplyShrapnelTurretsWithoutRecursing() {
        Game game = new Game();
        Player player = new Player("user", "user", game);
        player.setFaction("testFaction");
        game.setStoredValue("ShrapnelTurretsFaction", "testFaction");

        UnitModel unitModel = new UnitModel();
        unitModel.setCapacityValue(1);
        unitModel.setAfbDieCount(0);
        unitModel.setAfbHitsOn(0);

        assertEquals(2, unitModel.getAfbDieCount(player));
        assertEquals(8, unitModel.getAfbHitsOn(player));
    }

    private static boolean validateFaction(UnitModel unitModel) {
        if (unitModel.getFaction().isEmpty()) return true;
        if (Mapper.isValidFaction(unitModel.getFaction().get())
                || "keleres".equals(unitModel.getFaction().get())) return true;
        System.out.println("[TEST FAILURE] Unit **" + unitModel.getId()
                + "** failed validation due to invalid Faction ID: `"
                + unitModel.getFaction().get() + "`");
        return false;
    }

    private static boolean validateBaseType(UnitModel unitModel) {
        if (Mapper.isValidUnit(unitModel.getBaseType())) return true;
        System.out.println("[TEST FAILURE] Unit **" + unitModel.getId()
                + "** failed validation due to invalid BaseType: `" + unitModel.getBaseType() + "`");
        return false;
    }

    private static boolean validateUpgradesFromUnitId(UnitModel unitModel) {
        if (unitModel.getUpgradesFromUnitId().isEmpty()) return true;
        if (Mapper.isValidUnit(unitModel.getUpgradesFromUnitId().get())) return true;
        System.out.println("[TEST FAILURE] Unit **" + unitModel.getId()
                + "** failed validation due to invalid UpgradesFromUnitId ID: `"
                + unitModel.getUpgradesFromUnitId().get() + "`");
        return false;
    }

    private static boolean validateUpgradesToUnitId(UnitModel unitModel) {
        if (unitModel.getUpgradesToUnitId().isEmpty()) return true;
        // A unit that upgrades to itself made Open Source Robotics loop forever and lock the game.
        if (Mapper.isValidUnit(unitModel.getUpgradesToUnitId().get())
                && !unitModel.getId().equals(unitModel.getUpgradesToUnitId().get())) return true;
        System.out.println("[TEST FAILURE] Unit **" + unitModel.getId()
                + "** failed validation due to invalid UpgradesToUnitId ID: `"
                + unitModel.getUpgradesToUnitId().get() + "`");
        return false;
    }

    private static boolean validateRequiredTechId(UnitModel unitModel) {
        if (unitModel.getRequiredTechId().isEmpty()) return true;
        if (Mapper.isValidTech(unitModel.getRequiredTechId().get())) return true;
        System.out.println("[TEST FAILURE] Unit **" + unitModel.getId()
                + "** failed validation due to invalid RequiredTechId ID: `"
                + unitModel.getRequiredTechId().get() + "`");
        return false;
    }

    private static boolean validateHomebrewReplacesID(UnitModel unitModel) {
        if (unitModel.getHomebrewReplacesID().isEmpty()) return true;
        if (Mapper.isValidUnit(unitModel.getHomebrewReplacesID().get())) return true;
        System.out.println("[TEST FAILURE] Unit **" + unitModel.getId()
                + "** failed validation due to invalid HomebrewReplacesID: `"
                + unitModel.getHomebrewReplacesID().get() + "`");
        return false;
    }

    private static boolean validateAsyncID(UnitModel unitModel) {
        if (Stream.of(UnitType.values()).anyMatch(type -> type.value.equalsIgnoreCase(unitModel.getAsyncId())))
            return true;
        System.out.println("[TEST FAILURE] Unit **" + unitModel.getId()
                + "** failed validation due to invalid AsyncID: `" + unitModel.getAsyncId() + "`");
        return false;
    }
}
