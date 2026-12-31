package ti4.discord.interactions.commands.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import ti4.game.Player;
import ti4.i18n.SupportedLanguage;

class OfferAFKTimeOptionsFogTest {

    @Test
    void replyHidesTheFaction() {
        assertThat(OfferAFKTimeOptions.offeredNotice(playerInFog()).build(SupportedLanguage.EN))
                .contains("<color>")
                .doesNotContain("<faction>");
    }

    private static Player playerInFog() {
        Player player = mock(Player.class);
        when(player.fogSafeEmoji()).thenReturn("<color>");
        when(player.getFactionEmoji()).thenReturn("<faction>");
        return player;
    }
}
