package ti4.service.agenda;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mockStatic;

import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.QueuedGameUpdates;
import ti4.helpers.RandomHelper;
import ti4.message.MessageHelper;
import ti4.service.async.DrumrollService;
import ti4.testUtils.BaseTi4Test;

class IxthianArtifactCallbackTest extends BaseTi4Test {

    @AfterEach
    void useNormalDice() {
        RandomHelper.unseedThisThread();
    }

    @Test
    void propagationTokensAreRememberedOnTheReloadedGame() {
        Game game = new Game();
        game.newGameSetup();
        game.setName("ixthian-callback-test");
        Player nekro = game.addPlayer("1", "alice");
        nekro.setFaction(game, "nekro");
        nekro.setColor("red");
        nekro.addAbility("propagation");
        // Every die shows its highest side, so the technologies outcome comes up.
        RandomHelper.useForThisThread(new Random() {
            @Override
            public int nextInt(int origin, int bound) {
                return bound - 1;
            }

            @Override
            public int nextInt(int bound) {
                return bound - 1;
            }
        });

        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class);
                MockedStatic<DrumrollService> drumroll = mockStatic(DrumrollService.class);
                QueuedGameUpdates updates = new QueuedGameUpdates()) {
            drumroll.when(() -> DrumrollService.doDrumroll(any(), any(), anyInt(), any()))
                    .thenAnswer(invocation -> {
                        invocation.<Runnable>getArgument(3).run();
                        return null;
                    });

            IxthianArtifactService.rollIxthian(game, false);
            Game current = updates.runNextOnReloadOf(game);

            assertThat(current.getStoredValue("originalCCsFornekro"))
                    .isEqualTo(current.getPlayerFromColorOrFaction("nekro").getCCRepresentation());
        }
    }
}
