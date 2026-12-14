package ti4.service.fow;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.CombatMessageHelper;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the Fog of War combat thread mirror lines moved to combat.mirror.* keys (1-5h). Each expected value is
 * the English string FOWCombatThreadMirroring built before the move, written as the old expression.
 */
class FowCombatMirrorTextTest extends BaseTi4Test {

    private static final int[] COUNTS = {0, 1, 2, 3, 12};

    private static String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, null);
    }

    @Test
    void chatLinesMatch() {
        String player = "Sol (blue)";
        // Player text is passed raw, so braces and apostrophes in it are not ICU syntax.
        String messageText = "don't {retreat} 'please'";
        assertThat(en(Msg.of("combat.mirror.said")
                        .with("player", Arg.raw(player))
                        .with("text", Arg.raw(messageText))))
                .isEqualTo(player + " said: " + messageText);
        assertThat(en(Msg.of("combat.mirror.youSaid")
                        .with("player", Arg.raw(player))
                        .with("text", Arg.raw(messageText))))
                .isEqualTo(player + "(You) said: " + messageText);
    }

    @Test
    void rollResultMatches() {
        Game game = new Game();
        game.setName("mirror");
        Player player = game.addPlayer("sol-user", "sol-user");
        player.setFaction("sol");
        player.setColor("blue");
        String subject = "Space combat (round #2)";
        for (int hits : COUNTS) {
            String old = player.getRepresentationNoPing() + " rolled for " + subject + ": "
                    + CombatMessageHelper.displayHitResults(hits).replace("\n", "");
            assertThat(FOWCombatThreadMirroring.combatRollResult(player, subject, hits, SupportedLanguage.EN))
                    .isEqualTo(old);
        }
    }
}
