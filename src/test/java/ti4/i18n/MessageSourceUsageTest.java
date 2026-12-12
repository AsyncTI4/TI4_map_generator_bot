package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Bot text goes through IcuMessageSource.format only. Spring's getMessage formats positional arguments with
 * java.text.MessageFormat, which has different quoting and no CLDR plurals, so it must not be reachable from bot code.
 */
class MessageSourceUsageTest {

    private static final Path MAIN_SOURCES = Path.of("src", "main", "java");
    private static final String I18N_PACKAGE_DIR = "ti4/i18n/";

    private static final List<String> FORBIDDEN_IMPORTS = List.of(
            "org.springframework.context.MessageSource",
            "org.springframework.context.support.MessageSourceAccessor",
            "org.springframework.context.support.ResourceBundleMessageSource",
            "org.springframework.context.MessageSourceResolvable");

    private static final String APPLICATION_CONTEXT_IMPORT = "import org.springframework.context.ApplicationContext;";

    // getMessage( followed by anything other than ")" means arguments were passed.
    private static final Pattern GET_MESSAGE_WITH_ARGS = Pattern.compile("getMessage\\(\\s*[^)\\s]");

    @Test
    void springMessageSourceIsOnlyUsedInsideI18n() throws IOException {
        List<String> violations = new ArrayList<>();
        try (Stream<Path> files = Files.walk(MAIN_SOURCES)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String relative = MAIN_SOURCES.relativize(file).toString().replace('\\', '/');
                String source = Files.readString(file, StandardCharsets.UTF_8);
                boolean inI18n = relative.startsWith(I18N_PACKAGE_DIR);

                if (!inI18n) {
                    for (String forbidden : FORBIDDEN_IMPORTS) {
                        if (source.contains("import " + forbidden + ";")) {
                            violations.add(relative + " imports " + forbidden);
                        }
                    }
                }
                if (source.contains(APPLICATION_CONTEXT_IMPORT) && source.contains(".getMessage(")) {
                    violations.add(relative + " imports ApplicationContext and calls getMessage");
                }
                if (inI18n && GET_MESSAGE_WITH_ARGS.matcher(source).find()) {
                    violations.add(relative + " calls Spring getMessage with arguments; use IcuMessageSource.format");
                }
            }
        }
        assertThat(violations).isEmpty();
    }

    @Test
    void argumentPatternAllowsThrowableGetMessage() {
        assertThat(GET_MESSAGE_WITH_ARGS.matcher("e.getMessage()").find()).isFalse();
        assertThat(GET_MESSAGE_WITH_ARGS
                        .matcher("source.getMessage(code, args, locale)")
                        .find())
                .isTrue();
    }
}
