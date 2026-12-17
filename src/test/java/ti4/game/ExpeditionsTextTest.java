package ti4.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the expedition texts, written as the old English expressions. */
class ExpeditionsTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void completedMatchesEveryExpedition() {
        String whichExp = "### " + P + " completed the **%s** expedition!";
        Map<String, String> old = Map.of(
                "techSkip", "technology specialty",
                "tradeGoods", "3 trade goods",
                "fiveRes", "5 resources",
                "fiveInf", "5 influence",
                "secret", "secret objective",
                "actionCards", "2 action cards");
        old.forEach((type, name) -> assertThat(en(
                        Msg.of("common.expeditions.completed").with("player", P).with("expedition", type)))
                .isEqualTo(String.format(whichExp, name)));
    }

    @Test
    void lastExpeditionMatchesWithAndWithoutFog() {
        for (boolean fow : new boolean[] {true, false}) {
            String message = !fow ? "# ATTENTION " + "@game" + "\n" : "";
            message += P
                    + " has completed the last expedition! They can now place the Thunder's Edge planet on the board:";
            message +=
                    "\n-# Thunder's Edge must be placed on a tile that does not have any planets or printed wormholes, and cannot be placed in a supernova or The Fracture.";
            assertThat(en(Msg.of("common.expeditions.last")
                            .with("fog", fow ? "yes" : "no")
                            .with("ping", "@game")
                            .with("player", P)))
                    .isEqualTo(message);
        }
        assertThat(en(Msg.of("common.expeditions.placeEdge.button"))).isEqualTo("Place Thunder's Edge");
    }

    @Test
    void costMessagesMatch() {
        assertThat(en(Msg.of("common.expeditions.goodsDeducted")
                        .with("player", P)
                        .with("old", 5)
                        .with("new", 2)))
                .isEqualTo(P + " Automatically deducted 3 trade goods (" + 5 + "->" + 2 + ")");
        assertThat(en(Msg.of("common.expeditions.secret.none")))
                .isEqualTo(
                        "-# you may not have an unscored secret to discard... use `/game undo` if this was a mistake");
        assertThat(en(Msg.of("common.expeditions.actionCards.none")))
                .isEqualTo("-# you may not have enough action cards... use `/game undo` if this was a mistake.");
    }
}
