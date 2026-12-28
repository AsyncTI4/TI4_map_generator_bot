package ti4.testUtils;

import static org.mockito.Mockito.mockStatic;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import org.mockito.MockedStatic;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;

/** Replaces {@link MessageHelper} and keeps every text and button passed to it, whichever overload was used. */
public final class SentMessages implements AutoCloseable {

    private final List<String> texts = new ArrayList<>();
    private final List<Button> buttons = new ArrayList<>();
    private final MockedStatic<MessageHelper> messageHelper = mockStatic(MessageHelper.class, invocation -> {
        for (Object argument : invocation.getArguments()) record(argument);
        return invocation.getMethod().getReturnType() == boolean.class ? false : null;
    });

    private void record(Object argument) {
        switch (argument) {
            case String text -> texts.add(text);
            case Msg msg -> texts.add(msg.build(SupportedLanguage.EN));
            case Button button -> buttons.add(button);
            case Collection<?> many -> many.forEach(this::record);
            case null, default -> {}
        }
    }

    public List<String> texts() {
        return texts;
    }

    public Button buttonWithIdContaining(String idPart) {
        return buttons.stream()
                .filter(button ->
                        button.getCustomId() != null && button.getCustomId().contains(idPart))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No button with id containing " + idPart + " in " + buttons));
    }

    /** What a player can learn from the button: its label, its icon and its custom id. */
    public static String everythingOn(Button button) {
        Emoji emoji = button.getEmoji();
        return button.getCustomId() + " | " + button.getLabel() + " | " + (emoji == null ? "" : emoji.getFormatted());
    }

    @Override
    public void close() {
        messageHelper.close();
    }
}
