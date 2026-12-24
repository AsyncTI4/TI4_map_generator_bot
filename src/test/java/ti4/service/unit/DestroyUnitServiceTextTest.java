package ti4.service.unit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.helpers.StringHelper;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracle for the Self-Assembly Routines text, written as the old English expression. */
class DestroyUnitServiceTextTest extends BaseTi4Test {

    @Test
    void selfAssemblyMatchesForOneAndMany() {
        String p = "<@1>";
        int tg = 4;
        for (int min : new int[] {1, 2}) {
            String old = p
                    + " you gained " + StringHelper.pluralize(min, "trade good") + " (" + tg
                    + "->" + (tg + min)
                    + ") from _Self-Assembly Routines_ because of " + min + " of your mechs dying."
                    + " This is a mandatory gain" + (min > 1 ? ", and happens 1 trade good at a time" : "")
                    + ".";
            assertThat(Msg.of("common.destroyUnit.selfAssembly")
                            .with("player", p)
                            .with("count", min)
                            .with("old", tg)
                            .with("new", tg + min)
                            .build(SupportedLanguage.EN))
                    .isEqualTo(old);
        }
    }
}
