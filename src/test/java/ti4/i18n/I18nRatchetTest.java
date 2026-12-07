package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Localization ratchet. Per Java package under src/main/java, counts calls to {@code MessageHelper.send*(...)} and
 * {@code Buttons.blue|gray|green|red(...)} that pass a String literal as display text, and compares the packages listed
 * in src/test/resources/i18n-ratchet.txt ({@code <package> <max>} lines, '#' comments) against their floor. A line may
 * name a single class instead ({@code ti4.helpers.ButtonHelperSCs <max>}), for a file migrated inside a package too big
 * to floor as a whole; that floor counts only that file.
 *
 * <ul>
 *   <li>A listed package whose count goes UP fails the build: send a {@code Msg} instead of the literal.
 *   <li>A listed package whose count goes DOWN only prints a hint: lower its floor so it cannot grow back.
 *   <li>Packages not listed are never checked. A Phase 1 PR that migrates a package adds it with the measured count
 *       from the table this test always prints.
 * </ul>
 *
 * What counts as a literal argument:
 *
 * <ul>
 *   <li>The argument list is read across lines with balanced parentheses; comments are ignored.
 *   <li>For Buttons the first argument is the custom_id, which stays English, so only the later arguments count.
 *   <li>An argument that builds a {@code Msg.of(...)} chain does not count: its literals are a key and argument names.
 * </ul>
 */
class I18nRatchetTest {

    private static final Path MAIN_SOURCES = Path.of("src", "main", "java");
    private static final String BASELINE_RESOURCE = "/i18n-ratchet.txt";
    private static final Pattern CALL =
            Pattern.compile("\\b(?:MessageHelper\\.send\\w*|Buttons\\.(?:blue|gray|green|red))\\s*\\(");

    @Test
    void migratedPackagesDoNotGainLiteralSends() throws IOException {
        Map<String, Integer> counts = countPerPackage(MAIN_SOURCES);
        Map<String, Integer> classCounts = countPerClass(MAIN_SOURCES);
        Map<String, Integer> floors = readBaseline();
        System.out.print(table(counts, floors));
        System.out.print(classTable(classCounts, floors));

        List<String> failures = new ArrayList<>();
        for (Map.Entry<String, Integer> floor : floors.entrySet()) {
            int count = isClassEntry(floor.getKey())
                    ? classCounts.getOrDefault(floor.getKey(), 0)
                    : counts.getOrDefault(floor.getKey(), 0);
            if (count > floor.getValue()) {
                failures.add(floor.getKey() + ": " + count + " literal sends, floor is " + floor.getValue()
                        + ". Send a Msg (Msg.of(\"<area>.<key>\") with the English text in i18n/messages/<area>.properties)"
                        + " instead of a String literal to MessageHelper.send* or Buttons.*.");
            } else if (count < floor.getValue()) {
                System.out.println("I18nRatchetTest hint: " + floor.getKey() + " is down to " + count + " (floor "
                        + floor.getValue() + "); lower its line in src/test/resources/i18n-ratchet.txt to " + count
                        + ".");
            }
        }
        assertThat(failures).isEmpty();
    }

    @Test
    void baselineEntriesNameRealPackages() throws IOException {
        Map<String, Integer> floors = readBaseline();
        assertThat(floors.keySet())
                .allSatisfy(entry -> assertThat(
                                isClassEntry(entry) || Files.isDirectory(MAIN_SOURCES.resolve(entry.replace('.', '/'))))
                        .as("package or class %s in i18n-ratchet.txt", entry)
                        .isTrue());
    }

