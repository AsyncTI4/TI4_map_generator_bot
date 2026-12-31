package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import ti4.game.Player;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;

class ButtonHelperTextsTest {

    @Test
    void emojiArgumentHidesTheFactionInFog() {
        Player player = mock(Player.class);
        when(player.fogSafeEmoji()).thenReturn("<color>");
        when(player.getFactionEmoji()).thenReturn("<faction>");

        String text = Msg.of("faction.distantSuns.declined")
                .withPlayer(player, PlayerForm.FACTION_EMOJI)
                .build(SupportedLanguage.EN);

        assertThat(text).contains("<color>").doesNotContain("<faction>");
    }
}
