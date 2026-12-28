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
import java.util.function.ToIntFunction;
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
 *
 * Text built in a variable first ({@code String message = player + ", please choose ..."; send(channel, message)}) is
 * counted apart, against src/test/resources/i18n-ratchet-variables.txt. An entry of i18n-ratchet.txt that is not listed
 * there has a floor of 0. The variable is followed only inside its own method.
 *
 * Text a helper method returns ({@code return player + " is targeting"}, or a returned variable or StringBuilder that
 * holds such text) and text passed to {@code addressedTo} or {@code noteToUser} is counted against
 * src/test/resources/i18n-ratchet-returns.txt, with the same rule for missing entries.
 */
class I18nRatchetTest {

    private static final Path MAIN_SOURCES = Path.of("src", "main", "java");
    private static final String BASELINE_RESOURCE = "/i18n-ratchet.txt";
    private static final String VARIABLE_BASELINE_RESOURCE = "/i18n-ratchet-variables.txt";
    private static final String RETURN_BASELINE_RESOURCE = "/i18n-ratchet-returns.txt";
    private static final Pattern RETURN = Pattern.compile("\\breturn\\s");
    private static final Pattern STRING_METHOD =
            Pattern.compile("(?m)^ +(?:(?:public|private|protected|static|final|synchronized)\\s+)*String \\w+\\(");
    private static final Pattern AGENT_MESSAGE = Pattern.compile("\\b(?:addressedTo|noteToUser)\\s*\\(");
    private static final Pattern VARIABLE = Pattern.compile("\\s*(\\w+)(?:\\.toString\\(\\))?\\s*");
    private static final Pattern STRING_LITERAL = Pattern.compile("\"((?:\\\\.|[^\"\\\\])*)\"");

    /** Two words in a row: ids, separators and single tokens are not text a player reads. */
    private static final Pattern PROSE = Pattern.compile("[A-Za-z']{2,},? [A-Za-z']{2,}");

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
    void migratedPackagesDoNotGainTextBuiltInVariables() throws IOException {
        assertThat(aboveFloor(
                        countPerEntry(MAIN_SOURCES, I18nRatchetTest::countVariableSends),
                        VARIABLE_BASELINE_RESOURCE,
                        "sends of English text built in a variable"))
                .isEmpty();
    }

    @Test
    void migratedPackagesDoNotGainReturnedText() throws IOException {
        assertThat(aboveFloor(
                        countPerEntry(MAIN_SOURCES, I18nRatchetTest::countReturnedText),
                        RETURN_BASELINE_RESOURCE,
                        "places that return English text"))
                .isEmpty();
    }

    @Test
    void variableAndReturnFloorsBelongToListedEntries() throws IOException {
        assertThat(readBaseline().keySet())
                .containsAll(readBaseline(VARIABLE_BASELINE_RESOURCE).keySet())
                .containsAll(readBaseline(RETURN_BASELINE_RESOURCE).keySet());
    }

    private static List<String> aboveFloor(Map<String, Integer> counts, String resource, String what)
            throws IOException {
        Map<String, Integer> floors = readBaseline(resource);
        List<String> failures = new ArrayList<>();
        for (String entry : readBaseline().keySet()) {
            int floor = floors.getOrDefault(entry, 0);
            int count = counts.getOrDefault(entry, 0);
            if (count > floor) {
                failures.add(entry + ": " + count + " " + what + ", floor is " + floor
                        + ". Build the text with Msg.of(\"<area>.<key>\") instead of String literals.");
            } else if (count < floor) {
                System.out.println("I18nRatchetTest hint: " + entry + " is down to " + count + " (floor " + floor
                        + "); lower its line in src/test/resources" + resource + " to " + count + ".");
            }
        }
        return failures;
    }

    @Test
    void returnCounterSelfTest() {
        String sample = String.join(
                "\n",
                "class Sample {",
                "    private static String direct(Player player) {",
                "        return player.getRepresentation() + \" is targeting\";",
                "    }",
                "",
                "    String built() {",
                "        StringBuilder sb = new StringBuilder();",
                "        sb.append(\"Starting Units: none\");",
                "        return sb.toString();",
                "    }",
                "",
                "    AgentOutcome agent() {",
                "        return AgentOutcome.of(Message.addressedTo(user, \", please choose a unit.\"));",
                "    }",
                "",
                "    String migrated() {",
                "        BotLogger.error(\"not returned text\");",
                "        return Msg.of(\"a.b\").with(\"some name\", x).build(game);",
                "    }",
                "",
                "    boolean check(String text) {",
                "        return text.contains(\"not returned text\");",
                "    }",
                "",
                "    String id() {",
                "        return \"button_id_\" + x;",
                "    }",
                "}");

        assertThat(countReturnedText(sample)).isEqualTo(3);
    }

