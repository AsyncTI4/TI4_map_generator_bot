package ti4.service.game;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;

@UtilityClass
public class SavedCommandText {

    private static final String HIDDEN_BUTTON = "someone pressed button: [CLASSIFIED]";
    private static final Pattern BUTTON =
            Pattern.compile("(?<user>\\S+) pressed button: (?<label>.*) \\((?<id>[^()]*)\\)");
    private static final Pattern SLASH_COMMAND = Pattern.compile("(?<user>\\S+) used: (?<command>/.*)");
    private static final Pattern MENU = Pattern.compile("(?<user>\\S+) used string selection: (?<id>.*)");
    private static final Pattern MODAL = Pattern.compile("(?<user>\\S+) used modal: (?<id>.*)");

    public static String display(String savedCommand, SupportedLanguage language) {
        if (HIDDEN_BUTTON.equals(savedCommand)) {
            return Msg.of("game.undo.entry.hiddenButton").build(language);
        }
        Matcher button = BUTTON.matcher(savedCommand);
        if (button.matches()) {
            return withUserAndId("game.undo.entry.pressed", button)
                    .with("label", Arg.raw(button.group("label")))
                    .build(language);
        }
        Matcher slashCommand = SLASH_COMMAND.matcher(savedCommand);
        if (slashCommand.matches()) {
            return Msg.of("game.undo.entry.command")
                    .with("user", Arg.raw(slashCommand.group("user")))
                    .with("command", Arg.command(slashCommand.group("command")))
                    .build(language);
        }
        Matcher menu = MENU.matcher(savedCommand);
        if (menu.matches()) return withUserAndId("game.undo.entry.menu", menu).build(language);
        Matcher modal = MODAL.matcher(savedCommand);
        if (modal.matches())
            return withUserAndId("game.undo.entry.modal", modal).build(language);
        return savedCommand;
    }

    private static Msg withUserAndId(String key, Matcher matcher) {
        return Msg.of(key).with("user", Arg.raw(matcher.group("user"))).with("id", Arg.raw(matcher.group("id")));
    }
}
