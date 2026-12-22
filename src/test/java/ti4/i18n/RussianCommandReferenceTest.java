package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.regex.Pattern;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

class RussianCommandReferenceTest {
    private static final Pattern COMMAND = Pattern.compile("(?<![\\p{L}\\p{N}_/])/[a-z][a-z0-9_-]*");

    @Test
    void russianBundlesDoNotReferToEnglishSlashCommands() throws IOException {
        var catalog = CommandLocalization.production();
        assertThat(catalog).isNotNull();
        try (var paths = Files.walk(Path.of("src/main/resources/i18n"))) {
            for (Path path :
                    paths.filter(p -> p.toString().endsWith("_ru.properties")).toList()) {
                Properties bundle = new Properties();
                try (var reader = Files.newBufferedReader(path)) {
                    bundle.load(reader);
                }
                bundle.forEach((key, value) -> {
                    var matcher = COMMAND.matcher(value.toString());
                    while (matcher.find()) {
                        String command = matcher.group().substring(1);
                        assertThat(catalog.apply(command + ".name"))
                                .as("%s %s contains /%s", path, key, command)
                                .doesNotContainKey(DiscordLocale.RUSSIAN);
                    }
                });
            }
        }
    }

    @Test
    void embeddedCommandsFollowTheMessageLanguageAndKeepUserValues() {
        String command = "/homebrew omegaphase reset_objectives";
        Msg prompt = Msg.of("common.deck.omega").with("command", Arg.command(command));
        assertThat(prompt.build(SupportedLanguage.RU)).contains("/дополнения омега_фаза сбросить_цели");
        assertThat(prompt.build(SupportedLanguage.EN)).contains(command);
        assertThat(CommandLocalization.displayCommand("Alice used: /game end confirm:YES", SupportedLanguage.RU))
                .isEqualTo("Alice used: /игра завершить confirm:YES");
        assertThat(CommandLocalization.displayCommand("/game setup game_custom_name:/game end", SupportedLanguage.RU))
                .isEqualTo("/игра подготовка game_custom_name:/game end");
        assertThat(CommandLocalization.displayCommand("/roll 2d10", SupportedLanguage.RU))
                .isEqualTo("/roll 2d10");
        assertThat(CommandLocalization.displayCommand("https://asyncti4.com/game/abc", SupportedLanguage.RU))
                .isEqualTo("https://asyncti4.com/game/abc");
    }
}
