package ti4.service.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/**
 * Byte-identity oracles for the tactical action texts. Each assertion copies the string-building expression the code
 * used before it moved to tactical.* keys, and compares it with the English rendering.
 */
class TacticalMessagesTest extends BaseTi4Test {

    private static final List<String> ALLIES = Arrays.asList(null, "red");
    private static final List<String> STATES = List.of("", " Damaged", " <:sustained:1>");

    private Game game;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("tactical");
    }

    private String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void fixedTextsMatch() {
        Map<String, String> texts = Map.ofEntries(
                Map.entry(
                        "tactical.move.nexusFlipFailed",
                        "Failed to flip the Wormhole Nexus. If this keeps happening, report it in `#bot-bugs-and-feature-requests`."),
                Map.entry("tactical.move.lostToTheVoid", "All units were lost to The Void."),
                Map.entry(
                        "tactical.move.noActiveAction",
                        "There is no active tactical action, so these buttons are no longer usable."),
                Map.entry("tactical.move.errorRefreshed", "Encountered error, refreshed buttons."),
                Map.entry("tactical.move.resetDone", "## All unit movement has been reset."),
                Map.entry("tactical.move.chooseSystem", "Please choose a system to move from, or finalize movement."),
                Map.entry("tactical.move.doneMoving.button", "Done moving"),
                Map.entry("tactical.move.differentSystem.button", "Activate a different system"),
                Map.entry("common.resetAllUnitMovement.button", "Reset all unit movement"),
                Map.entry("tactical.move.openMap.button", "Move on Map (Desktop Only, BETA)"),
                Map.entry("tactical.move.conclude.button", "Conclude Tactical Action"),
                Map.entry("tactical.move.gravityRift.button", "Units Travelled Through Gravity Rift"),
                Map.entry(
                        "tactical.activate.chooseRing",
                        "Choosing a different system to activate. Please choose the ring of the map that the system you wish to activate is located in."),
                Map.entry(
                        "tactical.activate.ringReminder",
                        "Reminder that a normal 6 player map is 3 rings, with ring 1 being adjacent to Mecatol Rex. The Wormhole Nexus is in the corner."),
                Map.entry("tactical.landing.doneLanding.button", "Done Landing Troops"),
                Map.entry(
                        "tactical.landing.failedUnknown",
                        "Landing failed for an unknown reason. Regenerated buttons, please ping bothelper if the problem persists."),
                Map.entry(
                        "tactical.landing.landFailed",
                        "Failed to land units. The buttons have been regenerated.\nIf this keeps happening, report it in `#bot-bugs-and-feature-requests`."),
                Map.entry(
                        "tactical.landing.unlandFailed",
                        "Failed to un-land units. The buttons have been regenerated.\nIf this keeps happening, report it in `#bot-bugs-and-feature-requests`."),
                Map.entry("tactical.summary.noLegalPath", "(NO LEGAL PATH FOUND)"),
                Map.entry("tactical.summary.nothing", "> Nothing"),
                Map.entry(
                        "tactical.summary.imperator",
                        " (has _Imperator_ for +1 movement for one ship when moving into a legendary planet's system)"),
                Map.entry("tactical.ability.aetherstream.button", "Declare Aetherstream"),
                Map.entry("tactical.ability.dominusOrb.button", "Purge Dominus Orb"),
                Map.entry("common.creussMech.button", "Use Creuss Mech"),
                Map.entry("tactical.ability.moveAvernus.button", "Move Avernus Into This System"),
                Map.entry("tactical.ability.moveCharon.button", "Move Charon Into This System"),
                Map.entry("tactical.ability.muaatHero.button", "Nova Seed This Tile"),
                Map.entry("tactical.ability.sardakkHero.button", "Use Sardakk Hero"),
                Map.entry("combat.buttons.bombardment.button", "Roll Bombardment"),
                Map.entry("common.done.button", "Done"));
        texts.forEach((key, old) -> assertThat(en(Msg.of(key))).as(key).isEqualTo(old));
    }

    @Test
    void movementTextsMatch() {
        String emoji = "<:sol:1>";
        assertThat(en(TacticalMessages.reversedAll(emoji)))
                .isEqualTo(emoji + " put all units back where they started.");
        assertThat(en(TacticalMessages.reverseIncomplete(emoji)))
                .isEqualTo(
                        emoji + " some units could not be put back... You can put them back manually after movement.");
        assertThat(en(TacticalMessages.movementFinished(true))).isEqualTo("Moved all units to the space area.");
        assertThat(en(TacticalMessages.movementFinished(false)))
                .isEqualTo(
                        "Nothing moved. Use buttons to decide if you wish to build (if you can), or finish the activation.");
        for (int productionVal : List.of(0, 1, 12)) {
            assertThat(en(TacticalMessages.buildButton(productionVal)))
                    .isEqualTo("Build in This System (" + productionVal + " PRODUCTION value)");
        }
        String planetRep = "Jord (Sol)";
        assertThat(en(TacticalMessages.deployMechButton(planetRep))).isEqualTo("Deploy Mech On " + planetRep);
    }

    @Test
    void landingTextsMatch() {
        String planetRep = "Mecatol Rex";
        UnitType unit = UnitType.Infantry;
        for (int count : List.of(1, 3)) {
            for (String ally : ALLIES) {
                String owner = ownerText(ally);
                for (UnitState state : UnitState.values()) {
                    String units = (state == UnitState.none ? "" : state.humanDescr() + " ") + "Infantry";
                    assertThat(en(TacticalMessages.landButton(count, ally, state, unit, planetRep)))
                            .isEqualTo("Land " + count + owner + " " + units + " on " + planetRep);
                    assertThat(en(TacticalMessages.unlandButton(count, ally, state, unit, planetRep)))
                            .isEqualTo("Un-land " + count + owner + " " + units + " from " + planetRep);
                }
                String emoji = "<:sol:1>";
                assertThat(en(TacticalMessages.landed(emoji, count, ally, unit, planetRep)))
                        .isEqualTo(emoji + " landed " + count + owner + " Infantry on " + planetRep + ".");
                assertThat(en(TacticalMessages.undidLanding(emoji, count, ally, unit, planetRep)))
                        .isEqualTo(emoji + " undid landing of " + count + owner + " Infantry on " + planetRep + ".");
            }
        }
    }

    private static String ownerText(String ally) {
        return ally == null ? "" : " " + ally;
    }

    @Test
    void summaryTextsMatch() {
        String system = "Jord/Sol (001)";
        assertThat(en(TacticalMessages.summaryHeader(system)))
                .isEqualTo("## Tactical Action in system " + system + ":");
        assertThat(en(TacticalMessages.fromSystem(system, false))).isEqualTo("From system " + system);
        assertThat(en(TacticalMessages.fromSystem(system, true))).isEqualTo("-# From system " + system);
        for (int distance : List.of(0, 1, 2, 5)) {
            assertThat(en(TacticalMessages.distance(distance, false)))
                    .isEqualTo(" (" + distance + " tile" + (distance == 1 ? "" : "s") + " away)");
            assertThat(en(TacticalMessages.distance(distance, true))).isEqualTo(" (" + distance + " away)");
        }
        String linePrefix = "> ";
        for (String ally : ALLIES) {
            for (String state : STATES) {
                assertThat(en(TacticalMessages.moved(2, ally, state, "<:dd:1>", null)))
                        .isEqualTo(linePrefix + " moved " + 2 + ownerText(ally) + state + " " + "<:dd:1>");
            }
        }
        assertThat(en(TacticalMessages.moved(2, null, "", "<:dd:1>", "Jord")))
                .isEqualTo(linePrefix + " moved 2 <:dd:1>" + " from the planet " + "Jord");
        assertThat(en(TacticalMessages.fromElsewhere("<:dd:1>, <:fs:1>")))
                .isEqualTo("-# Units from elsewhere: " + "<:dd:1>, <:fs:1>");
        assertThat(en(TacticalMessages.gravityRifts(2)))
                .isEqualTo(" (gravity rifts along a path could add +" + 2 + " movement if used)");
    }

    @Test
    void movementWarningIncludesTheBonusAndClosesTheParenthesis() {
        Map<String, String> suffixByBonus = Map.of(
                "possibleGravityDriveOrTempesta", ", may have used _Gravity Drive_ or _Tempesta_",
                "possibleGravityDrive", ", may have used _Gravity Drive_",
                "usedGravityDrive", ", used _Gravity Drive_",
                "possibleTempesta", ", may have used _Tempesta_",
                "missingGravityDrive", ", __does not have _Gravity Drive___",
                "none", "");
        suffixByBonus.forEach((bonus, suffix) -> assertThat(en(TacticalMessages.exceedsMove(3, 2, bonus)))
                .as(bonus)
                .isEqualTo(" (distance exceeds move value (3 > 2)" + suffix + ")"));
    }
}
