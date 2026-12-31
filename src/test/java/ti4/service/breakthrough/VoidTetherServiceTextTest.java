package ti4.service.breakthrough;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the Void Tether texts, written as the old English expressions. */
class VoidTetherServiceTextTest extends BaseTi4Test {

    private static final List<String> OLD_DIRECTIONS =
            List.of("North", "Northeast", "Southeast", "South", "Southwest", "Northwest");
    private static final String P = "<@1>";
    private static final String TETHER = "_Void Tether_";
    private static final String T1 = "Jord (102)";
    private static final String T2 = "Arc Prime (103)";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    private static Msg between() {
        return Msg.of("faction.voidTether.between").with("first", T1).with("second", T2);
    }

    @Test
    void directionButtonsMatch() {
        for (int dir = 0; dir < 6; dir++) {
            String old = OLD_DIRECTIONS.get(dir);
            assertThat(en(Msg.of("faction.voidTether.remove.button")
                            .with("tile", "305")
                            .with("direction", VoidTetherService.direction(dir))))
                    .isEqualTo("Remove From " + "305" + " " + "(" + old + ")");
            assertThat(en(Msg.of("faction.voidTether.place.button")
                            .with("direction", VoidTetherService.direction(dir))
                            .with("tile", T1)))
                    .isEqualTo(old + ", Blocking " + T1);
            assertThat(en(Msg.of("faction.voidTether.access.button")
                            .with("tile", "305")
                            .with("direction", VoidTetherService.direction(dir))))
                    .isEqualTo("Access " + "305" + " (" + old + ")");
        }
    }

    @Test
    void movedAndPlacedMessagesMatch() {
        String position = "305";
        String moved = en(Msg.of("faction.voidTether.removed").with("between", between())) + "\n"
                + en(Msg.of("faction.voidTether.chooseWhere").with("position", position));
        String old = "Removed Void Tether token from between " + T1 + " and " + T2 + ".";
        old += "\nPlease use these buttons to choose where to put your new token, relative to the active system ("
                + position + ").";
        assertThat(moved).isEqualTo(old);
        assertThat(en(Msg.of("faction.voidTether.placed")
                        .with("player", P)
                        .with("tether", TETHER)
                        .with("between", between())))
                .isEqualTo(String.format("%s placed a %s token between %s.", P, TETHER, T1 + " and " + T2));
    }

    @Test
    void accessMessagesMatchForAllowAndRevoke() {
        String other = "<@2>";
        for (boolean allow : new boolean[] {true, false}) {
            String verb = allow ? "allowed" : "no longer allows";
            assertThat(en(Msg.of("faction.voidTether.holderAccess")
                            .with("player", P)
                            .with("allow", allow ? "yes" : "no")
                            .with("other", other)
                            .with("tether", TETHER)
                            .with("between", between())))
                    .isEqualTo(P + " " + verb + " " + other + " through the " + TETHER + " between " + T1 + " and " + T2
                            + ".");
            assertThat(en(Msg.of("faction.voidTether.otherAccess")
                            .with("target", other)
                            .with("player", P)
                            .with("allow", allow ? "yes" : "no")
                            .with("tether", TETHER)
                            .with("between", between())))
                    .isEqualTo(other + ", " + P + " " + verb + " you through the " + TETHER + " between " + T1 + " and "
                            + T2 + ".");
        }
        assertThat(en(Msg.of("faction.voidTether.chooseWho")
                        .with("between", between())
                        .with("tether", TETHER)))
                .isEqualTo("Choose who may treat " + T1 + " and " + T2 + " as adjacent. Allowances end when this "
                        + TETHER + " token is moved or removed.");
    }
}
