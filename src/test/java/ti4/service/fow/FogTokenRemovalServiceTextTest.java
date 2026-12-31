package ti4.service.fow;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the fog command-token removal texts, written as the old English expressions. */
class FogTokenRemovalServiceTextTest extends BaseTi4Test {

    private static final String P = "<@1>";
    private static final String CARD = "Leadership";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void offerMatches() {
        String owner = en(Msg.of("fow.fogToken.owner.sc").with("card", CARD));
        assertThat(owner).isEqualTo("the **" + CARD + "** player");
        assertThat(en(Msg.of("fow.fogToken.choose")
                        .with("player", P)
                        .with("owner", owner)
                        .with("effect", "Jae Mir Kan")))
                .isEqualTo(P + ", choose which command token of " + owner
                        + " to remove: one you can see, a random one, or **Negotiate** and type a position blind."
                        + " You may agree on it through official communication first (`/fow whisper`), but they are"
                        + " free to lie. If there is no token at the position you type, " + "Jae Mir Kan"
                        + " fizzles.");
        assertThat(en(Msg.of("common.resonanceGenerator.remove.button").with("tile", "305")))
                .isEqualTo("Remove from " + "305");
    }

    @Test
    void fizzleMatchesEveryBranch() {
        String[][] reasons = {
            {"board", "there is no command token of that player on the board"},
            {"there", "there is no command token of that player there"}
        };
        for (String[] reason : reasons) {
            for (boolean mahact : new boolean[] {true, false}) {
                for (boolean canFollow : new boolean[] {true, false}) {
                    String effect = mahact ? "Jae Mir Kan" : "Flux";
                    String old = P + ", " + effect + " fizzles: " + reason[1] + ".";
                    if (mahact) {
                        old += " The agent stays exhausted and you have **not** followed **" + CARD + "**.";
                        if (canFollow) old += " You can still follow normally by spending a strategy token.";
                    }
                    assertThat(en(Msg.of("fow.fogToken.fizzle")
                                    .with("player", P)
                                    .with("effect", effect)
                                    .with("reason", reason[0])
                                    .with("mahact", mahact ? "yes" : "no")
                                    .with("card", mahact ? CARD : "")
                                    .with("follow", canFollow ? "yes" : "no")))
                            .isEqualTo(old);
                }
            }
        }
    }

    @Test
    void resolutionMessagesMatch() {
        String where = en(Msg.of("fow.fogToken.unseenSystem"));
        assertThat(where).isEqualTo("a system you can't see");
        assertThat(en(Msg.of("fow.fogToken.removed").with("player", P).with("where", where)))
                .isEqualTo(P + ", you removed a command token from " + where + ".");
        assertThat(en(Msg.of("fow.fogToken.ownerNotice").with("player", P).with("tile", "305")))
                .isEqualTo(P + ", this is a notice that someone removed your command token from " + "305" + ".");
        assertThat(en(Msg.of("fow.fogToken.mahactFollowed").with("where", "305").with("card", CARD)))
                .isEqualTo(
                        "removed a command token from " + "305" + " with Jae Mir Kan and followed **" + CARD + "**.");
    }
}