    @Test
    void variableCounterSelfTest() {
        String sample = String.join(
                "\n",
                "class Sample {",
                "    void assigned() {",
                "        String message = player.getRepresentation() + \", please choose a planet.\";",
                "        MessageHelper.sendMessageToChannel(channel, message);",
                "    }",
                "",
                "    void appended() {",
                "        StringBuilder sb = new StringBuilder();",
                "        sb.append(name).append(\" was placed; on top\");",
                "        MessageHelper.sendMessageToChannel(channel, sb.toString());",
                "    }",
                "",
                "    void label() {",
                "        String label = \"Use Discount\";",
                "        label += suffix;",
                "        Buttons.gray(id, label, emoji);",
                "    }",
                "",
                "    void migrated() {",
                "        String message = Msg.of(\"a.b\").with(\"some name\", x).build(game) + \"\\n> \";",
                "        String id = \"not sent text\";",
                "        MessageHelper.sendMessageToChannel(channel, message);",
                "        Buttons.gray(id, Msg.of(\"a.b.button\"), game);",
                "    }",
                "",
                "    void otherMethodsVariable(String message) {",
                "        if (message == null) return;",
                "        MessageHelper.sendMessageToChannel(channel, message);",
                "    }",
                "}");

        assertThat(countVariableSends(sample)).isEqualTo(3);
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

    /** Counts per package and per class in one map: the names never collide. */
    private static Map<String, Integer> countPerEntry(Path root, ToIntFunction<String> counter) throws IOException {
        Map<String, Integer> counts = new TreeMap<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                int count = counter.applyAsInt(Files.readString(file, StandardCharsets.UTF_8));
                if (count > 0) {
                    String name = file.getFileName().toString();
                    String owner = packageOf(root, file);
                    counts.merge(owner, count, Integer::sum);
                    counts.put(owner + "." + name.substring(0, name.length() - ".java".length()), count);
                }
            }
        }
        return counts;
    }

    static int countVariableSends(String source) {
        String code = blankComments(source);
        Matcher matcher = CALL.matcher(code);
        int count = 0;
        while (matcher.find()) {
            List<String> arguments = arguments(code, matcher.end());
            boolean buttonFactory = matcher.group().startsWith("Buttons");
            int methodStart = Math.max(0, code.lastIndexOf("\n    }\n", matcher.start()));
            String before = code.substring(methodStart, matcher.start());
            if (arguments.stream()
                    .skip(buttonFactory ? 1 : 0)
                    .map(VARIABLE::matcher)
                    .anyMatch(variable -> variable.matches() && holdsProse(before, variable.group(1)))) {
                count++;
            }
        }
        return count;
    }

    static int countReturnedText(String source) {
        String code = blankComments(source);
        int count = 0;
        Matcher returned = RETURN.matcher(code);
        while (returned.find()) {
            int methodStart = Math.max(0, code.lastIndexOf("\n    }\n", returned.start()));
            String before = code.substring(methodStart, returned.start());
            String value = code.substring(returned.end(), statementEnd(code, returned.end()));
            Matcher variable = VARIABLE.matcher(value);
            if (STRING_METHOD.matcher(before).find()
                    && (isProse(value) || variable.matches() && holdsProse(before, variable.group(1)))) {
                count++;
            }
        }
        Matcher agentMessage = AGENT_MESSAGE.matcher(code);
        while (agentMessage.find()) {
            if (arguments(code, agentMessage.end()).stream().anyMatch(I18nRatchetTest::isProse)) {
                count++;
            }
        }
        return count;
    }

    private static boolean isProse(String value) {
        return !value.contains("Msg.of(")
                && STRING_LITERAL
                        .matcher(value)
                        .results()
                        .anyMatch(literal -> PROSE.matcher(literal.group(1)).find());
    }

    private static boolean holdsProse(String code, String variable) {
        Matcher write = Pattern.compile("(?<![\\w.])" + variable + "\\s*(?:\\+?=(?!=)|\\.append\\()")
                .matcher(code);
        while (write.find()) {
            String value = code.substring(write.end(), statementEnd(code, write.end()));
            if (isProse(value)) {
                return true;
            }
        }
        return false;
    }

    private static int statementEnd(String code, int start) {
        int i = start;
        while (i < code.length() && code.charAt(i) != ';') {
            char c = code.charAt(i);
            i = c == '"' ? stringEnd(code, i) : c == '\'' ? charEnd(code, i) : i + 1;
        }
        return Math.min(i, code.length());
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
        return readBaseline(BASELINE_RESOURCE);
    }

    private static Map<String, Integer> readBaseline(String resource) throws IOException {
        try (InputStream in = I18nRatchetTest.class.getResourceAsStream(resource)) {
            assertThat(in).as("src/test/resources" + resource).isNotNull();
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
