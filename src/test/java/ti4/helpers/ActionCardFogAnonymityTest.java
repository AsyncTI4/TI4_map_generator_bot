package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;
import org.mockito.stubbing.Answer;
import ti4.discord.JdaService;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.spring.context.SpringContext;
import ti4.testUtils.BaseTi4Test;

class ActionCardFogAnonymityTest extends BaseTi4Test {

    private static final String MAIN_CHANNEL_ID = "300000000000000001";

    // The main channel is shared by everyone, so in fog even the color of whoever played the card is a leak.
    // Sabotage is announced on its own path.
    @ParameterizedTest
    @ValueSource(strings = {"smuggler_routes", "sabo1"})
    void fogAnnouncementDoesNotSayWhoPlayedTheCard(String cardId) {
        List<String> messages = mainChannelMessagesAfterPlaying(cardId, true);

        assertThat(messages).anyMatch(message -> message.contains("someone played the action card"));
        assertThat(messages).noneMatch(message -> message.toLowerCase().matches("(?s).*(blue|sol\\b).*"));
    }

    @Test
    void announcementNamesThePlayerOutsideFog() {
        List<String> messages = mainChannelMessagesAfterPlaying("smuggler_routes", false);

        assertThat(messages)
                .anyMatch(message -> message.contains("Blue") && message.contains("played the action card"));
    }

    private static List<String> mainChannelMessagesAfterPlaying(String cardId, boolean fog) {
        JdaService.jda = mock(JDA.class);
        TextChannel mainChannel = mock(TextChannel.class);
        when(mainChannel.getName()).thenReturn("fog-anonymity-test-actions");
        when(JdaService.jda.getTextChannelById(MAIN_CHANNEL_ID)).thenReturn(mainChannel);
        TextChannel privateChannel = mock(TextChannel.class);
        when(privateChannel.getName()).thenReturn("fog-anonymity-test-sol-private");
        when(JdaService.jda.getTextChannelById("300000000000000002")).thenReturn(privateChannel);

        Game game = new Game();
        game.setName("fog-anonymity-test");
        game.setFowMode(fog);
        game.setPhaseOfGame("action");
        game.setMainChannelID(MAIN_CHANNEL_ID);
        Player sol = game.addPlayer("200000000000000001", "Sol");
        sol.setFaction("sol");
        sol.setColor("blue");
        sol.setPrivateChannelID("300000000000000002");
        sol.setActionCard(cardId, 1);
        game.setActivePlayerID(sol.getUserID());

        List<String> messages = new ArrayList<>();
        Answer<Object> recordMainChannelText = sent -> {
            Object[] arguments = sent.getArguments();
            if (arguments.length > 0 && arguments[0] == mainChannel) {
                Arrays.stream(arguments)
                        .filter(String.class::isInstance)
                        .map(String.class::cast)
                        .forEach(messages::add);
            }
            return RETURNS_DEFAULTS.answer(sent);
        };
        Texts texts = Texts.getBean();
        try (MockedStatic<MessageHelper> ignored = mockStatic(MessageHelper.class, recordMainChannelText);
                MockedStatic<SpringContext> spring = mockStatic(SpringContext.class, CALLS_REAL_METHODS)) {
            spring.when(() -> SpringContext.getBean(any())).thenAnswer(call -> {
                Class<?> type = call.getArgument(0);
                return type == Texts.class ? texts : mock(type);
            });
            String refusal = ActionCardHelper.playAC(
                    mock(GenericInteractionCreateEvent.class), game, sol, cardId, mock(MessageChannel.class));
            assertThat(refusal).isNull();
        }
        return messages;
    }
}
