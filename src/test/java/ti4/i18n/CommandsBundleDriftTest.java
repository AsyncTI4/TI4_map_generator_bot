package ti4.i18n;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.PropertyResourceBundle;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** The committed English command catalogue must match what the command tree generates. */
class CommandsBundleDriftTest {

    private static final int MAX_LISTED = 20;

    @Test
    void committedCommandsBundleMatchesTheCommandTree() throws IOException {
        assertTrue(
                Files.exists(CommandsBundleCatalogue.BUNDLE),
                () -> CommandsBundleCatalogue.BUNDLE + " is missing. Generate it with: "
                        + CommandsBundleCatalogue.REGENERATE_COMMAND);
        String committed = Files.readString(CommandsBundleCatalogue.BUNDLE, StandardCharsets.UTF_8)
                .replace("\r\n", "\n");
        String expected = CommandsBundleCatalogue.render();
        if (committed.equals(expected)) {
            return;
        }
        fail("src/main/resources/i18n/commands.properties is out of date with the slash-command tree. "
                + describeDifference(committed, expected)
                + "\nRegenerate it with: " + CommandsBundleCatalogue.REGENERATE_COMMAND);
    }

    private static String describeDifference(String committed, String expected) throws IOException {
        Map<String, String> before = load(committed);
        Map<String, String> after = load(expected);
        TreeSet<String> keys = new TreeSet<>(before.keySet());
        keys.addAll(after.keySet());
        List<String> differences = new ArrayList<>();
        for (String key : keys) {
            String was = before.get(key);
            String now = after.get(key);
            if (was == null) {
                differences.add("+ " + key + "=" + now);
            } else if (now == null) {
                differences.add("- " + key);
            } else if (!was.equals(now)) {
                differences.add("~ " + key + ": '" + was + "' -> '" + now + "'");
            }
        }
        if (differences.isEmpty()) {
            return "The keys and values match, but the formatting differs (header, escaping or line endings).";
        }
        int total = differences.size();
        List<String> listed = differences.subList(0, Math.min(MAX_LISTED, total));
        return total + " differing keys, first " + listed.size() + ":\n  " + String.join("\n  ", listed);
    }

    private static Map<String, String> load(String text) throws IOException {
        PropertyResourceBundle bundle = new PropertyResourceBundle(new StringReader(text));
        Map<String, String> map = new TreeMap<>();
        for (String key : bundle.keySet()) {
            map.put(key, bundle.getString(key));
        }
        return map;
    }
}
