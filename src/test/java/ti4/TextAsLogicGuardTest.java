package ti4;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Game logic must never read display text: button labels, message content, embed titles or display names. Once the
 * bot is localized that text is no longer English, so a check on it silently stops matching. Logic reads custom_id
 * markers, GameMessageType tags or stored values instead.
 *
 * <p>This test scans src/main/java for the three shapes that crept in most often and compares the count per file and
 * category against a checked-in allowlist (src/test/resources/text_as_logic_allowlist.txt). Counts per file are used
 * rather than line numbers so unrelated edits never break the build.
 *
 * <ul>
 *   <li>A count that goes UP, or a file not in the allowlist, fails the build: move the new check onto an id.
 *   <li>A count that goes DOWN only prints a hint: lower (or delete) the allowlist entry so it cannot grow back.
 * </ul>
 *
 * Most remaining entries are legacy fallbacks kept for buttons and messages already posted in live games; the note
 * after the count in the allowlist says which.
 */
class TextAsLogicGuardTest {

    private static final Path MAIN_SOURCES = Path.of("src", "main", "java");
    private static final String ALLOWLIST_RESOURCE = "/text_as_logic_allowlist.txt";
    private static final int LOCAL_WINDOW_LINES = 12;

    // A text comparison made on the value: .equals(...), .contains(...), with optional case folding or trimming first.
    private static final String NORMALISE = "(?:\\s*\\.(?:toLowerCase|toUpperCase|trim|strip)\\([^()]*\\))*";
    private static final String COMPARE = "\\s*\\.(?:equals|equalsIgnoreCase|contains|startsWith|endsWith|matches)\\(";
    // A receiver chain such as event.getMessage(). in front of the accessor, inside a comparison's argument list.
    private static final String RECEIVER_CHAIN = "(?:[\\w.\\s]|\\(\\))*";
    // getLabel() somewhere inside the argument list of StringUtils.x(...) or Objects.equals(...), up to two parens
    // deep.
    private static final String ARGUMENTS_BEFORE = "(?:[^;()]|\\((?:[^;()]|\\([^;()]*\\))*\\))*?";

    enum Category {
        CONTENT("content", "getContent(?:Raw|Display|Stripped)\\(\\)"),
        LABEL("label", "getLabel\\(\\)"),
        EMBED_TITLE(
                "embedTitle", "(?i:embed)\\w*(?:\\(\\))?(?:\\s*\\.get(?:First)?\\([^;()]*\\))?\\s*\\.getTitle\\(\\)");

        private final String key;
        private final List<Pattern> patterns;
        // The accessor stored in a local first: String label = event.getButton().getLabel();
        private final Pattern localDeclaration;

        Category(String key, String accessor) {
            this.key = key;
            this.patterns = List.of(
                    Pattern.compile(accessor + NORMALISE + COMPARE),
                    Pattern.compile("(?<!Objects)\\.(?:equals|equalsIgnoreCase|contains|startsWith|endsWith)\\("
                            + RECEIVER_CHAIN + accessor),
                    Pattern.compile("\\b(?:StringUtils|Objects)\\.\\w+\\(" + ARGUMENTS_BEFORE + accessor));
            this.localDeclaration =
                    Pattern.compile("\\b(?:String|var)\\s+(\\w+)\\s*=\\s*[^;{}=]*?" + accessor + NORMALISE + "\\s*;");
        }

        int countIn(String source) {
            int count = 0;
            for (Pattern pattern : patterns) {
                Matcher matcher = pattern.matcher(source);
                while (matcher.find()) {
                    count++;
                }
            }
            return count + countThroughLocals(source);
        }

        // Comparisons on a local that holds the accessor, within the next few lines of its declaration.
        private int countThroughLocals(String source) {
            int count = 0;
            Matcher declaration = localDeclaration.matcher(source);
            while (declaration.find()) {
                String window = linesAfter(source, declaration.end(), LOCAL_WINDOW_LINES);
                Pattern use =
                        Pattern.compile("(?<![\\w.])" + Pattern.quote(declaration.group(1)) + NORMALISE + COMPARE);
                Pattern useAsArgument =
                        Pattern.compile("(?<!Objects)\\.(?:equals|equalsIgnoreCase|contains|startsWith|endsWith)\\(\\s*"
                                + Pattern.quote(declaration.group(1)) + "\\s*\\)");
                count += countMatches(use, window) + countMatches(useAsArgument, window);
            }
            return count;
        }

        private static String linesAfter(String source, int start, int lines) {
            int end = start;
            for (int i = 0; i < lines && end >= 0 && end < source.length(); i++) {
                end = source.indexOf('\n', end + 1);
            }
            return source.substring(start, end < 0 ? source.length() : end);
        }

        private static int countMatches(Pattern pattern, String text) {
            int count = 0;
            Matcher matcher = pattern.matcher(text);
            while (matcher.find()) {
                count++;
            }
            return count;
        }

        static Category fromKey(String key) {
            for (Category category : values()) {
                if (category.key.equals(key)) return category;
            }
            throw new IllegalArgumentException("Unknown category in allowlist: " + key);
        }
    }

