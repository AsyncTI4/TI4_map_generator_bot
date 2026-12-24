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
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.stubbing.Answer;
import ti4.discord.JdaService;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.spring.context.SpringContext;
import ti4.testUtils.BaseTi4Test;

class SmugglerRoutesResolveButtonTest extends BaseTi4Test {

    // The card's button was only offered inside the "After an agenda is revealed" branch, which an ACTION card never
    // reaches, so playing it posted nothing to press.
    @Test
    void playingSmugglerRoutesOffersItsResolveButton() {
        JdaService.testingMode = true;
        JdaService.jda = mock(JDA.class);
        TextChannel actionsChannel = mock(TextChannel.class);
        when(actionsChannel.getName()).thenReturn("smuggler-routes-test-actions");
        when(JdaService.jda.getTextChannelById("300000000000000001")).thenReturn(actionsChannel);
        Game game = new Game();
        game.setName("smuggler-routes-test");
        game.setPhaseOfGame("action");
        game.setMainChannelID("300000000000000001");
        Player sol = game.addPlayer("200000000000000001", "Sol");
        sol.setFaction("sol");
        sol.setColor("blue");
        sol.setActionCard("smuggler_routes", 1);
        game.setActivePlayerID(sol.getUserID());

        List<String> buttonIds = new ArrayList<>();
        Answer<Object> recordButtons = sent -> {
            Arrays.stream(sent.getArguments())
                    .filter(Collection.class::isInstance)
                    .flatMap(argument -> ((Collection<?>) argument).stream())
                    .filter(Button.class::isInstance)
                    .map(button -> ((Button) button).getCustomId())
                    .filter(Objects::nonNull)
                    .forEach(buttonIds::add);
            return RETURNS_DEFAULTS.answer(sent);
        };
        try (MockedStatic<MessageHelper> ignored = mockStatic(MessageHelper.class, recordButtons);
                MockedStatic<SpringContext> spring = mockStatic(SpringContext.class, CALLS_REAL_METHODS)) {
            spring.when(() -> SpringContext.getBean(any())).thenAnswer(call -> mock(call.<Class<?>>getArgument(0)));
            String refusal = ActionCardHelper.playAC(
                    mock(GenericInteractionCreateEvent.class),
                    game,
                    sol,
                    "smuggler_routes",
                    mock(MessageChannel.class));
            assertThat(refusal).isNull();
        }

        assertThat(buttonIds)
                .filteredOn(id -> id.endsWith("resolveSmugglerRoutes"))
                .hasSize(1);
    }
}
