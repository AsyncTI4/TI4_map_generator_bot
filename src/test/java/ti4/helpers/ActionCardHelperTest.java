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

    @Test
    void deadlyPlotIsRefusedAndStaysInHandOnAnExecutiveOrderAgenda() {
        // Executive Order resolves an agenda during the action phase; Deadly Plot only works "during the agenda phase".
        var game = new Game();
        var player = game.addPlayer("player1", "player1");
        player.setFaction("sol");
        player.setActionCard("deadly_plot", 1);
        game.setStoredValue("executiveOrder", "keleresm");

        String refusal = ActionCardHelper.resolveActionCard(
                mock(GenericInteractionCreateEvent.class), game, player, "deadly_plot", 1, mock(MessageChannel.class));

        assertThat(refusal)
                .isEqualTo("You are trying to play _Deadly Plot_ on an agenda revealed outside the agenda phase."
                        + " _Deadly Plot_ may only be played during the agenda phase.");
        assertThat(player.getActionCards()).containsKey("deadly_plot");
        assertThat(game.getDiscardActionCards()).doesNotContainKey("deadly_plot");
    }
}
