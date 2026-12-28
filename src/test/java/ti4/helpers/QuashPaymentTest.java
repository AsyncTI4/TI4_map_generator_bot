package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;
import ti4.testUtils.TestTable;

// Quash costs a strategy token. With an empty pool the Scepter of Emelpar pays instead (a token from reinforcements),
// and must be exhausted so it cannot pay for a second Quash in the same agenda phase.
class QuashPaymentTest extends BaseTi4Test {

    private TestTable test;
    private Player xxcha;

    @BeforeEach
    void setUp() {
        test = new TestTable();
        test.game.setCurrentAgendaInfo("Law_For/Against_1_mutiny");
        xxcha = test.addSeat(TestTable.THIRD_SEAT_ID, "xxcha", "green");
        xxcha.addAbility("quash");
        xxcha.addRelic("emelpar");
    }

    @Test
    void spendsAStrategyTokenWhenThePoolHasOne() {
        xxcha.setStrategicCC(2);

        quash();

        assertThat(xxcha.getStrategicCC()).isEqualTo(1);
        assertThat(xxcha.hasRelicReady("emelpar")).isTrue();
    }

    @Test
    void exhaustsTheScepterWhenThePoolIsEmpty() {
        xxcha.setStrategicCC(0);
        assertThat(quashOffered()).isTrue();

        quash();

        assertThat(xxcha.getStrategicCC()).isZero();
        assertThat(xxcha.hasRelicReady("emelpar")).isFalse();
        // The second agenda of the phase: nothing left to pay with.
        assertThat(quashOffered()).isFalse();
    }

    private void quash() {
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
        try (MockedStatic<MessageHelper> ignoredMessages = mockStatic(MessageHelper.class);
                MockedStatic<ButtonHelper> ignoredButtons = mockStatic(ButtonHelper.class);
                MockedStatic<AgendaHelper> agendas = mockStatic(AgendaHelper.class, CALLS_REAL_METHODS)) {
            agendas.when(() -> AgendaHelper.revealAgenda(event, false, test.game, test.game.getMainGameChannel()))
                    .thenAnswer(ignored -> null);
            ButtonHelperFactionSpecific.quash(event, xxcha, test.game);
        }
    }

    private boolean quashOffered() {
        return AgendaWhensAftersHelper.getPossibleWhenButtons(xxcha).stream()
                .map(Button::getCustomId)
                .anyMatch("queueWhen_ability_quash"::equals);
    }
}
