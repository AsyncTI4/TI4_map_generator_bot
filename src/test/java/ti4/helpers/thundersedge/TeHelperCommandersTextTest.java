package ti4.helpers.thundersedge;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the Aello, Ahk Siever and Watchful Ojz texts, written as the old English expressions. */
class TeHelperCommandersTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void commodityPromptsMatch() {
        String note = en(Msg.of("leader.teCommanders.commoditiesNote").with("commodities", "2/4"));
        assertThat("\n" + note).isEqualTo("\n-# You have (" + "2/4" + ") commodities.");
        assertThat(en(Msg.of("leader.teCommanders.aello.used")
                        .with("owner", "<@2>")
                        .with("player", P)))
                .isEqualTo("<@2>" + " " + P + " has used Aello to get a discount on researching."
                        + " Use these buttons to gain or convert 1 commodity.");
        assertThat(en(Msg.of("leader.teCommanders.ahkSiever.resolve").with("player", P)))
                .isEqualTo(P
                        + ", resolve Ahk Siever using these buttons (this is not available until the end of combat).");
    }

    @Test
    void ojzTextsMatch() {
        assertThat(en(Msg.of("leader.teCommanders.ojz.chooseShips").with("player", P)))
                .isEqualTo(
                        P
                                + ", choose up to 2 ships to retreat as well as anything they may transport using Watchful Ojz, the Ral Nel commander.");
        assertThat(en(Msg.of("leader.teCommanders.ojz.retreatTo.button").with("tile", "305")))
                .isEqualTo("Retreat To " + "305");
        assertThat(en(Msg.of("leader.teCommanders.ojz.chooseDestination").with("player", P)))
                .isEqualTo(P + ", please choose a destination system to send your retreating units to.");
        assertThat(en(Msg.of("leader.teCommanders.ojz.retreated")
                        .with("player", P)
                        .with("tile", "305")))
                .isEqualTo(P + " retreated the following units to " + "305"
                        + " using Watchful Ojz, the Ral Nel commander:");
        assertThat(en(Msg.of("leader.teCommanders.ojz.pickDestination.button"))).isEqualTo("Pick A Destination");
        Msg space = Msg.of("faction.teAbilities.place").with("where", "space").with("planet", "");
        for (UnitType type : new UnitType[] {UnitType.Carrier, UnitType.Infantry, UnitType.Warsun}) {
            assertThat(en(Msg.of("leader.teCommanders.ojz.move.button")
                            .with("unit", TeHelperAbilities.unitName(type))
                            .with("place", space)))
                    .isEqualTo(type.humanReadableName() + " From " + "Space");
            assertThat(en(Msg.of("common.teAbilities.survival.return.button")
                            .with("unit", TeHelperAbilities.unitName(type))
                            .with("place", space)))
                    .isEqualTo("Return " + type.humanReadableName() + " to " + "Space");
        }
    }
}