    @Test
    void noNewLogicReadsDisplayText() throws IOException {
        Map<String, Integer> found = scanMainSources();
        Map<String, Integer> allowed = readAllowlist();

        List<String> grown = new ArrayList<>();
        List<String> shrunk = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : found.entrySet()) {
            int allowance = allowed.getOrDefault(entry.getKey(), 0);
            if (entry.getValue() > allowance) {
                grown.add(entry.getKey() + " " + entry.getValue() + " (allowlist: " + allowance + ")");
            } else if (entry.getValue() < allowance) {
                shrunk.add(entry.getKey() + " " + entry.getValue() + " (allowlist: " + allowance + ")");
            }
        }
        for (Map.Entry<String, Integer> entry : allowed.entrySet()) {
            if (!found.containsKey(entry.getKey())) {
                shrunk.add(entry.getKey() + " 0 (allowlist: " + entry.getValue() + ")");
            }
        }

        if (!shrunk.isEmpty()) {
            System.out.println("TextAsLogicGuardTest: these sites went away, so shrink "
                    + "src/test/resources/text_as_logic_allowlist.txt to match:\n  "
                    + String.join("\n  ", shrunk));
        }

        assertThat(grown)
                .as("Logic must not read display text (labels, message content, embed titles). Key it on a custom_id"
                        + " marker, a GameMessageType tag or a stored value. Keep the old text check only as a named"
                        + " legacy fallback for already-posted buttons and messages, and only then raise its count in"
                        + " src/test/resources/text_as_logic_allowlist.txt.")
                .isEmpty();
    }

    @Test
    void scannerFindsEachShape() {
        // One line per shape, so a regex change that stops matching one of them is caught here.
        assertThat(Category.CONTENT.countIn("if (message.getContentRaw().contains(\"Done\")) {"))
                .isEqualTo(1);
        assertThat(Category.CONTENT.countIn("msg.getContentDisplay().toLowerCase().startsWith(\"x\")"))
                .isEqualTo(1);
        assertThat(Category.CONTENT.countIn("\"x\".equals(event.getMessage().getContentStripped())"))
                .isEqualTo(1);
        assertThat(Category.CONTENT.countIn("String text = message.getContentRaw();"))
                .isZero();

        assertThat(Category.LABEL.countIn("if (button.getLabel().equalsIgnoreCase(\"Done\"))"))
                .isEqualTo(1);
        assertThat(Category.LABEL.countIn("\"Done\".equals(event.getButton().getLabel())"))
                .isEqualTo(1);
        assertThat(Category.LABEL.countIn("StringUtils.containsIgnoreCase(button.getLabel(), \"ring\")"))
                .isEqualTo(1);
        assertThat(Category.LABEL.countIn("Objects.equals(b.getLabel(), \"x\")"))
                .isEqualTo(1);
        assertThat(Category.LABEL.countIn("String message = \"Pressed \" + button.getLabel();"))
                .isZero();

        // The accessor stored in a local first, then compared a few lines later (also inside a lambda).
        assertThat(Category.LABEL.countIn("String label = event.getButton().getLabel();\n"
                        + "if (label.contains(\"inf\") && label.contains(\"mech\")) {"))
                .isEqualTo(2);
        assertThat(Category.CONTENT.countIn("String content = message.getContentRaw();\n"
                        + "return content.toLowerCase().contains(\"x\") || \"y\".equals(content);"))
                .isEqualTo(2);
        assertThat(Category.LABEL.countIn("String label = button.getLabel();\nreturn \"Pressed \" + label;"))
                .isZero();
        assertThat(Category.LABEL.countIn("String label = button.getLabel();\nif (other.label.equals(\"x\")) {"))
                .isZero();

        assertThat(Category.EMBED_TITLE.countIn("embed.getTitle().startsWith(\"Agenda\")"))
                .isEqualTo(1);
        assertThat(Category.EMBED_TITLE.countIn("msg.getEmbeds().getFirst().getTitle().contains(\"x\")"))
                .isEqualTo(1);
        assertThat(Category.EMBED_TITLE.countIn("rule.getTitle().contains(\"x\")"))
                .isZero();
    }

    private static Map<String, Integer> scanMainSources() throws IOException {
        Map<String, Integer> found = new TreeMap<>();
        try (Stream<Path> files = Files.walk(MAIN_SOURCES)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String source = Files.readString(file, StandardCharsets.UTF_8);
                String relative = MAIN_SOURCES.relativize(file).toString().replace('\\', '/');
                for (Category category : Category.values()) {
                    int count = category.countIn(source);
                    if (count > 0) {
                        found.put(category.key + " " + relative, count);
                    }
                }
            }
        }
        return found;
    }

    private static Map<String, Integer> readAllowlist() throws IOException {
        Map<String, Integer> allowed = new TreeMap<>();
        try (InputStream in = TextAsLogicGuardTest.class.getResourceAsStream(ALLOWLIST_RESOURCE)) {
            assertThat(in).as("allowlist resource " + ALLOWLIST_RESOURCE).isNotNull();
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                String trimmed = line.strip();
                if (trimmed.isEmpty() || trimmed.charAt(0) == '#') continue;
                // <category> <path under src/main/java> <count> [note]
                String[] parts = trimmed.split("\\s+", 4);
                String key = Category.fromKey(parts[0]).key + " " + parts[1];
                assertThat(allowed).as("duplicate allowlist entry " + key).doesNotContainKey(key);
                allowed.put(key, Integer.parseInt(parts[2]));
            }
        }
        return allowed;
    }
}
