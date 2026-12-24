package ti4.discord.interactions.listeners;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import ti4.game.Player;
import ti4.i18n.SupportedLanguage;

class FutureWhisperNoticeFogTest {

    // Players can type a whisper in any channel, so these notices may be read by everyone.
    @Test
    void whisperToAnotherPlayerHidesTheSendersFaction() {
        assertThat(MessageListener.scheduledWhisperNotice(playerInFog()).build(SupportedLanguage.EN))
                .contains("<color>")
                .doesNotContain("<faction>");
    }

    @Test
    void whisperToSelfHidesTheSendersFaction() {
        assertThat(MessageListener.scheduledSelfWhisperNotice(playerInFog()).build(SupportedLanguage.EN))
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
