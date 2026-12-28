package ti4.service.fow.setup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.function.Consumer;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.discord.JdaService;
import ti4.game.Game;
import ti4.game.persistence.QueuedGameUpdates;
import ti4.helpers.ThreadGetter;
import ti4.service.fow.setup.FowSetupWizardState.PanelStyle;
import ti4.testUtils.BaseTi4Test;

class FowSetupPanelMessageTest extends BaseTi4Test {

    // The panel is posted after the handler saved. Without its id the next refresh leaves the old panel behind.
    @Test
    void legacyPanelIdIsStoredOnTheReloadedGameWithTheLatestStep() {
        Message panel = mock(Message.class);
        when(panel.getIdLong()).thenReturn(777L);
        MessageCreateAction send = mock(MessageCreateAction.class);
        when(send.setComponents(anyCollection())).thenReturn(send);
        TextChannel channel = mock(TextChannel.class);
        when(channel.sendMessage(anyString())).thenReturn(send);
        doAnswer(invocation -> {
                    invocation.<Consumer<Message>>getArgument(0).accept(panel);
                    return null;
                })
                .when(send)
                .queue(any(), any());
        JDA jda = mock(JDA.class);
        when(jda.getTextChannelById("100")).thenReturn(channel);
        JdaService.jda = jda;
        Game game = new Game();
        game.newGameSetup();
        game.setName("fow-panel-message-test");
        game.setMainChannelID("100");
        game.setFowMode(true);
        FowSetupWizardState state = new FowSetupWizardState();
        state.setPanelStyle(PanelStyle.LEGACY);
        state.setIntroShown(true);
        state.getInfoThreadsPosted().add(state.getStep());
        FowSetupWizardService.saveState(game, state);

        try (MockedStatic<ThreadGetter> threads = mockStatic(ThreadGetter.class);
                QueuedGameUpdates updates = new QueuedGameUpdates()) {
            FowSetupWizardService.openOrRefresh(game);
            // The GM moved on before the message arrived; that step must survive.
            FowSetupWizardState later = FowSetupWizardService.loadState(game);
            later.setStep(FowSetupStep.FACTIONS);
            FowSetupWizardService.saveState(game, later);
            Game current = updates.runNextOnReloadOf(game);

            FowSetupWizardState stored = FowSetupWizardService.loadState(current);
            assertThat(stored.getPanelMessageId()).isEqualTo(777L);
            assertThat(stored.getStep()).isEqualTo(FowSetupStep.FACTIONS);
        }
    }
}
