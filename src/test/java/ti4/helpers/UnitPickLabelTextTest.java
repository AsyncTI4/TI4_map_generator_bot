package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.service.unit.UnitMessages;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the per-unit pick buttons of ButtonHelper (1-5j): move, un-move, repair, sustain, destroy and remove.
 * Each expected value is the label the old buildUnitPickButton built, written as its old expression:
 * labelStart + " " + amt + " " + stateStr + unitName + planetName + colorName, with "(For Dummy) " in front for a
 * dummy.
 */
class UnitPickLabelTextTest extends BaseTi4Test {

    private static final String[][] ACTIONS = {
        {"tactical.unitPick.move.button", "Move"},
        {"tactical.unitPick.unmove.button", "Un-move"},
        {"combat.unitPick.repair.button", "Repair"},
        {"combat.unitPick.sustain.button", "Sustain"},
        {"combat.unitPick.destroy.button", "Destroy"},
        {"combat.unitPick.remove.button", "Remove"},
    };

    @Test
    void labelsMatchTheOldConcatenation() {
        for (String[] action : ACTIONS) {
            for (boolean dummy : new boolean[] {false, true}) {
                for (UnitState state : UnitState.values()) {
                    for (String planet : new String[] {null, "Jord"}) {
                        for (String color : new String[] {null, "red"}) {
                            for (int amt : new int[] {1, 2}) {
                                String old = (dummy ? "(For Dummy) " : "") + action[1] + " " + amt + " "
                                        + (state == UnitState.none ? "" : state.humanDescr() + " ")
                                        + "Dreadnought" + (planet == null ? "" : " from " + planet)
                                        + (color == null ? "" : " (" + color + ")");
                                assertThat(render(action[0], dummy, amt, state, planet, color))
                                        .isEqualTo(old);
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    void listButtonsMatch() {
        assertThat(en(Msg.of("combat.unitPick.removeAllShips.button"))).isEqualTo("Remove All Ships");
        assertThat(en(Msg.of("combat.unitPick.removeAllUnits.button"))).isEqualTo("Remove All Units");
        assertThat(en(Msg.of("combat.unitPick.doneRemovingOrSustaining.button")))
                .isEqualTo("Done Removing/Sustaining Units");
        assertThat(en(Msg.of("combat.unitPick.doneRepairing.button"))).isEqualTo("Done Repairing Units");
        assertThat(en(Msg.of("combat.hits.cancelTheHit.button"))).isEqualTo("Cancel The Hit");
    }

    // Mirrors the argument shape ButtonHelper.unitPickLabel builds.
    private static String render(String key, boolean dummy, int amt, UnitState state, String planet, String color) {
        return en(Msg.of(key)
                .with("dummy", dummy ? "yes" : "no")
                .with("count", String.valueOf(amt))
                .with("unit", UnitMessages.withState(state, UnitType.Dreadnought))
                .with("where", planet == null ? "space" : "planet")
                .with("planet", Arg.raw(planet == null ? "" : planet))
                .with("whose", color == null ? "own" : "ally")
                .with("color", Arg.raw(color == null ? "" : color)));
    }

    private static String en(Msg msg) {
        return Texts.getBean().build(msg, SupportedLanguage.EN);
    }
}
