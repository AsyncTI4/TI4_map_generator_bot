package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Every message key written as a literal in production code must exist in a base bundle, so a typo cannot silently
 * render the raw key. Keys built at runtime are not seen; keep keys literal at the call site where possible.
 */
class UsedKeysTest {

    private static final Path MAIN_SOURCES = Path.of("src", "main", "java");
    private static final Path MAIN_RESOURCES = Path.of("src", "main", "resources");
    private static final String I18N_PACKAGE_DIR = "ti4/i18n/";

    private static final String AREA_KEY = "(?:"
            + Stream.concat(IcuMessageSources.MESSAGE_AREAS.stream(), Stream.of("image"))
                    .collect(Collectors.joining("|"))
            + ")\\.[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)*";

    private static final Pattern MSG_OF = Pattern.compile("\\bMsg\\.of\\(\\s*\"([^\"]+)\"");
    private static final Pattern PLURAL_COUNT = Pattern.compile("\\bPlural\\.count\\([^;]*?,\\s*\"([^\"]+)\"\\s*\\)");
    private static final Pattern TEXTS_FORMAT = Pattern.compile("\\.format\\(\\s*\"(" + AREA_KEY + ")\"");
    private static final Pattern AREA_LITERAL = Pattern.compile("\"(" + AREA_KEY + ")\"");

    @Test
    void extractorFindsEveryCallShape() {
        String sample = """
                Msg.of("turn.start.ping").with("player", Arg.player(p));
                Msg.of( "common.multi.line" )
                Plural.count(lang, n, "common.noun.card");
                Plural.count(SupportedLanguage.EN, list.size(), "status.noun.planet")
                Texts.getBean().format("scs.follow.done", Map.of(), lang);
                String.format("%s and %s", a, b);
                texts.format("unknownarea.not.a.key", null, lang);
                """;

        Set<String> keys = extract(sample, false);

        assertThat(keys)
                .containsExactlyInAnyOrder(
                        "turn.start.ping",
                        "common.multi.line",
                        "common.noun.card",
                        "status.noun.planet",
                        "scs.follow.done");
    }

    @Test
    void i18nPackageConstantsAreScanned() {
        String sample = """
                static final String FOG_SOMEONE_KEY = "fow.someone";
                String file = "agenda.png";
                """;

        assertThat(extract(sample, true)).contains("fow.someone");
    }

    @Test
    void everyLiteralKeyExistsInABaseBundle() throws IOException {
        Set<String> baseKeys = baseKeys();
        TreeMap<String, List<String>> used = usedKeys();

        List<String> missing = new ArrayList<>();
        used.forEach((key, files) -> {
            if (!baseKeys.contains(key)) {
                missing.add(key + " (used in " + String.join(", ", files) + ")");
            }
        });

        Set<String> unreferenced = new TreeSet<>(baseKeys);
        unreferenced.removeAll(used.keySet());
        System.out.println("Base keys never referenced by a literal (" + unreferenced.size() + "): " + unreferenced);

        assertThat(missing).isEmpty();
    }

    private static Set<String> baseKeys() throws IOException {
        BundleChecks.Result result =
                BundleChecks.check(MAIN_RESOURCES, "i18n", IcuMessageSources.BASENAMES, "i18n/messages");
        Set<String> keys = new TreeSet<>();
        for (BundleChecks.BundleFile base : result.baseFiles().values()) {
            keys.addAll(base.entries().keySet());
        }
        return keys;
    }

    private static TreeMap<String, List<String>> usedKeys() throws IOException {
        TreeMap<String, List<String>> used = new TreeMap<>();
        try (Stream<Path> files = Files.walk(MAIN_SOURCES)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String relative = MAIN_SOURCES.relativize(file).toString().replace('\\', '/');
                String source = Files.readString(file, StandardCharsets.UTF_8);
                for (String key : extract(source, relative.startsWith(I18N_PACKAGE_DIR))) {
                    used.computeIfAbsent(key, k -> new ArrayList<>()).add(relative);
                }
            }
        }
        return used;
    }

    /** In ti4.i18n every area-prefixed literal counts, since key constants live there; elsewhere only call shapes. */
    private static Set<String> extract(String source, boolean inI18nPackage) {
        Set<String> keys = new TreeSet<>();
        collect(MSG_OF, source, keys);
        collect(PLURAL_COUNT, source, keys);
        collect(TEXTS_FORMAT, source, keys);
        if (inI18nPackage) {
            collect(AREA_LITERAL, source, keys);
        }
        return keys;
    }

    private static void collect(Pattern pattern, String source, Set<String> keys) {
        Matcher matcher = pattern.matcher(source);
        while (matcher.find()) {
            keys.add(matcher.group(1));
        }
    }
}
