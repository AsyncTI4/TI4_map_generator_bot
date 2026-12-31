package ti4.discord.interactions.listeners;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import ti4.discord.interactions.commands.SlashCommandManager;
import ti4.game.persistence.GameManager;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.service.game.GameNameService;

@UtilityClass
class SlashCommandEcho {

    static String inAnswerLanguage(SlashCommandInteractionEvent event, String userName, boolean suspicious) {
        return text(event, userName, suspicious, answerLanguage(event));
    }

    private static SupportedLanguage answerLanguage(SlashCommandInteractionEvent event) {
        if (SlashCommandManager.isWithoutGame(event.getFullCommandName())) return Lang.ofClient(event);
        String gameName = GameNameService.getGameName(event);
        return Lang.of(GameManager.getManagedGame(gameName));
    }

    static String inEnglish(SlashCommandInteractionEvent event, String userName, boolean suspicious) {
        return text(event, userName, suspicious, SupportedLanguage.EN);
    }

    private static String text(
            SlashCommandInteractionEvent event, String userName, boolean suspicious, SupportedLanguage language) {
        String susPrefix = suspicious ? "sus" : "notSus";
        String usage = Msg.of("command.echo.used")
                .with("userName", userName)
                .with("command", Arg.command("/" + event.getFullCommandName(), enteredOptions(event)))
                .build(language);
        return "```" + susPrefix + "\n" + usage + "\n```";
    }

    private static List<Arg.CommandOption> enteredOptions(SlashCommandInteractionEvent event) {
        return event.getOptions().stream()
                .map(option -> new Arg.CommandOption(option.getName(), enteredValue(option)))
                .toList();
    }

    private static String enteredValue(OptionMapping option) {
        return switch (option.getType()) {
            case CHANNEL -> "#" + option.getAsChannel().getName();
            case USER -> "@" + option.getAsUser().getName();
            case ROLE -> "@" + option.getAsRole().getName();
            default -> option.getAsString();
        };
    }
}