    @Test
    void counterSelfTest() {
        String sample = String.join(
                "\n",
                "package sample;",
                "class Sample {",
                "    void run() {",
                "        MessageHelper.sendMessageToChannel(channel, \"plain literal\");",
                "        MessageHelper.sendMessageToChannel(",
                "                channel,",
                "                player.getRepresentation()",
                "                        + \" drew \" + count(foo(1), bar(2))",
                "                        + \" cards.\");",
                "        MessageHelper.sendMessageToChannel(channel, message);",
                "        MessageHelper.sendMessageToChannel(channel, Msg.of(\"ac.played\").with(\"player\", Arg.raw(\"x\")), game);",
                "        MessageHelper.sendMessageToChannelWithButtons(channel, text, List.of(Buttons.green(\"id\", label)));",
                "        Buttons.red(\"literal_id_\" + x, label);",
                "        Buttons.blue(id, \"Literal Label\");",
                "        Buttons.gray(\"id\", Msg.of(\"button.done.button\"), lang);",
                "        Buttons.green(\"id\", \"\"\"",
                "                text block label\"\"\");",
                "        // MessageHelper.sendMessageToChannel(channel, \"commented out\");",
                "        /* Buttons.red(\"id\", \"commented out\"); */",
                "        MessageHelper.sendMessageToChannel(channel, \")(\\\" not a paren\");",
                "        MessageHelper.sendMessageToChannel(channel, c == '(' ? a : b);",
                "        MessageHelper.replyToMessage(event, \"not counted, not a send\");",
                "        Buttons.REFRESH_INFO.withLabel(\"not a factory call\");",
                "    }",
                "}");

        // plain literal, the multi-line concatenation, Literal Label, the text block and the escaped-quote literal.
        assertThat(countLiteralCalls(sample)).isEqualTo(5);
    }

    @Test
    void baselineParserSkipsCommentsAndBlankLines() {
        Map<String, Integer> floors =
                parseBaseline(List.of("# header", "", "ti4.helpers 12", "  ti4.service.turn 3  "));
        assertThat(floors).containsExactly(Map.entry("ti4.helpers", 12), Map.entry("ti4.service.turn", 3));
    }

