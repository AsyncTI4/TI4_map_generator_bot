package ti4.service.leader;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.service.unit.GalvanizeService;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the hero purge and galvanize texts, written as the old English expressions. */
class PurgeHeroGalvanizeTextTest extends BaseTi4Test {

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void purgeTextsMatch() {
        String p = "<@1>";
        String hero = "Dannel of the Tenth, the Yin";
        assertThat(en(Msg.of("common.purgeHero.playing").with("player", p).with("hero", hero)))
                .isEqualTo(p + " is playing " + hero + ".");
        assertThat(en(Msg.of("common.purgeHero.purged").with("hero", hero))).isEqualTo(hero + " has been purged.");
        assertThat(en(Msg.of("common.purgeHero.failed").with("hero", hero)))
                .isEqualTo(hero + " was not purged - something went wrong.");
    }

    @Test
    void toggleButtonsMatch() {
        for (boolean add : new boolean[] {true, false}) {
            for (boolean space : new boolean[] {true, false}) {
                UnitKey unit = Units.getUnitKey(UnitType.Infantry, "red");
                String place = space ? "305" : "Jord";
                String uhRepresentation = space ? " In Space " + "305" : " On " + "Jord";
                assertThat(en(GalvanizeService.toggleLabel(add, unit, space, place)))
                        .isEqualTo((add ? "Galvanize 1 " : "Ungalvanize 1 ") + unit.unitName() + uhRepresentation);
            }
        }
    }

    @Test
    void galvanizeMatchesBothWaysAndPlaces() {
        String p = "<@1>";
        for (boolean add : new boolean[] {true, false}) {
            for (boolean planet : new boolean[] {true, false}) {
                for (UnitType type : new UnitType[] {UnitType.Infantry, UnitType.Dreadnought}) {
                    String holder = planet ? "Jord" : "Space";
                    String old = p + (add ? " galvanized " : " removed galvanize from ") + type.humanReadableName()
                            + (planet ? " on " : " in ") + holder + " in tile " + "305";
                    assertThat(en(Msg.of("common.galvanize.toggled")
                                    .with("player", p)
                                    .with("add", add ? "yes" : "no")
                                    .with(
                                            "unit",
                                            Msg.of("common.unitType.name")
                                                    .with("unit", type.plainName())
                                                    .with("name", type.humanReadableName()))
                                    .with("where", planet ? "planet" : "space")
                                    .with("holder", holder)
                                    .with("tile", "305")))
                            .isEqualTo(old);
                }
            }
        }
    }
}
