package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ti4.game.Game;
import ti4.game.GameStats;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class ActionCardHelperTest {

    @Test
    void invalidDiscardReportsTheEnteredCardId() {
        var game = new Game();
        var player = new Player("player1", "", game);
        var event = mock(GenericInteractionCreateEvent.class);
        var channel = mock(MessageChannel.class);
        when(event.getMessageChannel()).thenReturn(channel);

        var message = ArgumentCaptor.forClass(Msg.class);
        try (var messages = mockStatic(MessageHelper.class)) {
            ActionCardHelper.discardAC(event, game, player, 1234);
            messages.verify(() -> MessageHelper.sendMessageToChannel(
                    eq(channel), message.capture(), eq(SupportedLanguage.EN), eq(game)));
        }
        assertThat(Texts.getBean().render(message.getValue(), SupportedLanguage.EN, game))
                .isEqualTo("Action card ID 1234 not found. Check the ID and try again.");
    }

    @Test
    void shouldRecordGenericActionCardPlayByName() {
        var game = new Game();
        var player = new Player("player1", "", game);

        ActionCardHelper.recordTrackedActionCardPlay(game, player, "Flank Speed");

        assertThat(game.getGameStats().getTotalPlays("Flank Speed")).isEqualTo(1);
        assertThat(game.getGameStats().getActionCardPlays())
                .singleElement()
                .extracting(GameStats.ActionCardPlay::getPlayerId)
                .isEqualTo("player1");
    }

    @Test
    void shouldRecordSabotageAndOverrulePlaysLikeAnyOtherCard() {
        var game = new Game();
        var player = new Player("player1", "", game);

        ActionCardHelper.recordTrackedActionCardPlay(game, player, GameStats.SABOTAGE);
        ActionCardHelper.recordTrackedActionCardPlay(game, player, GameStats.OVERRULE);

        assertThat(game.getGameStats().getTotalPlays(GameStats.SABOTAGE)).isEqualTo(1);
        assertThat(game.getGameStats().getTotalPlays(GameStats.OVERRULE)).isEqualTo(1);
        assertThat(game.getGameStats().getActionCardPlays()).hasSize(2);
    }
}