    static Map<String, Integer> countPerClass(Path root) throws IOException {
        Map<String, Integer> counts = new TreeMap<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                int count = countLiteralCalls(Files.readString(file, StandardCharsets.UTF_8));
                if (count > 0) {
                    String name = file.getFileName().toString();
                    counts.put(
                            packageOf(root, file) + "." + name.substring(0, name.length() - ".java".length()), count);
                }
            }
        }
        return counts;
    }

    private static boolean isClassEntry(String entry) {
        return Files.isRegularFile(MAIN_SOURCES.resolve(entry.replace('.', '/') + ".java"));
    }

    static Map<String, Integer> countPerPackage(Path root) throws IOException {
        Map<String, Integer> counts = new TreeMap<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                int count = countLiteralCalls(Files.readString(file, StandardCharsets.UTF_8));
                if (count > 0) {
                    counts.merge(packageOf(root, file), count, Integer::sum);
                }
            }
        }
        return counts;
    }

    static int countLiteralCalls(String source) {
        String code = blankComments(source);
        Matcher matcher = CALL.matcher(code);
        int count = 0;
        while (matcher.find()) {
            List<String> arguments = arguments(code, matcher.end());
            boolean buttonFactory = matcher.group().startsWith("Buttons");
            List<String> display =
                    buttonFactory && !arguments.isEmpty() ? arguments.subList(1, arguments.size()) : arguments;
            if (display.stream().anyMatch(I18nRatchetTest::isLiteralText)) {
                count++;
            }
        }
        return count;
    }

    private static boolean isLiteralText(String argument) {
        String own = withoutNestedCalls(argument);
        return own.indexOf('"') >= 0 && !own.contains("Msg.of(");
    }

    /** Nested MessageHelper or Buttons calls are counted on their own, so their literals do not count twice. */
    private static String withoutNestedCalls(String argument) {
        StringBuilder out = new StringBuilder();
        Matcher matcher = CALL.matcher(argument);
        int from = 0;
        while (matcher.find(from)) {
            out.append(argument, from, matcher.start());
            from = Math.min(argument.length(), closingParen(argument, matcher.end()) + 1);
        }
        return out.append(argument.substring(from)).toString();
    }

    private static int closingParen(String code, int open) {
        int depth = 0;
        int i = open;
        while (i < code.length()) {
            char c = code.charAt(i);
            if (c == '"') {
                i = stringEnd(code, i);
                continue;
            }
            if (c == '\'') {
                i = charEnd(code, i);
                continue;
            }
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                if (depth == 0) {
                    return i;
                }
                depth--;
            }
            i++;
        }
        return code.length();
    }

    /** Splits the argument list that starts at {@code open} (just after the '(') on top-level commas. */
    private static List<String> arguments(String code, int open) {
        List<String> arguments = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int depth = 0;
        int i = open;
        while (i < code.length()) {
            char c = code.charAt(i);
            if (c == '"') {
                int end = stringEnd(code, i);
                current.append(code, i, end);
                i = end;
                continue;
            }
            if (c == '\'') {
                int end = charEnd(code, i);
                current.append(code, i, end);
                i = end;
                continue;
            }
            if (c == '(' || c == '[' || c == '{') {
                depth++;
            } else if (c == ')' || c == ']' || c == '}') {
                if (depth == 0) {
                    break;
                }
                depth--;
            } else if (c == ',' && depth == 0) {
                arguments.add(current.toString());
                current.setLength(0);
                i++;
                continue;
            }
            current.append(c);
            i++;
        }
        if (!current.toString().isBlank()) {
            arguments.add(current.toString());
        }
        return arguments;
    }

    /** Replaces // and block comments with spaces, leaving string, text block and char literals intact. */
    static String blankComments(String source) {
        StringBuilder out = new StringBuilder(source.length());
        int i = 0;
        while (i < source.length()) {
            char c = source.charAt(i);
            if (c == '"') {
                int end = stringEnd(source, i);
                out.append(source, i, end);
                i = end;
            } else if (c == '\'') {
                int end = charEnd(source, i);
                out.append(source, i, end);
                i = end;
            } else if (source.startsWith("//", i)) {
                int end = source.indexOf('\n', i);
                end = end < 0 ? source.length() : end;
                out.append(" ".repeat(end - i));
                i = end;
            } else if (source.startsWith("/*", i)) {
                int end = source.indexOf("*/", i + 2);
                end = end < 0 ? source.length() : end + 2;
                out.append(source.substring(i, end).replaceAll("[^\\n]", " "));
                i = end;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private static int stringEnd(String code, int start) {
        if (code.startsWith("\"\"\"", start)) {
            int i = start + 3;
            while (i < code.length()) {
                if (code.charAt(i) == '\\') {
                    i += 2;
                } else if (code.startsWith("\"\"\"", i)) {
                    return i + 3;
                } else {
                    i++;
                }
            }
            return code.length();
        }
        int i = start + 1;
        while (i < code.length()) {
            char c = code.charAt(i);
            if (c == '\\') {
                i += 2;
            } else if (c == '"' || c == '\n') {
                return i + 1;
            } else {
                i++;
            }
        }
        return code.length();
    }

    private static int charEnd(String code, int start) {
        int i = start + 1;
        while (i < code.length()) {
            char c = code.charAt(i);
            if (c == '\\') {
                i += 2;
            } else if (c == '\'' || c == '\n') {
                return i + 1;
            } else {
                i++;
            }
        }
        return code.length();
    }

    private static String packageOf(Path root, Path file) {
        Path relative = root.relativize(file.getParent());
        return relative.toString().replace('\\', '.').replace('/', '.');
    }

    private static Map<String, Integer> readBaseline() throws IOException {
        try (InputStream in = I18nRatchetTest.class.getResourceAsStream(BASELINE_RESOURCE)) {
            assertThat(in).as("src/test/resources" + BASELINE_RESOURCE).isNotNull();
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return parseBaseline(text.lines().toList());
        }
    }

    static Map<String, Integer> parseBaseline(List<String> lines) {
        Map<String, Integer> floors = new TreeMap<>();
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.charAt(0) == '#') {
                continue;
            }
            String[] parts = line.split("\\s+");
            assertThat(parts)
                    .as("i18n-ratchet.txt line '%s' must be '<package> <max>'", line)
                    .hasSize(2);
            floors.put(parts[0], Integer.parseInt(parts[1]));
        }
        return floors;
    }

    private static String classTable(Map<String, Integer> classCounts, Map<String, Integer> floors) {
        StringBuilder table = new StringBuilder();
        for (String entry : floors.keySet()) {
            if (isClassEntry(entry)) {
                table.append(String.format(
                        Locale.ROOT,
                        "  %6d  %-70s floor %d (class)%n",
                        classCounts.getOrDefault(entry, 0),
                        entry,
                        floors.get(entry)));
            }
        }
        return table.toString();
    }

    private static String table(Map<String, Integer> counts, Map<String, Integer> floors) {
        StringBuilder table =
                new StringBuilder("I18nRatchetTest: String-literal sends per package (floor if listed)\n");
        int total = 0;
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            Integer floor = floors.get(entry.getKey());
            table.append(String.format(
                    Locale.ROOT,
                    "  %6d  %-70s %s%n",
                    entry.getValue(),
                    entry.getKey(),
                    floor == null ? "" : "floor " + floor));
            total += entry.getValue();
        }
        table.append(String.format(Locale.ROOT, "  %6d  TOTAL across %d packages%n", total, counts.size()));
        return table.toString();
    }
}
