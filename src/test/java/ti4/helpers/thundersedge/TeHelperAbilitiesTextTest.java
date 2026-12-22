package ti4.helpers.thundersedge;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the Thunder's Edge ability texts, written as the old English expressions. */
class TeHelperAbilitiesTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void unitNamesMatchHumanReadableNamesForEveryType() {
        for (UnitType type : UnitType.values()) {
            assertThat(en(TeHelperAbilities.unitName(type))).isEqualTo(type.humanReadableName());
        }
    }

    @Test
    void landingAndSurvivalLabelsMatch() {
        String planet = "Jord";
        for (boolean damaged : new boolean[] {true, false}) {
            assertThat(en(Msg.of("faction.teAbilities.miniLanding.button")
                            .with("count", 2)
                            .with("damaged", damaged ? "yes" : "no")
                            .with("unit", TeHelperAbilities.unitName(UnitType.Spacedock))
                            .with("planet", planet)))
                    .isEqualTo("Land " + 2 + (damaged ? " Damaged Space Dock On " : " Space Dock On ") + planet);
        }
        Msg space = Msg.of("faction.teAbilities.place").with("where", "space").with("planet", "");
        assertThat(en(Msg.of("faction.teAbilities.survival.move.button")
                        .with("unit", TeHelperAbilities.unitName(UnitType.Mech))
                        .with("place", space)))
                .isEqualTo("Mech" + " from " + "Space");
        assertThat(en(Msg.of("common.teAbilities.survival.return.button")
                        .with("unit", TeHelperAbilities.unitName(UnitType.Infantry))
                        .with(
                                "place",
                                Msg.of("faction.teAbilities.place")
                                        .with("where", "planet")
                                        .with("planet", planet))))
                .isEqualTo("Return " + "Infantry" + " to " + planet);
        assertThat("\n"
                        + en(Msg.of("faction.teAbilities.survival.unitLine")
                                .with("unit", TeHelperAbilities.unitName(UnitType.Pds))
                                .with("where", "planet")
                                .with("planet", planet)))
                .isEqualTo("\n> - " + "PDS" + " from " + planet);
        assertThat("\n" + en(Msg.of("faction.teAbilities.survival.movingFrom").with("tile", "Jord (102)")))
                .isEqualTo("\n> Moving units from " + "Jord (102)" + ":");
    }

    @Test
    void liberateMatches() {
        assertThat(en(Msg.of("faction.teAbilities.liberate")
                        .with("player", P)
                        .with("effect", "ready")
                        .with("planet", "Jord")))
                .isEqualTo(P + " used **Liberate** to " + "ready " + "Jord" + ".");
        assertThat(en(Msg.of("faction.teAbilities.liberate")
                        .with("player", P)
                        .with("effect", "infantry")
                        .with("planet", "Jord")))
                .isEqualTo(P + " used **Liberate** to " + "add 1 infantry to " + "Jord" + ".");
    }
}
