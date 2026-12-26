package ti4.discord.interactions.commands.button;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.discord.JdaService;
import ti4.helpers.Constants;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class GenericButtonCommandTest extends BaseTi4Test {

    private static final String SPOOFED = "gmCheckPlayerHands_";

    private final Role bothelperRole = mock(Role.class);

    @BeforeEach
    void addRole() {
        JdaService.bothelperRoles.add(bothelperRole);
    }

    @AfterEach
    void removeRole() {
        JdaService.bothelperRoles.remove(bothelperRole);
    }

    @Test
    void aPlayerCannotSpoofAButton() {
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            new GenericButtonCommand().execute(event(List.of(), true));

            messages.verify(() -> MessageHelper.replyToMessage(any(), anyString()));
            messages.verify(
                    () -> MessageHelper.sendMessageToChannelWithButtons(any(), any(), any(List.class)), never());
        }
    }

    @Test
    void aBothelperCanSpoofAButton() {
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            new GenericButtonCommand().execute(event(List.of(bothelperRole), true));

            verifyButtonSent(messages, SPOOFED);
        }
    }

    @Test
    void aPlayerCanStillPostAPlainButton() {
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            new GenericButtonCommand().execute(event(List.of(), false));

            verifyButtonSent(messages, "plain");
        }
    }

    private static void verifyButtonSent(MockedStatic<MessageHelper> messages, String id) {
        messages.verify(() -> MessageHelper.sendMessageToChannelWithButtons(
                any(),
                eq((String) null),
                argThat((List<Button> buttons) -> id.equals(buttons.getFirst().getCustomId()))));
    }

    private static SlashCommandInteractionEvent event(List<Role> roles, boolean spoofing) {
        SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class);
        Member member = mock(Member.class);
        when(member.getRoles()).thenReturn(roles);
        when(event.getMember()).thenReturn(member);
        when(event.getOption(eq(Constants.BUTTON_TEXT), anyString(), any())).thenReturn("Press");
        when(event.getOption(eq("spoof_id"), anyString(), any())).thenReturn(spoofing ? SPOOFED : "plain");
        when(event.getOption("spoof_id")).thenReturn(spoofing ? mock(OptionMapping.class) : null);
        return event;
    }
}
